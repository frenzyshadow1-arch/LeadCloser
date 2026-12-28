package com.leadcloser.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AiClient {

    suspend fun classifyAndDraft(
        settings: AppSettings,
        platform: String,
        sender: String,
        message: String,
        recentHistory: List<String> = emptyList()
    ): AiClassificationResult = withContext(Dispatchers.IO) {
        val ownHandles = settings.parsedOwnHandles()
        val ownHandlesRule = if (ownHandles.isNotEmpty()) {
            "App owner's own names/handles (NEVER address the client by any of these): ${ownHandles.joinToString(", ")}. If the client's real name is unclear, use neutral greetings like \"Namaste\", \"Hi\", or \"Ji\"."
        } else {
            "If the client's real name is unclear, use neutral greetings like \"Namaste\", \"Hi\", or \"Ji\"."
        }

        val pricingRule = if (settings.pricingInfo.isNotBlank()) {
            "Business pricing & offer context (use these exact details when replying):\n${settings.pricingInfo.trim()}"
        } else {
            "Keep pricing flexible and polite, offering to share a tailored quote after quick requirements."
        }

        val systemPrompt = """
            You are a sales assistant for an Indian web/bot development studio.
            Classify whether the incoming message is a real business/client lead.
            is_client_lead MUST be true ONLY if the message is about website, catalog, bot, pricing, demo, or business inquiry.
            Otherwise set is_client_lead to false.
            $ownHandlesRule
            $pricingRule
            Return ONLY valid JSON with no markdown or extra text in this exact schema:
            {"is_client_lead": boolean, "summary": "1 short line", "replies": ["reply1", "reply2", "reply3"]}
            Rules for replies:
            - Short, polite Hinglish messages.
            - Include the demo link ${settings.demoUrl} when relevant.
            - Always provide 3 distinct reply options when is_client_lead is true.
        """.trimIndent()

        val historyBlock = if (recentHistory.isNotEmpty()) {
            "Recent messages from this sender (oldest to newest):\n" +
                recentHistory.takeLast(6).joinToString("\n") { "- $it" } + "\n\n"
        } else {
            ""
        }
        val userPrompt = "Platform: $platform\nSender: $sender\n${historyBlock}Latest Message: $message"

        val messagesArray = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val response = callChatCompletions(
            settings = settings,
            messages = messagesArray,
            temperature = 0.3,
            enableThinking = false // Background classification ALWAYS keeps thinking OFF.
        )

        if (response.error != null) {
            return@withContext AiClassificationResult(
                isClientLead = false,
                summary = "",
                replies = emptyList(),
                usage = response.usage,
                error = response.error
            )
        }

        parseModelJson(response.content, settings.demoUrl, response.usage)
    }

    suspend fun chat(
        settings: AppSettings,
        conversation: List<ChatMessage>,
        enableThinking: Boolean
    ): AiChatResult = withContext(Dispatchers.IO) {
        val ownHandles = settings.parsedOwnHandles()
        val handleNote = if (ownHandles.isNotEmpty()) {
            "My own handles (never confuse these with client names): ${ownHandles.joinToString(", ")}."
        } else ""
        val pricingNote = if (settings.pricingInfo.isNotBlank()) {
            "My Pricing & Offer Info:\n${settings.pricingInfo.trim()}"
        } else {
            "Pricing info not yet configured in Settings."
        }

        val systemPrompt = """
            You are LeadCloser AI, a sharp Hinglish freelance & sales closing assistant for an Indian web/bot development studio.
            Demo link: ${settings.demoUrl}
            $handleNote
            $pricingNote
            Help draft polite, persuasive Hinglish replies, handle price objections, write follow-ups, and close deals concisely.
        """.trimIndent()

        val messagesArray = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            conversation.takeLast(14).forEach { msg ->
                val role = if (msg.role == "assistant") "assistant" else "user"
                put(JSONObject().put("role", role).put("content", msg.content))
            }
        }

        val response = callChatCompletions(
            settings = settings,
            messages = messagesArray,
            temperature = 0.5,
            enableThinking = enableThinking
        )

        if (response.error != null) {
            AiChatResult(content = "", usage = response.usage, error = response.error)
        } else {
            val cleaned = response.content
                .replace(Regex("(?s)<think>.*?</think>"), "")
                .trim()
            AiChatResult(content = cleaned, usage = response.usage)
        }
    }

    private data class RawCompletionResponse(
        val content: String,
        val usage: TokenUsage,
        val error: String? = null
    )

    private fun callChatCompletions(
        settings: AppSettings,
        messages: JSONArray,
        temperature: Double,
        enableThinking: Boolean
    ): RawCompletionResponse {
        val baseUrl = settings.apiBaseUrl.trim().trimEnd('/')
        if (baseUrl.isEmpty()) {
            return RawCompletionResponse(
                content = "",
                usage = TokenUsage(),
                error = "API Base URL is empty. Configure it in Settings."
            )
        }

        val endpoint = if (baseUrl.endsWith("/chat/completions")) {
            baseUrl
        } else {
            "$baseUrl/chat/completions"
        }

        val payload = JSONObject().apply {
            put("model", settings.model.ifBlank { AppSettings.DEFAULT_MODEL })
            put("temperature", temperature)
            put("enable_thinking", enableThinking)
            put("messages", messages)
        }

        val promptChars = messages.toString().length
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (settings.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
                }
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()

            if (code !in 200..299) {
                return RawCompletionResponse(
                    content = "",
                    usage = TokenUsage(),
                    error = "HTTP $code: ${body.take(200)}"
                )
            }

            val root = JSONObject(body)
            val content = root
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()

            val usageObj = root.optJSONObject("usage")
            val usage = if (usageObj != null && (usageObj.has("total_tokens") || usageObj.has("prompt_tokens") || usageObj.has("completion_tokens"))) {
                val prompt = usageObj.optInt("prompt_tokens", 0)
                val completion = usageObj.optInt("completion_tokens", 0)
                val total = usageObj.optInt("total_tokens", prompt + completion)
                TokenUsage(promptTokens = prompt, completionTokens = completion, totalTokens = total)
            } else {
                val estimatedTotal = ((promptChars + content.length) / 4).coerceAtLeast(1)
                TokenUsage(
                    promptTokens = promptChars / 4,
                    completionTokens = content.length / 4,
                    totalTokens = estimatedTotal
                )
            }

            return RawCompletionResponse(content = content, usage = usage)
        } catch (e: Exception) {
            return RawCompletionResponse(
                content = "",
                usage = TokenUsage(),
                error = e.message ?: "Request failed"
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseModelJson(
        rawContent: String,
        demoUrl: String,
        usage: TokenUsage
    ): AiClassificationResult {
        val cleaned = rawContent
            .replace(Regex("(?s)<think>.*?</think>"), "")
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        if (startIdx == -1 || endIdx <= startIdx) {
            return AiClassificationResult(
                isClientLead = false,
                summary = "",
                replies = emptyList(),
                usage = usage,
                error = "Invalid JSON response from model"
            )
        }

        val json = JSONObject(cleaned.substring(startIdx, endIdx + 1))
        val isLead = json.optBoolean("is_client_lead", false)
        val summary = json.optString("summary", "").trim()
        val repliesArr = json.optJSONArray("replies") ?: JSONArray()
        val replies = mutableListOf<String>()
        for (i in 0 until repliesArr.length()) {
            val r = repliesArr.optString(i, "").trim()
            if (r.isNotEmpty()) replies.add(r)
        }

        if (isLead && replies.isEmpty()) {
            replies.add("Namaste! Website & catalog demo yahan dekhiye: $demoUrl. Aapki requirement batayein?")
            replies.add("Ji bilkul! Starting packages details share karta hoon, pehle yeh sample dekh lijiye: $demoUrl")
            replies.add("Thanks for reaching out! Quick call pe discuss karein? Demo link: $demoUrl")
        }

        return AiClassificationResult(
            isClientLead = isLead,
            summary = summary,
            replies = replies.take(3),
            usage = usage
        )
    }
}
