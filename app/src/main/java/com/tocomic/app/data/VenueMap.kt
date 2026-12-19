package com.tocomic.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

data class VenueSlot(
    val id: String,
    val defaultLabel: String
)

data class CustomVenue(
    val id: String,
    val label: String
)

data class VenueMapState(
    val imported: Boolean = false,
    val labels: Map<String, String> = emptyMap(),
    val customVenues: List<CustomVenue> = emptyList(),
    val entryGate: String? = null,
    val exitGate: String? = null
)

enum class GateKind { Entry, Exit }

data class MapGate(
    val id: String,
    val label: String,
    val kind: GateKind,
    val fx: Float,
    val fy: Float
)

object VenueMapData {
    const val TITLE = "场馆地图"
    const val MAP_NAME = "CPSP 场馆图"
    const val DISCLAIMER =
        "底图为 CPSP 场馆图的示意重绘，不是 CP33 的场馆图，也不代表本场实际开放情况；场馆名称与出入口都可自行修改，请以现场为准。"

    val slots: List<VenueSlot> = listOf(
        VenueSlot("h1", "1.1 同人馆"),
        VenueSlot("h2", "2.1 同人馆"),
        VenueSlot("h3", "3.1 同人馆"),
        VenueSlot("h4", "4.1 同人馆"),
        VenueSlot("h5", "5.1 企业馆"),
        VenueSlot("h6", "6.1 企业馆"),
        VenueSlot("h7", "7号馆"),
        VenueSlot("h8", "8.1 同人馆")
    )

    val gates: List<MapGate> = listOf(
        MapGate("entry-staff", "常服摊主入口", GateKind.Entry, 0.50f, 0.085f),
        MapGate("entry-vip", "VIP入口", GateKind.Entry, 0.955f, 0.16f),
        MapGate("entry-staff-coser", "摊主COSER入口", GateKind.Entry, 0.955f, 0.44f),
        MapGate("entry-general-coser", "普票COSER入口", GateKind.Entry, 0.955f, 0.52f),
        MapGate("entry-general", "常服普票入口", GateKind.Entry, 0.72f, 0.965f),
        MapGate("exit-north", "北出口", GateKind.Exit, 0.30f, 0.085f),
        MapGate("exit-east", "东出口", GateKind.Exit, 0.955f, 0.60f),
        MapGate("exit-southwest", "西南出口", GateKind.Exit, 0.14f, 0.965f),
        MapGate("exit-west", "西出口", GateKind.Exit, 0.045f, 0.50f)
    )

    fun gatesOf(kind: GateKind): List<MapGate> = gates.filter { it.kind == kind }

    fun gateById(id: String?): MapGate? = if (id == null) null else gates.firstOrNull { it.id == id }
}

object VenueMapRules {
    const val MAX_LABEL_LENGTH = 20
    const val MAX_CUSTOM_VENUES = 20
    const val DEFAULT_CUSTOM_LABEL = "新场馆"

    private val SPACES = Regex("\\s+")

    fun sanitizeLabel(raw: String): String =
        raw.trim().replace(SPACES, " ").take(MAX_LABEL_LENGTH)

    fun slotById(id: String): VenueSlot? = VenueMapData.slots.firstOrNull { it.id == id }

    fun labelOf(state: VenueMapState, slot: VenueSlot): String =
        state.labels[slot.id]?.takeIf { it.isNotBlank() } ?: slot.defaultLabel

    fun renameVenue(state: VenueMapState, slotId: String, raw: String): VenueMapState {
        val slot = slotById(slotId) ?: return state
        val label = sanitizeLabel(raw)
        return if (label.isEmpty() || label == slot.defaultLabel) {
            state.copy(labels = state.labels - slotId)
        } else {
            state.copy(labels = state.labels + (slotId to label))
        }
    }

    fun resetVenue(state: VenueMapState, slotId: String): VenueMapState =
        state.copy(labels = state.labels - slotId)

    private fun nextCustomId(state: VenueMapState): String {
        val max = state.customVenues.mapNotNull { it.id.removePrefix("custom-").toIntOrNull() }.maxOrNull() ?: 0
        return "custom-${max + 1}"
    }

    fun addCustomVenue(state: VenueMapState, rawLabel: String = DEFAULT_CUSTOM_LABEL): VenueMapState {
        if (state.customVenues.size >= MAX_CUSTOM_VENUES) return state
        val label = sanitizeLabel(rawLabel).ifBlank { DEFAULT_CUSTOM_LABEL }
        return state.copy(customVenues = state.customVenues + CustomVenue(nextCustomId(state), label))
    }

    fun renameCustomVenue(state: VenueMapState, id: String, raw: String): VenueMapState {
        val label = sanitizeLabel(raw)
        if (label.isEmpty()) return state
        return state.copy(
            customVenues = state.customVenues.map { if (it.id == id) it.copy(label = label) else it }
        )
    }

    fun removeCustomVenue(state: VenueMapState, id: String): VenueMapState =
        state.copy(customVenues = state.customVenues.filterNot { it.id == id })

    fun setEntryGate(state: VenueMapState, gateId: String?): VenueMapState {
        val valid = gateId?.takeIf { id -> VenueMapData.gates.any { it.id == id && it.kind == GateKind.Entry } }
        return state.copy(entryGate = valid)
    }

    fun setExitGate(state: VenueMapState, gateId: String?): VenueMapState {
        val valid = gateId?.takeIf { id -> VenueMapData.gates.any { it.id == id && it.kind == GateKind.Exit } }
        return state.copy(exitGate = valid)
    }

    private val CN_DIGIT: Map<Char, Char> = mapOf(
        '〇' to '0', '零' to '0', '一' to '1', '二' to '2', '三' to '3', '四' to '4', '五' to '5',
        '六' to '6', '七' to '7', '八' to '8', '九' to '9',
        '壹' to '1', '贰' to '2', '叁' to '3', '肆' to '4', '伍' to '5',
        '陆' to '6', '柒' to '7', '捌' to '8', '玖' to '9'
    )
    private val LEADING_CODE = Regex("^\\d+(?:\\.\\d+)?")
    private val HALL_SUFFIXES = listOf("号展厅", "号馆", "展厅", "馆")

    fun normalizeVenueName(raw: String): String {
        val folded = Normalizer.normalize(raw, Normalizer.Form.NFKC).lowercase()
        val builder = StringBuilder()
        for (ch in folded) {
            if (ch.isWhitespace()) continue
            builder.append(CN_DIGIT[ch] ?: ch)
        }
        var text = builder.toString()
        var changed = true
        while (changed) {
            changed = false
            for (suffix in HALL_SUFFIXES) {
                if (text.endsWith(suffix)) {
                    text = text.removeSuffix(suffix)
                    changed = true
                }
            }
        }
        return text
    }

    private fun leadingCode(normalized: String): String? = LEADING_CODE.find(normalized)?.value

    fun venueMatchesHall(label: String, hallId: String, hallTitle: String): Boolean {
        val venue = normalizeVenueName(label)
        if (venue.isEmpty()) return false
        val venueCode = leadingCode(venue)
        val candidates = listOf(hallId, hallTitle).map(::normalizeVenueName).filter { it.isNotEmpty() }
        return candidates.any { hall ->
            hall == venue ||
                (venueCode != null && hall == venueCode) ||
                leadingCode(hall) == venue
        }
    }
}

object VenueMapCodec {
    private const val VERSION = 1

    fun encode(state: VenueMapState): JSONObject {
        val labels = JSONObject()
        state.labels.toSortedMap().forEach { (key, value) -> labels.put(key, value) }
        val custom = JSONArray()
        state.customVenues.forEach { venue ->
            custom.put(JSONObject().apply {
                put("id", venue.id)
                put("label", venue.label)
            })
        }
        return JSONObject().apply {
            put("version", VERSION)
            put("imported", state.imported)
            put("labels", labels)
            put("customVenues", custom)
            put("entryGate", state.entryGate ?: JSONObject.NULL)
            put("exitGate", state.exitGate ?: JSONObject.NULL)
        }
    }

    fun decode(raw: String?): VenueMapState {
        if (raw.isNullOrBlank()) return VenueMapState()
        return runCatching {
            val root = JSONObject(raw)
            val labels = LinkedHashMap<String, String>()
            root.optJSONObject("labels")?.let { obj ->
                obj.keys().forEach { key ->
                    val slot = VenueMapRules.slotById(key) ?: return@forEach
                    val value = VenueMapRules.sanitizeLabel(obj.optString(key, ""))
                    if (value.isNotEmpty() && value != slot.defaultLabel) labels[key] = value
                }
            }
            val custom = ArrayList<CustomVenue>()
            root.optJSONArray("customVenues")?.let { arr ->
                for (index in 0 until arr.length()) {
                    if (custom.size >= VenueMapRules.MAX_CUSTOM_VENUES) break
                    val item = arr.optJSONObject(index) ?: continue
                    val id = item.optString("id").trim()
                    val label = VenueMapRules.sanitizeLabel(item.optString("label", ""))
                    if (id.isNotBlank() && label.isNotBlank() && custom.none { it.id == id }) {
                        custom += CustomVenue(id, label)
                    }
                }
            }
            fun gate(kind: GateKind, key: String): String? {
                if (root.isNull(key)) return null
                val id = root.optString(key, "").trim()
                return id.takeIf { candidate -> VenueMapData.gates.any { it.id == candidate && it.kind == kind } }
            }
            VenueMapState(
                imported = root.optBoolean("imported", false),
                labels = labels,
                customVenues = custom,
                entryGate = gate(GateKind.Entry, "entryGate"),
                exitGate = gate(GateKind.Exit, "exitGate")
            )
        }.getOrDefault(VenueMapState())
    }
}

class VenueMapStore(context: Context, projectId: String) {
    private val prefs = context.getSharedPreferences("venue_map_$projectId", Context.MODE_PRIVATE)

    fun load(): VenueMapState = runCatching {
        VenueMapCodec.decode(prefs.getString("map_json", null))
    }.getOrDefault(VenueMapState())

    fun save(state: VenueMapState) {
        prefs.edit().putString("map_json", VenueMapCodec.encode(state).toString()).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
