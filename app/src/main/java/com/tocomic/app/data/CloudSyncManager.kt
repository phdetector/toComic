package com.tocomic.app.data

import com.tocomic.app.model.CloudLink
import com.tocomic.app.model.CloudRole
import com.tocomic.app.model.CloudState

object CloudSyncManager {

    fun statusOf(link: CloudLink?): CloudState = link?.state ?: CloudState.Local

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
                    val remote = CloudSyncApi.fetch(clientId, secret, link.activityId).getOrThrow()
                    val revision = CloudSyncApi.push(clientId, secret, link.activityId, meta, snapshot, remote.revision).getOrThrow()
                    sync.putLink(projectId, link.copy(lastRevision = revision, lastSyncedAt = System.currentTimeMillis()))
                }
                CloudFailure.ShareEnded, CloudFailure.NotMember, CloudFailure.NotFound -> {
                    sync.putLink(projectId, link.copy(state = CloudState.Local, lastSyncedAt = System.currentTimeMillis()))
                }
                else -> throw error
            }
        }
    }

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
