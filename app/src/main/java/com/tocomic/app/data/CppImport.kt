package com.tocomic.app.data

import com.tocomic.app.model.CustomBooth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

object CppImport {
    const val DEFAULT_HALL_ID = "DEFAULT"
    const val DEFAULT_HALL_SUBTITLE = "默认展馆"

    const val PENDING_BOOTH_CODE = "待定"

    private const val USER_AGENT = "toComic/0.3 (Android)"
    private const val TIMEOUT_MS = 15_000
    private const val MAX_RESPONSE_BYTES = 1024 * 1024
    private const val MAX_REDIRECT_HOPS = 3

    private val EXHIBIT_ID_PATTERNS = listOf(
        Regex("allcpp\\.cn/d/(\\d+)\\.do"),
        Regex("[?&]doujinshiID=(\\d+)", RegexOption.IGNORE_CASE),
        Regex("allcpp\\.cn/doujinshi/detail/(\\d+)")
    )

    private val NOT_ANNOUNCED =
        listOf("未公布", "未抽中", "未抽签", "未中签", "待定", "暂无", "无摊位", "未分配", "敬请期待")

    fun isShortLink(url: String): Boolean {
        val host = runCatching { URI(withScheme(url.trim())).host }.getOrNull() ?: return false
        return host.equals("icp.red", ignoreCase = true) || host.endsWith(".icp.red", ignoreCase = true)
    }

    fun exhibitIdFromUrl(url: String): String? {
        val text = url.trim()
        EXHIBIT_ID_PATTERNS.forEach { pattern ->
            val id = pattern.find(text)?.groupValues?.getOrNull(1)
            if (!id.isNullOrBlank()) return id
        }
        return null
    }

    private fun withScheme(raw: String): String = when {
        raw.isEmpty() -> raw
        raw.startsWith("http://", ignoreCase = true) -> raw
        raw.startsWith("https://", ignoreCase = true) -> raw
        else -> "https://$raw"
    }

    fun positionIsAnnounced(position: String): Boolean {
        val value = position.trim()
        if (value.isEmpty()) return false
        if (NOT_ANNOUNCED.any { value.contains(it) }) return false
        return value.any { it.code < 0x7F && it.isLetterOrDigit() }
    }

    fun hallIdFromPosition(position: String): String? {
        if (!positionIsAnnounced(position)) return null
        val prefix = position.trim().takeWhile { it.code > 0x7F && !it.isDigit() }.trim()
        return prefix.ifBlank { null }
    }

    fun chooseEvent(events: List<CppEvent>): CppEvent? {
        if (events.isEmpty()) return null
        val announced = events.filter { positionIsAnnounced(it.position) }
        if (announced.isNotEmpty()) {
            return announced.sortedWith(
                compareBy<CppEvent> { it.isEnded }.thenByDescending { it.enterTime }
            ).first()
        }
        return events.sortedByDescending { it.enterTime }.first()
    }

    fun parseDetailTitle(body: String): String? = runCatching {
        val root = JSONObject(body)
        val result = root.optJSONObject("result") ?: return null
        result.optString("name").trim().ifBlank { null }
    }.getOrNull()

    fun parseJoinedEvents(body: String): List<CppEvent> = runCatching {
        val root = JSONObject(body)
        val array = root.optJSONArray("result") ?: JSONArray()
        val out = mutableListOf<CppEvent>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            out += CppEvent(
                eventId = item.optString("eventId"),
                position = item.optString("position", "").trim(),
                eventName = item.optString("eventName", "").trim(),
                circleName = item.optString("circleName", "").trim(),
                enterTime = item.optString("enterTime", "").trim(),
                isEnded = item.optInt("isend", 0) == 1,
                positionName = item.optString("position_name", "").trim()
            )
        }
        out
    }.getOrDefault(emptyList())

    fun dedupeEvents(events: List<CppEvent>): List<CppEvent> {
        val seen = HashSet<String>()
        return events.filter { seen.add("${it.eventId}|${it.position}") }
    }

    fun toCustomBooth(exhibit: CppExhibit): CustomBooth {
        val chosen = chooseEvent(exhibit.events)
        val position = chosen?.position.orEmpty().trim()
        val announced = positionIsAnnounced(position)
        val hallId = if (announced) hallIdFromPosition(position) ?: DEFAULT_HALL_ID else DEFAULT_HALL_ID
        val boothCode = if (announced) position else PENDING_BOOTH_CODE
        val title = exhibit.title.trim()
        val boothName = exhibit.boothName
        val noteLines = buildList {
            if (title.isNotBlank() && !title.equals(boothName, ignoreCase = true)) add("展品: $title")
            chosen?.circleName?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals(boothName, ignoreCase = true) }
                ?.let { add("社团: $it") }
            if (chosen == null) {
                add("暂无参展记录")
            } else if (!announced) {
                add(if (position.isBlank()) "摊位号: 未公布" else "摊位号: $position")
            }
            add("来源: https://www.allcpp.cn/d/${exhibit.exhibitId}.do")
        }
        return CustomBooth(
            id = "",
            hallId = hallId,
            boothCode = boothCode,
            name = boothName,
            note = noteLines.joinToString("\n").take(500)
        )
    }

    suspend fun fetchExhibit(link: String): Result<CppExhibit> = withContext(Dispatchers.IO) {
        runCatching {
            val input = withScheme(link.trim())
            require(input.isNotEmpty()) { "链接为空" }
            val resolved = if (isShortLink(input)) {
                resolveShortLink(input) ?: throw IllegalStateException("短链无法解析")
            } else {
                input
            }
            val id = exhibitIdFromUrl(resolved)
                ?: throw IllegalStateException("不是 CPP 展品链接: $resolved")
            val title = parseDetailTitle(getBody("$DETAIL_API$id")).orEmpty()
            val events = mutableListOf<CppEvent>()
            for (isnew in 0..2) {
                runCatching { getBody("$JOINED_API$id&isnew=$isnew") }
                    .onSuccess { events += parseJoinedEvents(it) }
            }
            CppExhibit(exhibitId = id, title = title, events = dedupeEvents(events))
        }
    }

    private const val DETAIL_API = "https://www.allcpp.cn/allcpp/djs/detail.do?doujinshiID="
    private const val JOINED_API = "https://www.allcpp.cn/allcpp/djs/joinedEvent.do?doujinshiid="

    private fun open(url: String, followRedirects: Boolean): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = followRedirects
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
        }

    private fun resolveShortLink(link: String): String? {
        var current = link
        repeat(MAX_REDIRECT_HOPS) {
            val connection = open(current, followRedirects = false)
            val location = try {
                if (connection.responseCode !in 300..399) null
                else connection.getHeaderField("Location")
            } finally {
                connection.disconnect()
            } ?: return null
            current = absolutize(current, location)
            if (exhibitIdFromUrl(current) != null) return current
        }
        return current
    }

    private fun absolutize(base: String, location: String): String =
        runCatching { URI(base).resolve(location).toString() }.getOrDefault(location)

    private fun getBody(url: String): String {
        val connection = open(url, followRedirects = true)
        return try {
            val code = connection.responseCode
            if (code !in 200..299) error("服务器返回 $code")
            val stream = connection.inputStream
            stream.use { input ->
                val buffer = ByteArray(8192)
                val output = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_RESPONSE_BYTES) error("response too large")
                    output.write(buffer, 0, read)
                }
                output.toString(Charsets.UTF_8.name())
            }
        } finally {
            connection.disconnect()
        }
    }
}

data class CppEvent(
    val eventId: String,
    val position: String,
    val eventName: String,
    val circleName: String,
    val enterTime: String,
    val isEnded: Boolean,
    val positionName: String = ""
)

data class CppExhibit(
    val exhibitId: String,
    val title: String,
    val events: List<CppEvent>
) {
    val chosenEvent: CppEvent? get() = CppImport.chooseEvent(events)

    val hallId: String
        get() {
            val position = chosenEvent?.position.orEmpty()
            return if (CppImport.positionIsAnnounced(position)) {
                CppImport.hallIdFromPosition(position) ?: CppImport.DEFAULT_HALL_ID
            } else {
                CppImport.DEFAULT_HALL_ID
            }
        }

    val boothCode: String
        get() {
            val position = chosenEvent?.position.orEmpty()
            return if (CppImport.positionIsAnnounced(position)) position.trim() else CppImport.PENDING_BOOTH_CODE
        }

    val boothName: String
        get() {
            val chosen = chosenEvent
            return listOf(chosen?.positionName, chosen?.circleName, title)
                .firstOrNull { !it.isNullOrBlank() }
                ?.trim()
                ?: "CPP-$exhibitId"
        }
}
