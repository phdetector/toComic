package com.tocomic.app.data

import android.content.Context
import com.tocomic.app.model.TripProject
import org.json.JSONArray
import org.json.JSONObject

class ProjectStore(context: Context) {
    private val prefs = context.getSharedPreferences("tocomic_projects", Context.MODE_PRIVATE)

    fun loadProjects(): List<TripProject> {
        val raw = prefs.getString("projects_json", null) ?: return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val array = if (root.optInt("version", 1) >= 2) {
                root.optJSONArray("customProjects") ?: JSONArray()
            } else {
                root.optJSONArray("projects") ?: JSONArray()
            }
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id").trim()
                    val title = item.optString("title").trim()
                    if (id.isBlank() || title.isBlank()) continue
                    add(
                        TripProject(
                            id = id,
                            title = title,
                            subtitle = item.optString("subtitle", "").trim(),
                            year = item.optString("year", "").trim(),
                            note = item.optString("note", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveProjects(projects: List<TripProject>) {
        val array = JSONArray()
        projects.forEach { project ->
            array.put(JSONObject().apply {
                put("id", project.id)
                put("title", project.title)
                put("subtitle", project.subtitle)
                put("year", project.year)
                put("note", project.note)
            })
        }
        prefs.edit()
            .putString(
                "projects_json",
                JSONObject().apply {
                    put("version", 2)
                    put("customProjects", array)
                }.toString()
            )
            .apply()
    }
}
