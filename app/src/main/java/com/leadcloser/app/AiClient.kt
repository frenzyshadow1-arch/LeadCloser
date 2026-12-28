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
        message: String
    ): AiClassificationResult = withContext(Dispatchers.IO) {
        val baseUrl = settings.apiBaseUrl.trim().trimEnd('/')
        if (baseUrl.isEmpty()) {
            return@withContext AiClassificationResult(
                isClientLead = false,
                summary = "",
                replies = emptyList(),
                error = "API Base URL is empty. Configure it in Settings."
            )
        }

        val endpoint = if (baseUrl.endsWith("/chat/completions")) {
            baseUrl
        } else {
            "$baseUrl/chat/completions"
        }

        val systemPrompt = """
            You are a sales assistant for an Indian web/bot development studio.
            Classify whether the incoming message is a real business/client lead.
            is_client_lead MUST be true ONLY if the message is about website, catalog, bot, pricing, demo, or business inquiry.
            Otherwise set is_client_lead to false.
            Return ONLY valid JSON with no markdown or extra text in this exact schema:
            {"is_client_lead": boolean, "summary": "1 short line", "replies": ["reply1", "reply2", "reply3"]}
            Rules for replies:
            - Short, polite Hinglish messages.
            - Include the demo link ${settings.demoUrl} when relevant.
            - Always provide 3 distinct reply options when is_client_lead is true.
        """.trimIndent()

        val userPrompt = "Platform: $platform\nSender: $sender\nMessage: $message"

        val payload = JSONObject().apply {
            put("model", settings.model.ifBlank { AppSettings.DEFAULT_MODEL })
            put("temperature", 0.3)
            put("enable_thinking", false)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                }
            )
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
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
                return@withContext AiClassificationResult(
                    isClientLead = false,
                    summary = "",
                    replies = emptyList(),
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

            parseModelJson(content, settings.demoUrl)
        } catch (e: Exception) {
            AiClassificationResult(
                isClientLead = false,
                summary = "",
                replies = emptyList(),
                error = e.message ?: "Request failed"
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseModelJson(rawContent: String, demoUrl: String): AiClassificationResult {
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
            replies = replies.take(3)
        )
    }
}
