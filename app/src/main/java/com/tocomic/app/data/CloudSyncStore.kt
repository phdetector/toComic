package com.tocomic.app.data

import android.content.Context
import com.tocomic.app.model.CloudLink
import com.tocomic.app.model.CloudRole
import com.tocomic.app.model.CloudState
import org.json.JSONObject

/**
 * 本机的活动 ↔ 云同步绑定表（projectId -> CloudLink）。
 *
 * 编解码放在 companion 里做成纯函数，方便单测直接覆盖。
 */
class CloudSyncStore(context: Context) {
    private val prefs = context.getSharedPreferences("tocomic_cloud", Context.MODE_PRIVATE)

    fun loadLinks(): Map<String, CloudLink> = decode(prefs.getString(KEY_LINKS, null))

    fun link(projectId: String): CloudLink? = loadLinks()[projectId]

    fun putLink(projectId: String, link: CloudLink) {
        val next = loadLinks().toMutableMap()
        next[projectId] = link
        prefs.edit().putString(KEY_LINKS, encode(next)).commit()
    }

    fun removeLink(projectId: String) {
        val next = loadLinks().toMutableMap()
        if (next.remove(projectId) != null) {
            prefs.edit().putString(KEY_LINKS, encode(next)).commit()
        }
    }

    companion object {
        private const val KEY_LINKS = "links_json"
        private const val VERSION = 1

        internal fun encode(links: Map<String, CloudLink>): String {
            val body = JSONObject()
            links.toSortedMap().forEach { (projectId, link) ->
                body.put(
                    projectId,
                    JSONObject().apply {
                        put("activityId", link.activityId)
                        put("role", if (link.role == CloudRole.Owner) "owner" else "member")
                        put("state", if (link.state == CloudState.Syncing) "syncing" else "local")
                        put("revision", link.lastRevision)
                        put("syncedAt", link.lastSyncedAt)
                    }
                )
            }
            return JSONObject().apply {
                put("version", VERSION)
                put("links", body)
            }.toString()
        }

        internal fun decode(raw: String?): Map<String, CloudLink> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val body = JSONObject(raw).optJSONObject("links") ?: return emptyMap()
                buildMap {
                    body.keys().forEach { projectId ->
                        val item = body.optJSONObject(projectId) ?: return@forEach
                        val activityId = item.optString("activityId").trim()
                        if (!CloudLink.isValidActivityId(activityId)) return@forEach
                        put(
                            projectId,
                            CloudLink(
                                activityId = activityId,
                                role = if (item.optString("role") == "owner") CloudRole.Owner else CloudRole.Member,
                                state = if (item.optString("state") == "syncing") CloudState.Syncing else CloudState.Local,
                                lastRevision = item.optInt("revision", 0),
                                lastSyncedAt = item.optLong("syncedAt", 0L)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyMap())
        }
    }
}
