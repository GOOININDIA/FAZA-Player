package com.example.ai.data

import com.example.ai.model.FazaAiCapabilityMode
import com.example.ai.model.FazaAiCredentials
import com.example.ai.model.FazaAiMessage
import com.example.ai.model.FazaAiProvider
import com.example.ai.model.FazaAiRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

sealed interface FazaAiStreamEvent {
    data class Status(val message: String) : FazaAiStreamEvent
    data class Delta(val textChunk: String) : FazaAiStreamEvent
    data object Completed : FazaAiStreamEvent
}

sealed interface SseParseResult {
    data class Token(val text: String) : SseParseResult
    data object Done : SseParseResult
    data object Ignore : SseParseResult
}

class FazaAiMissingKeyException(message: String) : IllegalStateException(message)
class FazaAiApiException(val httpCode: Int, message: String) : IOException(message)

class FazaAiApiClient(
    private val okHttpClient: OkHttpClient = defaultHttpClient(),
    private val maxRetries: Int = 2
) {

    fun streamChatCompletion(
        credentials: FazaAiCredentials,
        mode: FazaAiCapabilityMode,
        historyMessages: List<FazaAiMessage>
    ): Flow<FazaAiStreamEvent> = flow {
        validateCredentialsOrThrow(credentials)
        val request = buildHttpRequest(
            credentials = credentials,
            systemPrompt = mode.systemPrompt,
            historyMessages = historyMessages
        )

        var attempt = 0
        var hasEmittedTokens = false
        val retryDelaysMs = longArrayOf(650L, 1500L)

        while (true) {
            val call = okHttpClient.newCall(request)
            val completionHandle = coroutineContext[Job]?.invokeOnCompletion {
                call.cancel()
            }

            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        val rawError = runCatching { response.body?.string().orEmpty() }.getOrDefault("")
                        val friendlyMessage = formatHttpErrorMessage(
                            provider = credentials.provider,
                            code = response.code,
                            rawBody = rawError
                        )
                        if (isTransientStatus(response.code) && attempt < maxRetries && !hasEmittedTokens) {
                            attempt++
                            emit(FazaAiStreamEvent.Status("Provider busy (${response.code}). Retrying ($attempt/$maxRetries)…"))
                        } else {
                            throw FazaAiApiException(response.code, friendlyMessage)
                        }
                    } else {
                        val contentType = response.header("Content-Type").orEmpty().lowercase()
                        val body = response.body
                            ?: throw FazaAiApiException(response.code, "Empty response body from ${credentials.provider.displayName}.")

                        if (contentType.contains("application/json") && !contentType.contains("text/event-stream")) {
                            val rawJson = body.string()
                            val extracted = extractNonStreamContent(credentials.provider, rawJson)
                            if (extracted.isEmpty()) {
                                throw FazaAiApiException(response.code, "No text output returned by ${credentials.provider.displayName}.")
                            }
                            hasEmittedTokens = true
                            emit(FazaAiStreamEvent.Delta(extracted))
                            emit(FazaAiStreamEvent.Completed)
                            return@flow
                        }

                        val source = body.source()
                        while (true) {
                            if (coroutineContext[Job]?.isActive == false) {
                                call.cancel()
                                throw CancellationException("Generation cancelled by user")
                            }
                            val line = source.readUtf8Line() ?: break
                            when (val parsed = parseSseLine(credentials.provider, line)) {
                                is SseParseResult.Done -> {
                                    emit(FazaAiStreamEvent.Completed)
                                    return@flow
                                }
                                is SseParseResult.Token -> {
                                    if (parsed.text.isNotEmpty()) {
                                        hasEmittedTokens = true
                                        emit(FazaAiStreamEvent.Delta(parsed.text))
                                    }
                                }
                                is SseParseResult.Ignore -> Unit
                            }
                        }

                        if (hasEmittedTokens) {
                            emit(FazaAiStreamEvent.Completed)
                            return@flow
                        } else {
                            throw FazaAiApiException(response.code, "Stream ended without any output from ${credentials.provider.displayName}.")
                        }
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (io: IOException) {
                if (io is FazaAiApiException && !isTransientStatus(io.httpCode)) {
                    throw io
                }
                if (attempt >= maxRetries || hasEmittedTokens) {
                    throw io
                }
                attempt++
                emit(FazaAiStreamEvent.Status("Connection issue. Retrying ($attempt/$maxRetries)…"))
            } finally {
                completionHandle?.dispose()
            }

            val waitMs = retryDelaysMs.getOrElse(attempt - 1) { 1500L }
            delay(waitMs)
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val MAX_HISTORY_MESSAGES = 20

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        fun validateCredentialsOrThrow(credentials: FazaAiCredentials) {
            if (credentials.apiKey.trim().isEmpty()) {
                throw FazaAiMissingKeyException("Add your AI API key first to start chatting with FAZA Ai.")
            }
            val url = credentials.effectiveBaseUrl
            if (!url.startsWith("https://", ignoreCase = true) && !url.startsWith("http://", ignoreCase = true)) {
                throw FazaAiMissingKeyException("Enter a valid API base URL starting with https://.")
            }
            if (credentials.effectiveModelId.isEmpty()) {
                throw FazaAiMissingKeyException("Enter a model ID for ${credentials.provider.displayName}.")
            }
        }

        fun buildHttpRequest(
            credentials: FazaAiCredentials,
            systemPrompt: String,
            historyMessages: List<FazaAiMessage>
        ): Request {
            val url = resolveEndpointUrl(credentials)
            val bodyJson = buildRequestJson(
                provider = credentials.provider,
                modelId = credentials.effectiveModelId,
                systemPrompt = systemPrompt,
                historyMessages = historyMessages
            )

            val builder = Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "text/event-stream")

            when (credentials.provider) {
                FazaAiProvider.OPENAI, FazaAiProvider.CUSTOM -> {
                    builder.addHeader("Authorization", "Bearer ${credentials.apiKey.trim()}")
                }
                FazaAiProvider.GEMINI -> {
                    builder.addHeader("x-goog-api-key", credentials.apiKey.trim())
                }
                FazaAiProvider.CLAUDE -> {
                    builder.addHeader("x-api-key", credentials.apiKey.trim())
                    builder.addHeader("anthropic-version", "2023-06-01")
                }
            }

            return builder
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()
        }

        fun resolveEndpointUrl(credentials: FazaAiCredentials): String {
            val base = credentials.effectiveBaseUrl.trimEnd('/')
            return when (credentials.provider) {
                FazaAiProvider.OPENAI, FazaAiProvider.CUSTOM -> {
                    if (base.endsWith("/chat/completions", ignoreCase = true)) base
                    else "$base/chat/completions"
                }
                FazaAiProvider.GEMINI -> {
                    if (base.contains(":streamGenerateContent", ignoreCase = true)) {
                        if (base.contains("alt=sse", ignoreCase = true)) base else "$base?alt=sse"
                    } else {
                        val model = credentials.effectiveModelId.removePrefix("models/")
                        "$base/models/$model:streamGenerateContent?alt=sse"
                    }
                }
                FazaAiProvider.CLAUDE -> {
                    if (base.endsWith("/messages", ignoreCase = true)) base
                    else "$base/messages"
                }
            }
        }

        fun buildRequestJson(
            provider: FazaAiProvider,
            modelId: String,
            systemPrompt: String,
            historyMessages: List<FazaAiMessage>
        ): String {
            val cleanHistory = historyMessages
                .filter { !it.isError && it.content.isNotBlank() && it.role != FazaAiRole.SYSTEM }
                .takeLast(MAX_HISTORY_MESSAGES)

            return when (provider) {
                FazaAiProvider.OPENAI, FazaAiProvider.CUSTOM -> {
                    val messagesArray = JSONArray()
                    if (systemPrompt.isNotBlank()) {
                        messagesArray.put(
                            JSONObject()
                                .put("role", FazaAiRole.SYSTEM.apiValue)
                                .put("content", systemPrompt)
                        )
                    }
                    cleanHistory.forEach { msg ->
                        messagesArray.put(
                            JSONObject()
                                .put("role", msg.role.apiValue)
                                .put("content", msg.content)
                        )
                    }
                    JSONObject()
                        .put("model", modelId)
                        .put("messages", messagesArray)
                        .put("stream", true)
                        .toString()
                }
                FazaAiProvider.GEMINI -> {
                    val contentsArray = JSONArray()
                    cleanHistory.forEach { msg ->
                        val geminiRole = if (msg.role == FazaAiRole.ASSISTANT) "model" else "user"
                        contentsArray.put(
                            JSONObject()
                                .put("role", geminiRole)
                                .put(
                                    "parts",
                                    JSONArray().put(JSONObject().put("text", msg.content))
                                )
                        )
                    }
                    val root = JSONObject().put("contents", contentsArray)
                    if (systemPrompt.isNotBlank()) {
                        root.put(
                            "systemInstruction",
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", systemPrompt))
                            )
                        )
                    }
                    root.toString()
                }
                FazaAiProvider.CLAUDE -> {
                    val messagesArray = JSONArray()
                    cleanHistory.forEach { msg ->
                        val claudeRole = if (msg.role == FazaAiRole.ASSISTANT) "assistant" else "user"
                        messagesArray.put(
                            JSONObject()
                                .put("role", claudeRole)
                                .put("content", msg.content)
                        )
                    }
                    val root = JSONObject()
                        .put("model", modelId)
                        .put("max_tokens", 4096)
                        .put("messages", messagesArray)
                        .put("stream", true)
                    if (systemPrompt.isNotBlank()) {
                        root.put("system", systemPrompt)
                    }
                    root.toString()
                }
            }
        }

        fun parseSseLine(provider: FazaAiProvider, rawLine: String): SseParseResult {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith(":")) return SseParseResult.Ignore
            if (line.startsWith("event:")) {
                val eventName = line.removePrefix("event:").trim()
                return if (eventName == "message_stop") SseParseResult.Done else SseParseResult.Ignore
            }

            val payload = when {
                line.startsWith("data:") -> line.removePrefix("data:").trim()
                line.startsWith("{") -> line
                else -> return SseParseResult.Ignore
            }

            if (payload == "[DONE]") return SseParseResult.Done
            if (!payload.startsWith("{")) return SseParseResult.Ignore

            return runCatching {
                val json = JSONObject(payload)
                when (provider) {
                    FazaAiProvider.OPENAI, FazaAiProvider.CUSTOM -> {
                        val delta = extractOpenAiDelta(json)
                        if (delta.isNotEmpty()) SseParseResult.Token(delta) else SseParseResult.Ignore
                    }
                    FazaAiProvider.GEMINI -> {
                        val delta = extractGeminiText(json)
                        if (delta.isNotEmpty()) SseParseResult.Token(delta) else SseParseResult.Ignore
                    }
                    FazaAiProvider.CLAUDE -> {
                        val type = json.optString("type", "")
                        if (type == "message_stop") return@runCatching SseParseResult.Done
                        val delta = extractClaudeDelta(json)
                        if (delta.isNotEmpty()) SseParseResult.Token(delta) else SseParseResult.Ignore
                    }
                }
            }.getOrDefault(SseParseResult.Ignore)
        }

        fun extractNonStreamContent(provider: FazaAiProvider, rawJson: String): String {
            return runCatching {
                val json = JSONObject(rawJson)
                when (provider) {
                    FazaAiProvider.OPENAI, FazaAiProvider.CUSTOM -> extractOpenAiDelta(json)
                    FazaAiProvider.GEMINI -> extractGeminiText(json)
                    FazaAiProvider.CLAUDE -> extractClaudeDelta(json)
                }
            }.getOrDefault("")
        }

        private fun extractOpenAiDelta(json: JSONObject): String {
            val choices = json.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val first = choices.optJSONObject(0)
                if (first != null) {
                    val delta = first.optJSONObject("delta")
                    if (delta != null) {
                        val c = delta.optString("content", "")
                        if (c.isNotEmpty()) return c
                        val t = delta.optString("text", "")
                        if (t.isNotEmpty()) return t
                    }
                    val message = first.optJSONObject("message")
                    if (message != null) {
                        val c = message.optString("content", "")
                        if (c.isNotEmpty()) return c
                    }
                    val choiceText = first.optString("text", "")
                    if (choiceText.isNotEmpty()) return choiceText
                }
            }
            return json.optString("content", "")
                .ifEmpty { json.optString("delta", "") }
                .ifEmpty { json.optString("response", "") }
        }

        private fun extractGeminiText(json: JSONObject): String {
            val candidates = json.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                if (partText.isNotEmpty()) sb.append(partText)
            }
            return sb.toString()
        }

        private fun extractClaudeDelta(json: JSONObject): String {
            val deltaObj = json.optJSONObject("delta")
            if (deltaObj != null) {
                val text = deltaObj.optString("text", "")
                if (text.isNotEmpty()) return text
            }
            val contentArr = json.optJSONArray("content")
            if (contentArr != null && contentArr.length() > 0) {
                val sb = StringBuilder()
                for (i in 0 until contentArr.length()) {
                    val text = contentArr.optJSONObject(i)?.optString("text", "").orEmpty()
                    if (text.isNotEmpty()) sb.append(text)
                }
                if (sb.isNotEmpty()) return sb.toString()
            }
            return json.optString("completion", "")
        }

        fun isTransientStatus(code: Int): Boolean =
            code == 408 || code == 429 || code in 500..599

        fun formatHttpErrorMessage(provider: FazaAiProvider, code: Int, rawBody: String): String {
            val extractedMessage = runCatching {
                val obj = JSONObject(rawBody)
                obj.optJSONObject("error")?.optString("message", "")
                    ?.takeIf { it.isNotBlank() }
                    ?: obj.optString("message", "").takeIf { it.isNotBlank() }
                    ?: obj.optString("detail", "").takeIf { it.isNotBlank() }
            }.getOrNull()

            return when (code) {
                401, 403 -> extractedMessage ?: "Invalid ${provider.displayName} API key ($code). Tap Change Key to update it."
                404 -> extractedMessage ?: "${provider.displayName} endpoint or model not found (404)."
                429 -> extractedMessage ?: "${provider.displayName} rate limit or quota reached (429)."
                in 500..599 -> extractedMessage ?: "${provider.displayName} service temporarily unavailable ($code)."
                else -> extractedMessage ?: "${provider.displayName} request failed (HTTP $code)."
            }
        }
    }
}
