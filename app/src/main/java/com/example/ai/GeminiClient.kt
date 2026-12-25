package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

sealed class GeminiResult {
    data class Success(val rawText: String) : GeminiResult()
    data class Failure(val message: String, val isAuthError: Boolean = false) : GeminiResult()
}

/**
 * Gemini API client supporting both:
 * 1. Real-time Gemini Live API over OkHttp WebSocket (BidiGenerateContent) for live models
 *    such as `gemini-3.8-live`, `gemini-live-1`, and `gemini-live-duplex-1`.
 * 2. Standard Gemini REST API (`:generateContent`) for REST models such as
 *    `gemini-3.8-flash`, `gemini-4-hydrogen`, and `gemini-3.5-flash-lite`.
 *
 * Authenticates via the user-entered API key. Never logs keys or secrets.
 */
class GeminiClient(
    private val httpClient: OkHttpClient = defaultClient()
) {
    suspend fun generateReply(
        apiKey: String,
        model: String,
        systemInstruction: String,
        userPrompt: String
    ): GeminiResult = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext GeminiResult.Failure(
                "No Gemini API key configured. Please add your key in Settings.",
                isAuthError = true
            )
        }

        val sanitizedModel = model.trim()
            .removePrefix("models/")
            .ifEmpty { "gemini-3.8-live" }

        if (isLiveModel(sanitizedModel)) {
            generateViaLiveWebSocket(
                apiKey = trimmedKey,
                model = sanitizedModel,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt
            )
        } else {
            generateViaRest(
                apiKey = trimmedKey,
                model = sanitizedModel,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt
            )
        }
    }

    suspend fun testConnection(apiKey: String, model: String): GeminiResult {
        return generateReply(
            apiKey = apiKey,
            model = model,
            systemInstruction = "Respond strictly with JSON: {\"reply\":\"Connected\"}",
            userPrompt = "Ping"
        )
    }

    private suspend fun generateViaRest(
        apiKey: String,
        model: String,
        systemInstruction: String,
        userPrompt: String
    ): GeminiResult {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

        val genConfig = JSONObject()
            .put("temperature", 0.6)
            .put("topP", 0.9)
            .put("maxOutputTokens", 4096)
            .put("responseMimeType", "application/json")

        val thinkingLevel = when {
            model.contains("flash-lite", ignoreCase = true) -> "MINIMAL"
            model.startsWith("gemini-3.8", ignoreCase = true) ||
                model.startsWith("gemini-4-", ignoreCase = true) -> "LOW"
            else -> null
        }
        if (thinkingLevel != null) {
            genConfig.put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
        }

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                )
            )
            put("generationConfig", genConfig)
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = parseApiError(body, response.code)
                    val authError = response.code == 400 || response.code == 401 || response.code == 403
                    return GeminiResult.Failure(errorMsg, isAuthError = authError)
                }
                val text = parseCandidateText(body)
                if (text.isBlank()) {
                    GeminiResult.Failure("Gemini returned an empty response. Please try again.")
                } else {
                    GeminiResult.Success(text)
                }
            }
        } catch (e: IOException) {
            GeminiResult.Failure("Network error: ${e.message ?: "Unable to reach Gemini API."}")
        } catch (e: Exception) {
            GeminiResult.Failure("Request failed: ${e.message ?: "Unexpected error."}")
        }
    }

    private suspend fun generateViaLiveWebSocket(
        apiKey: String,
        model: String,
        systemInstruction: String,
        userPrompt: String
    ): GeminiResult {
        val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8.name())
        val wsUrl =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$encodedKey"

        val result = withTimeoutOrNull(LIVE_TIMEOUT_MS) {
            suspendCancellableCoroutine<GeminiResult> { continuation ->
                val finished = AtomicBoolean(false)
                val sentTurn = AtomicBoolean(false)
                val buffer = StringBuilder()

                fun finish(outcome: GeminiResult, socket: WebSocket?) {
                    if (finished.compareAndSet(false, true)) {
                        runCatching { socket?.close(1000, "Done") }
                        if (continuation.isActive) {
                            continuation.resume(outcome)
                        }
                    }
                }

                val request = Request.Builder().url(wsUrl).build()
                val ws = httpClient.newWebSocket(request, object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val setupFrame = JSONObject().put(
                            "setup",
                            JSONObject()
                                .put("model", "models/$model")
                                .put(
                                    "generationConfig",
                                    JSONObject()
                                        .put("responseModalities", JSONArray().put("TEXT"))
                                        .put("temperature", 0.6)
                                )
                                .put(
                                    "systemInstruction",
                                    JSONObject().put(
                                        "parts",
                                        JSONArray().put(JSONObject().put("text", systemInstruction))
                                    )
                                )
                        )
                        webSocket.send(setupFrame.toString())
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        handleLiveFrame(webSocket, text)
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        handleLiveFrame(webSocket, bytes.utf8())
                    }

                    private fun handleLiveFrame(webSocket: WebSocket, raw: String) {
                        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return

                        root.optJSONObject("error")?.let { errObj ->
                            val msg = errObj.optString("message", "Gemini Live API error.")
                            val code = errObj.optInt("code", 0)
                            finish(
                                GeminiResult.Failure(
                                    if (code != 0) "Gemini Live ($code): $msg" else "Gemini Live: $msg",
                                    isAuthError = code == 400 || code == 401 || code == 403
                                ),
                                webSocket
                            )
                            return
                        }

                        if (root.has("setupComplete") && sentTurn.compareAndSet(false, true)) {
                            val clientTurn = JSONObject().put(
                                "clientContent",
                                JSONObject()
                                    .put(
                                        "turns",
                                        JSONArray().put(
                                            JSONObject()
                                                .put("role", "user")
                                                .put(
                                                    "parts",
                                                    JSONArray().put(JSONObject().put("text", userPrompt))
                                                )
                                        )
                                    )
                                    .put("turnComplete", true)
                            )
                            webSocket.send(clientTurn.toString())
                            return
                        }

                        val serverContent = root.optJSONObject("serverContent") ?: return
                        val modelTurn = serverContent.optJSONObject("modelTurn")
                        val parts = modelTurn?.optJSONArray("parts")
                        if (parts != null) {
                            for (i in 0 until parts.length()) {
                                val partObj = parts.optJSONObject(i) ?: continue
                                // Skip internal thought parts if flagged
                                if (partObj.optBoolean("thought", false)) continue
                                val chunk = partObj.optString("text", "")
                                if (chunk.isNotEmpty()) {
                                    buffer.append(chunk)
                                }
                            }
                        }

                        if (serverContent.optBoolean("turnComplete", false)) {
                            val full = buffer.toString().trim()
                            if (full.isEmpty()) {
                                finish(
                                    GeminiResult.Failure("Gemini Live returned an empty response."),
                                    webSocket
                                )
                            } else {
                                finish(GeminiResult.Success(full), webSocket)
                            }
                        }
                    }

                    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                        val full = buffer.toString().trim()
                        if (full.isNotEmpty()) {
                            finish(GeminiResult.Success(full), webSocket)
                        } else if (code != 1000 && code != 1001) {
                            val detail = reason.ifBlank { "Connection closed ($code)." }
                            finish(
                                GeminiResult.Failure(
                                    "Gemini Live: $detail",
                                    isAuthError = detail.contains("API key", ignoreCase = true) ||
                                        code == 1008 || code == 1007
                                ),
                                webSocket
                            )
                        }
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        val status = response?.code
                        val message = when {
                            status != null -> "Gemini Live error ($status): ${t.message ?: "Connection failed."}"
                            else -> "Gemini Live network error: ${t.message ?: "Unable to connect."}"
                        }
                        finish(
                            GeminiResult.Failure(
                                message,
                                isAuthError = status == 400 || status == 401 || status == 403
                            ),
                            webSocket
                        )
                    }
                })

                continuation.invokeOnCancellation {
                    finished.set(true)
                    runCatching { ws.cancel() }
                }
            }
        }

        return result ?: GeminiResult.Failure("Gemini Live request timed out. Please try again.")
    }

    private fun parseCandidateText(body: String): String {
        return runCatching {
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates") ?: return@runCatching ""
            if (candidates.length() == 0) return@runCatching ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return@runCatching ""
            val parts = content.optJSONArray("parts") ?: return@runCatching ""
            buildString {
                for (i in 0 until parts.length()) {
                    val partObj = parts.optJSONObject(i) ?: continue
                    if (partObj.optBoolean("thought", false)) continue
                    append(partObj.optString("text", ""))
                }
            }.trim()
        }.getOrDefault("")
    }

    private fun parseApiError(body: String, code: Int): String {
        val parsed = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message", "").orEmpty()
        }.getOrDefault("")
        return if (parsed.isNotBlank()) "Gemini API ($code): $parsed" else "Gemini API error ($code)."
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val LIVE_TIMEOUT_MS = 45_000L

        fun isLiveModel(model: String): Boolean {
            return model.contains("live", ignoreCase = true)
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()
    }
}
