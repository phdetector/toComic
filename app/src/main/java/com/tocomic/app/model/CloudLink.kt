package com.tocomic.app.model

enum class CloudState {
    Syncing,

    Local
}

enum class CloudRole {
    Owner,
    Member
}

data class CloudLink(
    val activityId: String,
    val role: CloudRole,
    val state: CloudState,
    val lastRevision: Int,
    val lastSyncedAt: Long
) {
    companion object {
        const val ID_LENGTH = 12

        fun isValidActivityId(raw: String): Boolean {
            val value = raw.trim()
            return value.length == ID_LENGTH && value.all { it in '0'..'9' }
        }
    }
}
