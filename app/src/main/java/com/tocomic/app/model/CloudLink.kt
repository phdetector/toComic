package com.tocomic.app.model

/** 该活动在当前设备上的云同步状态。 */
enum class CloudState {
    /** 与云端同步中（主页显示「云端」）。 */
    Syncing,

    /** 本地活动，不上传也不拉取（主页显示「本地」）。 */
    Local
}

/** 分享者（拥有取消分享权）或参与者。 */
enum class CloudRole {
    Owner,
    Member
}

/**
 * 本机某个活动与云端活动之间的绑定关系。
 *
 * `lastRevision` 是最近一次成功同步到的云端版本号，用于判断是否需要拉取，
 * 以及推送时作为乐观锁的 `baseRevision`。
 */
data class CloudLink(
    val activityId: String,
    val role: CloudRole,
    val state: CloudState,
    val lastRevision: Int,
    val lastSyncedAt: Long
) {
    companion object {
        const val ID_LENGTH = 12

        /** 活动 ID 严格为 12 位纯数字。 */
        fun isValidActivityId(raw: String): Boolean {
            val value = raw.trim()
            return value.length == ID_LENGTH && value.all { it in '0'..'9' }
        }
    }
}
