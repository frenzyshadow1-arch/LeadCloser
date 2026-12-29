package com.leadcloser.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object AiClient {

    private val THINK_TAG_REGEX = Regex("(?s)<think>.*?</think>")
    private val APP_ACTION_REGEX = Regex("(?s)<APP_ACTION>\\s*(.*?)\\s*</APP_ACTION>")

    private fun normalizedRootBaseUrl(rawBaseUrl: String): String {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        return trimmed.removeSuffix("/chat/completions").removeSuffix("/models").trimEnd('/')
    }

    data class RouteCandidate(
        val settings: AppSettings,
        val profileKey: String,
        val providerLabel: String,
        val modelId: String
    )

    fun resolveRouteCandidates(context: Context, settings: AppSettings): List<RouteCandidate> {
        val profiles = LeadStore.refreshProfiles(context)
        val models = LeadStore.refreshModels(context)

        val activeProvider = settings.detectedProvider.ifBlank {
            ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey, models)
        }

        // Explicit manual model selected
        if (settings.model.isNotBlank() && !settings.model.equals(AppSettings.AUTO_MODEL_ID, ignoreCase = true)) {
            return listOf(
                RouteCandidate(
                    settings = settings,
                    profileKey = settings.activeProfileKey(),
                    providerLabel = activeProvider,
                    modelId = settings.model
                )
            )
        }

        val candidates = mutableListOf<RouteCandidate>()
        val seen = mutableSetOf<String>()

        fun addCandidate(s: AppSettings, pKey: String, pLabel: String, modelId: String) {
            if (s.apiBaseUrl.isBlank() || modelId.isBlank()) return
            val sig = "$pKey|$modelId"
            if (seen.add(sig)) {
                candidates.add(RouteCandidate(s.copy(model = modelId), pKey, pLabel, modelId))
            }
        }

        // 1. Prioritize verified WORKING models across active + saved profiles
        val workingModels = models.filter { it.accessStatus == ModelAccessStatus.WORKING }
        workingModels.forEach { m ->
            val matchProfile = profiles.firstOrNull { it.id == m.profileKey || it.baseUrl.trimEnd('/').equals(m.profileKey, ignoreCase = true) }
            when {
                m.profileKey.isBlank() || m.profileKey == settings.activeProfileKey() ->
                    addCandidate(settings, settings.activeProfileKey(), activeProvider, m.id)
                matchProfile != null ->
                    addCandidate(
                        settings.copy(
                            apiBaseUrl = matchProfile.baseUrl,
                            apiKey = matchProfile.apiKey,
                            detectedProvider = matchProfile.detectedCompany,
                            activeProfileId = matchProfile.id
                        ),
                        matchProfile.id,
                        matchProfile.detectedCompany,
                        m.id
                    )
            }
        }

        // 2. Active profile's free / unknown models (skip CREDITS_REQUIRED & NO_ACCESS)
        val activeKey = settings.activeProfileKey()
        models
            .filter {
                (it.profileKey.isBlank() || it.profileKey == activeKey) &&
                    it.accessStatus != ModelAccessStatus.CREDITS_REQUIRED &&
                    it.accessStatus != ModelAccessStatus.NO_ACCESS
            }
            .take(5)
            .forEach { m -> addCandidate(settings, activeKey, activeProvider, m.id) }

        // 3. Fallback to any other saved profiles' first accessible models
        profiles.forEach { p ->
            if (p.baseUrl.isBlank()) return@forEach
            val pSettings = settings.copy(
                apiBaseUrl = p.baseUrl,
                apiKey = p.apiKey,
                detectedProvider = p.detectedCompany,
                activeProfileId = p.id
            )
            models
                .filter {
                    it.profileKey == p.id &&
                        it.accessStatus != ModelAccessStatus.CREDITS_REQUIRED &&
                        it.accessStatus != ModelAccessStatus.NO_ACCESS
                }
                .take(2)
                .forEach { m -> addCandidate(pSettings, p.id, p.detectedCompany, m.id) }
        }

        if (candidates.isEmpty() && settings.apiBaseUrl.isNotBlank()) {
            addCandidate(settings, activeKey, activeProvider, AppSettings.DEFAULT_MODEL)
        }
        return candidates.take(6)
    }

    suspend fun classifyAndDraft(
        settings: AppSettings,
        platform: String,
        sender: String,
        message: String,
        recentHistory: List<String> = emptyList(),
        context: Context? = null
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

        val candidates = if (context != null) {
            resolveRouteCandidates(context, settings)
        } else {
            listOf(
                RouteCandidate(
                    settings = settings,
                    profileKey = settings.activeProfileKey(),
                    providerLabel = settings.detectedProvider.ifBlank { ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey) },
                    modelId = settings.model.takeUnless { it.equals(AppSettings.AUTO_MODEL_ID, ignoreCase = true) } ?: AppSettings.DEFAULT_MODEL
                )
            )
        }

        var lastResponse = RawCompletionResponse("", TokenUsage(), error = "No configured AI provider")
        var usedModel = ""
        var usedProvider = ""

        for (candidate in candidates) {
            val response = callChatCompletions(
                settings = candidate.settings,
                messages = messagesArray,
                temperature = 0.3,
                enableThinking = false
            )
            usedModel = candidate.modelId
            usedProvider = candidate.providerLabel

            if (context != null) {
                LeadStore.recordProfileUsage(context, candidate.profileKey, response.usage.totalTokens, response.remoteQuota)
                if (response.error == null) {
                    LeadStore.updateModelAccessStatus(context, candidate.modelId, candidate.profileKey, ModelAccessStatus.WORKING)
                } else {
                    classifyStatusFromHttp(response.httpCode)?.let { st ->
                        LeadStore.updateModelAccessStatus(context, candidate.modelId, candidate.profileKey, st)
                    }
                }
            }

            if (response.error == null) {
                return@withContext parseModelJson(
                    response.content,
                    settings.demoUrl,
                    response.usage,
                    response.remoteQuota,
                    usedModel,
                    usedProvider
                )
            }
            lastResponse = response
            if (response.httpCode !in listOf(402, 403, 404, 429)) break
        }

        AiClassificationResult(
            isClientLead = false,
            summary = "",
            replies = emptyList(),
            usage = lastResponse.usage,
            remoteQuota = lastResponse.remoteQuota,
            usedModel = usedModel,
            usedProvider = usedProvider,
            error = lastResponse.error
        )
    }

    suspend fun chat(
        settings: AppSettings,
        conversation: List<ChatMessage>,
        enableThinking: Boolean,
        context: Context? = null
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
            Think Mode: ${if (enableThinking) "ON" else "OFF"}
            $handleNote
            $pricingNote
            Help draft polite, persuasive Hinglish replies, handle price objections, write follow-ups, and close deals concisely.

            APP CONTROL (IMPORTANT):
            If the user explicitly asks to change an app setting (in Hindi, Hinglish, or English), confirm briefly AND append a hidden action tag at the very end of your reply:
            <APP_ACTION>{"action":"ACTION_NAME","value":"NEW_VALUE"}</APP_ACTION>
            Supported ACTION_NAME values:
            - update_pricing (value = full new pricing & offer text)
            - update_demo_url (value = new https:// URL)
            - add_own_handle (value = handle/name to add)
            - set_think_mode (value = "true" or "false")
            - set_model (value = exact model id or "auto")
            - set_quota (value = total quota integer tokens, e.g. "5000000")
            - reset_quota (value = "true")
            - set_reply_delay (value = seconds: "0", "15", "30", "60", or "120")
            - generate_photo (special schema: {"action":"generate_photo","prompt":"detailed English image prompt","style":"Boutique Product","aspect":"3:4"})
              Allowed styles: "Boutique Product", "Catalog", "Model Wear", "Promo Graphics". Allowed aspects: "3:4", "1:1".
            Never include <APP_ACTION> unless the user asked to update a setting or generate a photo.
        """.trimIndent()

        val messagesArray = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            conversation.takeLast(14).forEach { msg ->
                val role = if (msg.role == "assistant") "assistant" else "user"
                put(JSONObject().put("role", role).put("content", msg.content))
            }
        }

        val candidates = if (context != null) {
            resolveRouteCandidates(context, settings)
        } else {
            listOf(
                RouteCandidate(
                    settings = settings,
                    profileKey = settings.activeProfileKey(),
                    providerLabel = settings.detectedProvider.ifBlank { ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey) },
                    modelId = settings.model.takeUnless { it.equals(AppSettings.AUTO_MODEL_ID, ignoreCase = true) } ?: AppSettings.DEFAULT_MODEL
                )
            )
        }

        var lastResponse = RawCompletionResponse("", TokenUsage(), error = "No configured AI provider")
        var usedModel = ""
        var usedProvider = ""

        for (candidate in candidates) {
            val response = callChatCompletions(
                settings = candidate.settings,
                messages = messagesArray,
                temperature = 0.5,
                enableThinking = enableThinking
            )
            usedModel = candidate.modelId
            usedProvider = candidate.providerLabel

            if (context != null) {
                LeadStore.recordProfileUsage(context, candidate.profileKey, response.usage.totalTokens, response.remoteQuota)
                if (response.error == null) {
                    LeadStore.updateModelAccessStatus(context, candidate.modelId, candidate.profileKey, ModelAccessStatus.WORKING)
                } else {
                    classifyStatusFromHttp(response.httpCode)?.let { st ->
                        LeadStore.updateModelAccessStatus(context, candidate.modelId, candidate.profileKey, st)
                    }
                }
            }

            if (response.error == null) {
                val withoutThink = response.content.replace(THINK_TAG_REGEX, "").trim()
                val parsedActions = mutableListOf<AppAction>()
                APP_ACTION_REGEX.findAll(withoutThink).forEach { match ->
                    val rawJson = match.groupValues[1].trim()
                    runCatching {
                        val obj = JSONObject(rawJson)
                        val action = obj.optString("action").trim()
                        val value = obj.optString("value").trim()
                        val prompt = obj.optString("prompt").trim()
                        val style = obj.optString("style").trim()
                        val aspect = obj.optString("aspect").trim()
                        if (action.isNotEmpty()) {
                            parsedActions.add(AppAction(action, value, prompt, style, aspect))
                        }
                    }
                }
                val cleanReply = withoutThink.replace(APP_ACTION_REGEX, "").trim()
                return@withContext AiChatResult(
                    content = cleanReply,
                    usage = response.usage,
                    actions = parsedActions,
                    remoteQuota = response.remoteQuota,
                    usedModel = usedModel,
                    usedProvider = usedProvider
                )
            }
            lastResponse = response
            if (response.httpCode !in listOf(402, 403, 404, 429)) break
        }

        AiChatResult(
            content = "",
            usage = lastResponse.usage,
            remoteQuota = lastResponse.remoteQuota,
            usedModel = usedModel,
            usedProvider = usedProvider,
            error = lastResponse.error
        )
    }

    suspend fun verifyModelAccess(
        settings: AppSettings,
        modelId: String
    ): Pair<ModelAccessStatus, RemoteQuotaSnapshot?> = withContext(Dispatchers.IO) {
        val rootBase = normalizedRootBaseUrl(settings.apiBaseUrl)
        if (rootBase.isEmpty()) return@withContext ModelAccessStatus.ERROR to null

        val payload = JSONObject().apply {
            put("model", modelId)
            put("max_tokens", 1)
            put("temperature", 0)
            put("enable_thinking", false)
            put(
                "messages",
                JSONArray().put(JSONObject().put("role", "user").put("content", "hi"))
            )
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL("$rootBase/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (settings.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
                }
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use {
                it.write(payload.toString())
                it.flush()
            }
            val code = connection.responseCode
            val quota = extractQuotaFromHeaders(connection, "Headers")
            val status = when {
                code in 200..299 -> ModelAccessStatus.WORKING
                code == 402 -> ModelAccessStatus.CREDITS_REQUIRED
                code == 403 || code == 404 -> ModelAccessStatus.NO_ACCESS
                code == 429 -> ModelAccessStatus.RATE_LIMITED
                else -> ModelAccessStatus.ERROR
            }
            status to quota
        } catch (_: Exception) {
            ModelAccessStatus.ERROR to null
        } finally {
            connection?.disconnect()
        }
    }

    private fun classifyStatusFromHttp(code: Int): ModelAccessStatus? = when (code) {
        402 -> ModelAccessStatus.CREDITS_REQUIRED
        403, 404 -> ModelAccessStatus.NO_ACCESS
        429 -> ModelAccessStatus.RATE_LIMITED
        else -> null
    }

    suspend fun syncModelsAndQuota(settings: AppSettings): SyncResult = withContext(Dispatchers.IO) {
        val rootBase = normalizedRootBaseUrl(settings.apiBaseUrl)
        if (rootBase.isEmpty()) {
            return@withContext SyncResult(
                detectedProvider = ProviderDetector.detectCompany("", settings.apiKey),
                models = emptyList(),
                error = "API Base URL is empty."
            )
        }

        val modelsUrl = "$rootBase/models"
        var connection: HttpURLConnection? = null
        var headerQuota: RemoteQuotaSnapshot? = null
        val models = mutableListOf<ModelInfo>()
        var errorMsg: String? = null
        val profileKey = settings.activeProfileKey()

        try {
            connection = (URL(modelsUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                if (settings.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
                }
            }

            val code = connection.responseCode
            headerQuota = extractQuotaFromHeaders(connection, "Headers")

            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
            }.orEmpty()

            if (code in 200..299) {
                val root = runCatching { JSONObject(body) }.getOrNull()
                val dataArr = root?.optJSONArray("data") ?: root?.optJSONArray("models") ?: JSONArray()
                for (i in 0 until dataArr.length()) {
                    val item = dataArr.optJSONObject(i) ?: continue
                    val id = item.optString("id").ifBlank { item.optString("name") }.trim()
                    if (id.isEmpty()) continue
                    val owner = item.optString("owned_by")
                        .ifBlank { item.optString("provider") }
                        .ifBlank { id.substringBefore("/", "") }
                        .trim()
                    val isFree = detectIfFreeModel(id, item)
                    models.add(ModelInfo(id = id, owner = owner, isFree = isFree, profileKey = profileKey))
                }
            } else {
                errorMsg = "Models HTTP $code: ${body.take(160)}"
            }
        } catch (e: Exception) {
            errorMsg = e.message ?: "Failed to sync models"
        } finally {
            connection?.disconnect()
        }

        val detectedProvider = ProviderDetector.detectCompany(rootBase, settings.apiKey, models)
        val balanceQuota = fetchOptionalBalanceQuota(rootBase, settings.apiKey, detectedProvider)
        val mergedQuota = mergeRemoteQuota(headerQuota, balanceQuota)

        val sortedModels = models
            .distinctBy { it.id }
            .sortedWith(compareByDescending<ModelInfo> { it.isFree }.thenBy { it.id.lowercase(Locale.US) })

        SyncResult(
            detectedProvider = detectedProvider,
            models = sortedModels,
            remoteQuota = mergedQuota,
            error = errorMsg
        )
    }

    suspend fun refreshRemoteQuotaOnly(settings: AppSettings): RemoteQuotaSnapshot? = withContext(Dispatchers.IO) {
        val rootBase = normalizedRootBaseUrl(settings.apiBaseUrl)
        if (rootBase.isEmpty()) return@withContext null

        val detected = ProviderDetector.detectCompany(rootBase, settings.apiKey)
        val balanceQuota = fetchOptionalBalanceQuota(rootBase, settings.apiKey, detected)
        if (balanceQuota != null) return@withContext balanceQuota

        var connection: HttpURLConnection? = null
        try {
            connection = (URL("$rootBase/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                if (settings.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
                }
            }
            connection.responseCode
            extractQuotaFromHeaders(connection, "Headers")
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun detectIfFreeModel(id: String, item: JSONObject): Boolean {
        val lower = id.lowercase(Locale.US)
        if (lower.contains(":free") || lower.endsWith("-free") || lower.contains("/free")) return true
        if (item.optBoolean("free", false) || item.optBoolean("is_free", false)) return true

        val pricing = item.optJSONObject("pricing")
        if (pricing != null) {
            val promptRaw = pricing.optString("prompt", "").trim()
            val promptVal = promptRaw.toDoubleOrNull()
            if (promptRaw == "0" || (promptVal != null && promptVal == 0.0)) return true
        }
        return false
    }

    private fun extractQuotaFromHeaders(
        connection: HttpURLConnection,
        source: String
    ): RemoteQuotaSnapshot? {
        fun headerLong(name: String): Long? {
            val raw = connection.getHeaderField(name)?.trim() ?: return null
            return raw.toLongOrNull() ?: raw.toDoubleOrNull()?.toLong()
        }

        val remainingTokens = headerLong("x-ratelimit-remaining-tokens")
        val limitTokens = headerLong("x-ratelimit-limit-tokens")
        val remainingRequests = headerLong("x-ratelimit-remaining-requests")
        val limitRequests = headerLong("x-ratelimit-limit-requests")

        if (remainingTokens == null && limitTokens == null && remainingRequests == null && limitRequests == null) {
            return null
        }

        return RemoteQuotaSnapshot(
            isAutoDetected = true,
            source = source,
            remainingTokens = remainingTokens,
            limitTokens = limitTokens,
            remainingRequests = remainingRequests,
            limitRequests = limitRequests,
            balanceLabel = "",
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun fetchOptionalBalanceQuota(
        rootBase: String,
        apiKey: String,
        detectedProvider: String
    ): RemoteQuotaSnapshot? {
        if (apiKey.isBlank()) return null
        val isOpenRouter = detectedProvider.equals("OpenRouter", ignoreCase = true) ||
            rootBase.contains("openrouter.ai", ignoreCase = true)
        if (!isOpenRouter) return null

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("$rootBase/auth/key").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 6_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            val code = connection.responseCode
            val headerQuota = extractQuotaFromHeaders(connection, "OpenRouter")
            if (code !in 200..299) return headerQuota

            val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
            val data = JSONObject(body).optJSONObject("data") ?: return headerQuota
            val limit = if (data.isNull("limit")) null else data.optDouble("limit", Double.NaN)
            val usage = data.optDouble("usage", Double.NaN)
            val remaining = if (limit != null && !limit.isNaN() && !usage.isNaN()) {
                (limit - usage).coerceAtLeast(0.0)
            } else null

            val label = when {
                remaining != null -> "$${String.format(Locale.US, "%.2f", remaining)} left"
                !usage.isNaN() -> "$${String.format(Locale.US, "%.2f", usage)} used"
                else -> ""
            }

            if (label.isEmpty() && headerQuota == null) return null
            RemoteQuotaSnapshot(
                isAutoDetected = true,
                source = "OpenRouter /auth/key",
                remainingTokens = headerQuota?.remainingTokens,
                limitTokens = headerQuota?.limitTokens,
                remainingRequests = headerQuota?.remainingRequests,
                limitRequests = headerQuota?.limitRequests,
                balanceLabel = label,
                updatedAtMs = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun mergeRemoteQuota(
        first: RemoteQuotaSnapshot?,
        second: RemoteQuotaSnapshot?
    ): RemoteQuotaSnapshot? {
        if (first == null) return second
        if (second == null) return first
        return RemoteQuotaSnapshot(
            isAutoDetected = true,
            source = second.source.ifBlank { first.source },
            remainingTokens = second.remainingTokens ?: first.remainingTokens,
            limitTokens = second.limitTokens ?: first.limitTokens,
            remainingRequests = second.remainingRequests ?: first.remainingRequests,
            limitRequests = second.limitRequests ?: first.limitRequests,
            balanceLabel = second.balanceLabel.ifBlank { first.balanceLabel },
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private data class RawCompletionResponse(
        val content: String,
        val usage: TokenUsage,
        val remoteQuota: RemoteQuotaSnapshot? = null,
        val httpCode: Int = 0,
        val error: String? = null
    )

    private fun callChatCompletions(
        settings: AppSettings,
        messages: JSONArray,
        temperature: Double,
        enableThinking: Boolean
    ): RawCompletionResponse {
        val rootBase = normalizedRootBaseUrl(settings.apiBaseUrl)
        if (rootBase.isEmpty()) {
            return RawCompletionResponse("", TokenUsage(), error = "API Base URL is empty. Configure it in Settings.")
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
            connection = (URL("$rootBase/chat/completions").openConnection() as HttpURLConnection).apply {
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
            val headerQuota = extractQuotaFromHeaders(connection, "Headers")

            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                return RawCompletionResponse("", TokenUsage(), headerQuota, code, "HTTP $code: ${body.take(200)}")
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
                TokenUsage(promptChars / 4, content.length / 4, estimatedTotal)
            }

            return RawCompletionResponse(content, usage, headerQuota, code)
        } catch (e: Exception) {
            return RawCompletionResponse("", TokenUsage(), error = e.message ?: "Request failed")
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseModelJson(
        rawContent: String,
        demoUrl: String,
        usage: TokenUsage,
        remoteQuota: RemoteQuotaSnapshot?,
        usedModel: String,
        usedProvider: String
    ): AiClassificationResult {
        val cleaned = rawContent
            .replace(THINK_TAG_REGEX, "")
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        if (startIdx == -1 || endIdx <= startIdx) {
            return AiClassificationResult(false, "", emptyList(), usage, remoteQuota, usedModel, usedProvider, "Invalid JSON response from model")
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

        return AiClassificationResult(isLead, summary, replies.take(3), usage, remoteQuota, usedModel, usedProvider)
    }
}
