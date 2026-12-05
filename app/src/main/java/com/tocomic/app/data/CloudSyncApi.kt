package com.tocomic.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** 云端返回的失败类别，UI 依此决定提示文案。 */
enum class CloudFailure {
    Network,
    Unauthorized,
    NotFound,
    NotMember,
    NotOwner,
    ShareEnded,
    QuotaExceeded,
    TooLarge,
    Conflict,
    Server
}

class CloudSyncException(val failure: CloudFailure, val revision: Int = 0) : Exception(failure.name)

/** 活动的四个描述字段，与快照一起同步。 */
data class ActivityMeta(
    val title: String,
    val subtitle: String,
    val year: String,
    val note: String
)

/** 云端返回的一份活动内容。 */
data class RemoteActivity(
    val activityId: String,
    val role: CloudRoleValue,
    val shared: Boolean,
    val revision: Int,
    val title: String,
    val subtitle: String,
    val year: String,
    val note: String,
    val snapshot: String
) {
    val meta: ActivityMeta get() = ActivityMeta(title, subtitle, year, note)
}

enum class CloudRoleValue { Owner, Member }

object CloudSyncApi {
    private const val BASE = "https://269278.xyz/api"
    private const val MAX_RESPONSE_BYTES = 12 * 1024 * 1024

    private fun signature(clientId: String, secret: String, timestamp: Long): String {
        if (secret.isBlank()) return ""
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal("$clientId:$timestamp".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun readLimited(connection: HttpURLConnection): String {
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        stream ?: return ""
        return stream.use { input ->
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
    }

    private fun execute(method: String, path: String, body: JSONObject?): JSONObject {
        val connection = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 20_000
            connection.readTimeout = 20_000
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { stream ->
                    stream.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }
            val raw = readLimited(connection)
            val code = connection.responseCode
            val parsed = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            if (code !in 200..299) throw failureOf(code, parsed)
            return parsed
        } finally {
            connection.disconnect()
        }
    }

    private fun failureOf(code: Int, body: JSONObject): CloudSyncException {
        val error = body.optString("error")
        val failure = when {
            code == 401 -> CloudFailure.Unauthorized
            code == 404 -> CloudFailure.NotFound
            error == "share_ended" || code == 410 -> CloudFailure.ShareEnded
            error == "conflict" -> CloudFailure.Conflict
            error == "not_owner" -> CloudFailure.NotOwner
            code == 403 -> CloudFailure.NotMember
            error == "quota_exceeded" -> CloudFailure.QuotaExceeded
            code == 413 -> CloudFailure.TooLarge
            else -> CloudFailure.Server
        }
        return CloudSyncException(failure, body.optInt("revision", 0))
    }

    private fun signedBody(clientId: String, secret: String): JSONObject {
        val timestamp = System.currentTimeMillis()
        return JSONObject().apply {
            put("clientId", clientId)
            put("ts", timestamp)
            put("sig", signature(clientId, secret, timestamp))
        }
    }

    private fun signedQuery(clientId: String, secret: String): String {
        val timestamp = System.currentTimeMillis()
        val sig = URLEncoder.encode(signature(clientId, secret, timestamp), Charsets.UTF_8.name())
        val id = URLEncoder.encode(clientId, Charsets.UTF_8.name())
        return "clientId=$id&ts=$timestamp&sig=$sig"
    }

    private fun parseActivity(body: JSONObject): RemoteActivity = RemoteActivity(
        activityId = body.optString("activityId"),
        role = if (body.optString("role") == "owner") CloudRoleValue.Owner else CloudRoleValue.Member,
        shared = body.optBoolean("shared", true),
        revision = body.optInt("revision", 0),
        title = body.optString("title"),
        subtitle = body.optString("subtitle"),
        year = body.optString("year"),
        note = body.optString("note"),
        snapshot = body.optString("snapshot")
    )

    /** 新设备领取同步身份；已存在身份的客户端会拿到 409，由调用方换新身份重试。 */
    suspend fun ensureIdentity(clientId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val response = execute("POST", "/identity", JSONObject().apply { put("clientId", clientId) })
            response.optString("secret").takeIf { it.isNotBlank() } ?: throw CloudSyncException(CloudFailure.Server)
        }
    }

    suspend fun create(
        clientId: String,
        secret: String,
        meta: ActivityMeta,
        snapshot: String
    ): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = signedBody(clientId, secret).apply {
                put("title", meta.title)
                put("subtitle", meta.subtitle)
                put("year", meta.year)
                put("note", meta.note)
                put("snapshot", snapshot)
            }
            val response = execute("POST", "/activities", body)
            val activityId = response.optString("activityId")
            if (activityId.isBlank()) throw CloudSyncException(CloudFailure.Server)
            activityId to response.optInt("revision", 1)
        }
    }

    suspend fun push(
        clientId: String,
        secret: String,
        activityId: String,
        meta: ActivityMeta,
        snapshot: String,
        baseRevision: Int
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val body = signedBody(clientId, secret).apply {
                put("title", meta.title)
                put("subtitle", meta.subtitle)
                put("year", meta.year)
                put("note", meta.note)
                put("snapshot", snapshot)
                put("baseRevision", baseRevision)
            }
            execute("PUT", "/activities/$activityId", body).optInt("revision", baseRevision + 1)
        }
    }

    suspend fun fetch(clientId: String, secret: String, activityId: String): Result<RemoteActivity> =
        withContext(Dispatchers.IO) {
            runCatching {
                parseActivity(execute("GET", "/activities/$activityId?${signedQuery(clientId, secret)}", null))
            }
        }

    suspend fun join(clientId: String, secret: String, activityId: String): Result<RemoteActivity> =
        withContext(Dispatchers.IO) {
            runCatching {
                parseActivity(execute("POST", "/activities/$activityId/join", signedBody(clientId, secret)))
            }
        }

    suspend fun leave(clientId: String, secret: String, activityId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                execute("POST", "/activities/$activityId/leave", signedBody(clientId, secret))
                Unit
            }
        }

    suspend fun unshare(clientId: String, secret: String, activityId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                execute("POST", "/activities/$activityId/unshare", signedBody(clientId, secret))
                Unit
            }
        }
}
