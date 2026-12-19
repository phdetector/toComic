package com.tocomic.app.data

import android.content.Context
import org.json.JSONArray

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    var declarationAccepted: Boolean
        get() = prefs.getBoolean("declaration_accepted", false)
        set(value) = prefs.edit().putBoolean("declaration_accepted", value).apply()

    fun seenNoticeIds(): Set<String> {
        val raw = prefs.getString("seen_notice_ids", null) ?: return emptySet()
        return runCatching {
            val items = JSONArray(raw)
            buildSet {
                for (index in 0 until items.length()) {
                    val id = items.optString(index).trim()
                    if (id.isNotBlank()) add(id)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun markNoticeSeen(id: String) {
        val next = seenNoticeIds() + id
        val items = JSONArray()
        next.forEach { items.put(it) }
        prefs.edit().putString("seen_notice_ids", items.toString()).apply()
    }

    var importConflictMode: String?
        get() = prefs.getString("import_conflict_mode", null)
        set(value) = prefs.edit().putString("import_conflict_mode", value).apply()

    /** 界面配色：warm（默认暖橙）/ moss（苔笺）/ indigo（靛笺）。 */
    var themePalette: String
        get() = prefs.getString("theme_palette", "warm") ?: "warm"
        set(value) = prefs.edit().putString("theme_palette", value).apply()
}
