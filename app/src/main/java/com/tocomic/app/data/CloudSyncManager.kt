package com.tocomic.app.data

import com.tocomic.app.model.CloudLink
import com.tocomic.app.model.CloudRole
import com.tocomic.app.model.CloudState

/**
 * 活动云同步的编排层：把 [CloudSyncApi]（网络）与 [CloudSyncStore]（本机绑定表）串起来，
 * 并落实三条语义：
 * 1. 推送用 `baseRevision` 做乐观锁，冲突（409）时先拉取再重试一次；
 * 2. 分享被取消（410）或已被移出（403）时自动把本机转成「本地」，内容保留；
 * 3. 取消同步是本地决定，服务端通知失败也照样停用。
 */
object CloudSyncManager {

    fun statusOf(link: CloudLink?): CloudState = link?.state ?: CloudState.Local

    /** 取本机同步密钥；没有就先领取，领不到（身份已存在且无密钥）就换一个新身份。 */
    suspend fun ensureSecret(store: SuggestionStore): String? {
        store.clientSecret().takeIf { it.isNotBlank() }?.let { return it }
        val minted = CloudSyncApi.ensureIdentity(store.clientId()).getOrNull()
        if (minted != null) {
            store.saveClientSecret(minted)
            return minted
        }
        val freshId = store.resetIdentity()
        val retry = CloudSyncApi.ensureIdentity(freshId).getOrNull() ?: return null
        store.saveClientSecret(retry)
        return retry
    }

    /** 首次上传：分配 12 位活动 ID，并把本机绑定成分享者。 */
    suspend fun upload(
        store: SuggestionStore,
        sync: CloudSyncStore,
        projectId: String,
        meta: ActivityMeta,
        snapshot: String
    ): Result<String> = runCatching {
        val secret = ensureSecret(store) ?: throw CloudSyncException(CloudFailure.Network)
        val (activityId, revision) = CloudSyncApi.create(store.clientId(), secret, meta, snapshot).getOrThrow()
        sync.putLink(
            projectId,
            CloudLink(
                activityId = activityId,
                role = CloudRole.Owner,
                state = CloudState.Syncing,
                lastRevision = revision,
                lastSyncedAt = System.currentTimeMillis()
            )
        )
        activityId
    }

    /** 把本机最新内容推上去。未绑定或已停用同步时直接跳过。 */
    suspend fun push(
        store: SuggestionStore,
        sync: CloudSyncStore,
        projectId: String,
        meta: ActivityMeta,
        snapshot: String
    ): Result<Unit> = runCatching {
        val link = sync.link(projectId) ?: return@runCatching
        if (link.state != CloudState.Syncing) return@runCatching
        val secret = ensureSecret(store) ?: throw CloudSyncException(CloudFailure.Network)
        val clientId = store.clientId()
        try {
            val revision = CloudSyncApi.push(clientId, secret, link.activityId, meta, snapshot, link.lastRevision).getOrThrow()
            sync.putLink(projectId, link.copy(lastRevision = revision, lastSyncedAt = System.currentTimeMillis()))
        } catch (error: CloudSyncException) {
            when (error.failure) {
                CloudFailure.Conflict -> {
                    // 别人先推了：拉一次对齐版本，再重试一次
                    val remote = CloudSyncApi.fetch(clientId, secret, link.activityId).getOrThrow()
                    val revision = CloudSyncApi.push(clientId, secret, link.activityId, meta, snapshot, remote.revision).getOrThrow()
                    sync.putLink(projectId, link.copy(lastRevision = revision, lastSyncedAt = System.currentTimeMillis()))
                }
                CloudFailure.ShareEnded, CloudFailure.NotMember, CloudFailure.NotFound -> {
                    // 分享已结束或已被移出：停用同步但保留本地内容
                    sync.putLink(projectId, link.copy(state = CloudState.Local, lastSyncedAt = System.currentTimeMillis()))
                }
                else -> throw error
            }
        }
    }

    /**
     * 拉取云端更新。返回 null 表示「无需应用」（未绑定、已停用、版本没变或分享已结束）。
     */
    suspend fun pull(
        store: SuggestionStore,
        sync: CloudSyncStore,
        projectId: String
    ): Result<RemoteActivity?> = runCatching {
        val link = sync.link(projectId) ?: return@runCatching null
        if (link.state != CloudState.Syncing) return@runCatching null
        val secret = ensureSecret(store) ?: throw CloudSyncException(CloudFailure.Network)
        val clientId = store.clientId()
        try {
            val remote = CloudSyncApi.fetch(clientId, secret, link.activityId).getOrThrow()
            val role = if (remote.role == CloudRoleValue.Owner) CloudRole.Owner else CloudRole.Member
            if (remote.revision <= link.lastRevision) {
                sync.putLink(projectId, link.copy(role = role, lastSyncedAt = System.currentTimeMillis()))
                return@runCatching null
            }
            sync.putLink(
                projectId,
                link.copy(role = role, lastRevision = remote.revision, lastSyncedAt = System.currentTimeMillis())
            )
            remote
        } catch (error: CloudSyncException) {
            if (error.failure == CloudFailure.ShareEnded ||
                error.failure == CloudFailure.NotMember ||
                error.failure == CloudFailure.NotFound
            ) {
                sync.putLink(projectId, link.copy(state = CloudState.Local, lastSyncedAt = System.currentTimeMillis()))
                return@runCatching null
            }
            throw error
        }
    }

    /** 用活动 ID 加入别人的活动，并把自己登记为参与者。 */
    suspend fun join(
        store: SuggestionStore,
        sync: CloudSyncStore,
        projectId: String,
        activityId: String
    ): Result<RemoteActivity> = runCatching {
        if (!CloudLink.isValidActivityId(activityId)) throw CloudSyncException(CloudFailure.NotFound)
        val secret = ensureSecret(store) ?: throw CloudSyncException(CloudFailure.Network)
        val remote = CloudSyncApi.join(store.clientId(), secret, activityId.trim()).getOrThrow()
        sync.putLink(
            projectId,
            CloudLink(
                activityId = remote.activityId.ifBlank { activityId.trim() },
                role = if (remote.role == CloudRoleValue.Owner) CloudRole.Owner else CloudRole.Member,
                state = CloudState.Syncing,
                lastRevision = remote.revision,
                lastSyncedAt = System.currentTimeMillis()
            )
        )
        remote
    }

    /** 取消本设备的同步；服务端通知失败也照样停用（约定：这是本地决定）。 */
    suspend fun leave(
        store: SuggestionStore,
        sync: CloudSyncStore,
        projectId: String
    ): Result<Unit> = runCatching {
        val link = sync.link(projectId) ?: return@runCatching
        val secret = ensureSecret(store)
        if (secret != null) {
            runCatching { CloudSyncApi.leave(store.clientId(), secret, link.activityId) }
        }
        sync.putLink(projectId, link.copy(state = CloudState.Local, lastSyncedAt = System.currentTimeMillis()))
    }

    /** 取消分享（仅分享者）：其他人下次拉取会收到 410；分享者继续同步。 */
    suspend fun unshare(
        store: SuggestionStore,
        sync: CloudSyncStore,
        projectId: String
    ): Result<Unit> = runCatching {
        val link = sync.link(projectId) ?: throw CloudSyncException(CloudFailure.NotOwner)
        val secret = ensureSecret(store) ?: throw CloudSyncException(CloudFailure.Network)
        CloudSyncApi.unshare(store.clientId(), secret, link.activityId).getOrThrow()
        sync.putLink(projectId, link.copy(lastSyncedAt = System.currentTimeMillis()))
    }
}
