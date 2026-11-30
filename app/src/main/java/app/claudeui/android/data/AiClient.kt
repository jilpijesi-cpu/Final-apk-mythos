package app.claudeui.android.data

import app.claudeui.android.core.Catalog
import app.claudeui.android.core.Protocol
import app.claudeui.android.core.Provider
import app.claudeui.android.core.SseParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class Turn(val role: String, val content: String)

data class VerifyResult(
    val ok: Boolean,
    /** true bila server menolak key (401/403); false bila hanya masalah jaringan/kuota. */
    val rejected: Boolean,
    val models: List<String>,
    val message: String?,
)

data class Detection(
    val providerId: String?,
    val models: List<String>,
    val model: String,
    /** true = server penyedia menerima key. */
    val verified: Boolean,
    val message: String?,
)

private fun JSONObject.str(name: String): String = if (isNull(name)) "" else optString(name, "")

object AiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json".toMediaType()

    private fun request(p: Provider, key: String): Request.Builder {
        val b = Request.Builder().header("Content-Type", "application/json")
        return if (p.protocol == Protocol.ANTHROPIC) {
            b.header("x-api-key", key).header("anthropic-version", "2023-06-01")
        } else {
            b.header("Authorization", "Bearer $key")
        }
    }

    private fun readError(body: String?, code: Int): String {
        if (!body.isNullOrBlank()) {
            try {
                val json = JSONObject(body)
                val err = json.opt("error")
                if (err is JSONObject && err.str("message").isNotEmpty()) return err.str("message")
                if (err is String && err.isNotEmpty()) return err
                if (json.str("message").isNotEmpty()) return json.str("message")
                if (json.str("detail").isNotEmpty()) return json.str("detail")
            } catch (_: Exception) {
            }
        }
        return "HTTP $code"
    }

    private suspend fun exec(req: Request): Response = suspendCancellableCoroutine { cont ->
        val call: Call = client.newCall(req)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response)
            }
        })
    }

    private fun parseModels(text: String): List<String> {
        val arr: JSONArray = try {
            val obj = JSONObject(text)
            obj.optJSONArray("data") ?: obj.optJSONArray("models") ?: JSONArray()
        } catch (_: Exception) {
            try {
                JSONArray(text)
            } catch (_: Exception) {
                JSONArray()
            }
        }
        val out = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val el = arr.opt(i)
            val id = when (el) {
                is String -> el
                is JSONObject -> el.str("id").ifEmpty { el.str("name") }
                else -> ""
            }.removePrefix("models/")
            if (id.isNotEmpty() && Catalog.isChatModel(id)) out.add(id)
        }
        return out.toList()
    }

    /** Verifikasi key ke penyedia dan ambil daftar model chat. */
    suspend fun verifyKey(providerId: String, rawKey: String): VerifyResult {
        val p = Catalog.get(providerId)
        val key = rawKey.trim()
        return try {
            if (p.verifyByChat) {
                val body = JSONObject()
                    .put("model", p.defaultModel)
                    .put("max_tokens", 1)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "hi")))
                val req = request(p, key).url("${p.baseUrl}/chat/completions")
                    .post(body.toString().toRequestBody(jsonType)).build()
                exec(req).use { res ->
                    val text = res.body?.string()
                    when {
                        res.code == 401 || res.code == 403 -> VerifyResult(false, true, emptyList(), readError(text, res.code))
                        !res.isSuccessful -> VerifyResult(false, false, emptyList(), readError(text, res.code))
                        else -> VerifyResult(true, false, listOf("sonar", "sonar-pro", "sonar-reasoning", "sonar-reasoning-pro", "sonar-deep-research"), null)
                    }
                }
            } else {
                val url = if (p.protocol == Protocol.ANTHROPIC) "${p.baseUrl}/models?limit=100" else "${p.baseUrl}/models"
                val req = request(p, key).url(url).get().build()
                exec(req).use { res ->
                    val text = res.body?.string()
                    when {
                        res.code == 401 || res.code == 403 || (res.code == 400 && p.id == "gemini") ->
                            VerifyResult(false, true, emptyList(), readError(text, res.code))
                        !res.isSuccessful ->
                            VerifyResult(false, res.code == 404, emptyList(), readError(text, res.code))
                        else -> VerifyResult(true, false, parseModels(text.orEmpty()), null)
                    }
                }
            }
        } catch (e: IOException) {
            VerifyResult(false, false, emptyList(), "Tidak bisa terhubung ke internet")
        } catch (e: IllegalArgumentException) {
            VerifyResult(false, true, emptyList(), "Key mengandung karakter yang tidak valid")
        }
    }

    /** Deteksi otomatis penyedia dari key: tebak dari format, lalu verifikasi ke server. */
    suspend fun detect(raw: String): Detection {
        val key = raw.trim()
        if (key.length < 8 || key.any { it.isWhitespace() }) {
            return Detection(null, emptyList(), "", false, "Key tidak valid")
        }
        val candidates = Catalog.guess(key)
        val results = coroutineScope {
            candidates.map { id -> async { id to verifyKey(id, key) } }.awaitAll()
        }
        val accepted = results.firstOrNull { it.second.ok }
        if (accepted != null) {
            val (id, r) = accepted
            return Detection(id, r.models, Catalog.pickModel(id, r.models), true, null)
        }
        val allRejected = results.all { it.second.rejected }
        if (candidates.size <= 2 && !allRejected) {
            val (id, r) = results.first()
            return Detection(id, emptyList(), Catalog.get(id).defaultModel, false, r.message)
        }
        val message = if (allRejected) "Key ditolak oleh semua penyedia yang dikenal" else results.firstNotNullOfOrNull { it.second.message }
        return Detection(null, emptyList(), "", false, message)
    }

    /**
     * Chat dengan streaming. onDelta(potongan, isThink) dipanggil tiap potongan teks tiba.
     * Membatalkan coroutine menghentikan koneksi; teks yang sudah tiba dipegang pemanggil.
     */
    suspend fun stream(
        providerId: String,
        key: String,
        model: String,
        messages: List<Turn>,
        system: String?,
        onDelta: (String, Boolean) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        val p = Catalog.get(providerId)
        val turns = messages.filter { it.content.isNotBlank() }.dropWhile { it.role != "user" }
        if (turns.isEmpty()) throw IOException("Tidak ada pesan untuk dikirim")
        val anthropic = p.protocol == Protocol.ANTHROPIC

        val body = JSONObject().put("model", model).put("stream", true)
        val arr = JSONArray()
        if (anthropic) {
            body.put("max_tokens", 4096)
            if (!system.isNullOrBlank()) body.put("system", system)
        } else if (!system.isNullOrBlank()) {
            arr.put(JSONObject().put("role", "system").put("content", system))
        }
        turns.forEach { arr.put(JSONObject().put("role", it.role).put("content", it.content)) }
        body.put("messages", arr)

        val url = if (anthropic) "${p.baseUrl}/messages" else "${p.baseUrl}/chat/completions"
        val req = request(p, key.trim()).url(url).post(body.toString().toRequestBody(jsonType)).build()
        val call = client.newCall(req)
        val handle = coroutineContext[Job]?.invokeOnCompletion { cause -> if (cause != null) call.cancel() }
        val full = StringBuilder()

        val sse = SseParser { event, data ->
            if (data.isNotEmpty() && data != "[DONE]") {
                val json = try {
                    JSONObject(data)
                } catch (_: Exception) {
                    null
                }
                if (json != null) {
                    if (anthropic) {
                        val type = json.str("type")
                        if (event == "error" || type == "error") {
                            val msg = json.optJSONObject("error")?.str("message").orEmpty()
                            throw IOException("${p.name}: ${msg.ifEmpty { "Kesalahan stream" }}")
                        }
                        if (type == "content_block_delta") {
                            val d = json.optJSONObject("delta")
                            if (d != null) {
                                when (d.str("type")) {
                                    "text_delta" -> {
                                        val t = d.str("text")
                                        if (t.isNotEmpty()) {
                                            full.append(t)
                                            onDelta(t, false)
                                        }
                                    }
                                    "thinking_delta" -> {
                                        val t = d.str("thinking")
                                        if (t.isNotEmpty()) onDelta(t, true)
                                    }
                                }
                            }
                        }
                    } else {
                        val err = json.optJSONObject("error")
                        if (err != null) throw IOException("${p.name}: ${err.str("message").ifEmpty { "Kesalahan stream" }}")
                        val delta = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")
                        if (delta != null) {
                            val th = delta.str("reasoning_content").ifEmpty { delta.str("reasoning") }
                            if (th.isNotEmpty()) onDelta(th, true)
                            val piece = delta.str("content")
                            if (piece.isNotEmpty()) {
                                full.append(piece)
                                onDelta(piece, false)
                            }
                        }
                    }
                }
            }
        }

        try {
            call.execute().use { res ->
                if (!res.isSuccessful) throw IOException("${p.name}: ${readError(res.body?.string(), res.code)}")
                val source = res.body?.source() ?: throw IOException("${p.name}: respons kosong")
                while (true) {
                    val line = source.readUtf8Line() ?: break
                    sse.line(line)
                }
            }
        } catch (e: IOException) {
            ensureActive() // dibatalkan pengguna -> lempar CancellationException
            if (full.isEmpty()) throw e // koneksi putus di tengah jalan: simpan teks yang sudah tiba
        } finally {
            handle?.dispose()
        }
        if (full.isEmpty()) "(Balasan kosong)" else full.toString()
    }
}
