package com.leadcloser.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

    private const val USER_AGENT = "LeadCloser-Android/1.0"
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

    data class VerifyProbeResult(
        val status: ModelAccessStatus,
        val remoteQuota: RemoteQuotaSnapshot?,
        val httpCode: Int = 0,
        val retryAfterSeconds: Int = 0,
        val detail: String = ""
    )

    private val autoRotateIndex = java.util.concurrent.atomic.AtomicInteger(0)

    fun resolveRouteCandidates(context: Context, settings: AppSettings): List<RouteCandidate> {
        val profiles = LeadStore.refreshProfiles(context)
        val models = LeadStore.refreshModels(context)

        val activeProvider = settings.detectedProvider.ifBlank {
            ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey, models)
        }
        val activeKey = settings.activeProfileKey()

        // Explicit manual model selected — always honor it
        if (settings.model.isNotBlank() && !settings.model.equals(AppSettings.AUTO_MODEL_ID, ignoreCase = true)) {
            return listOf(
                RouteCandidate(
                    settings = settings,
                    profileKey = activeKey,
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

        // 1. STRICTLY verified WORKING models on the ACTIVE key first
        models
            .filter {
                it.accessStatus == ModelAccessStatus.WORKING &&
                    (it.profileKey == activeKey || it.profileKey.isBlank())
            }
            .forEach { m ->
                addCandidate(settings, activeKey, activeProvider, m.id)
            }

        // 2. Then verified WORKING models on other saved profiles
        models
            .filter { it.accessStatus == ModelAccessStatus.WORKING && it.profileKey.isNotBlank() && it.profileKey != activeKey }
            .forEach { m ->
                val matchProfile = profiles.firstOrNull {
                    it.id == m.profileKey || it.baseUrl.trimEnd('/').equals(m.profileKey, ignoreCase = true)
                }
                if (matchProfile != null) {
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

        // Never blindly pick the first/unchecked model in Auto mode.
        if (candidates.isEmpty()) {
            return emptyList()
        }

        // Rotate start index across verified WORKING models so traffic spreads evenly & shifts on failure
        val size = candidates.size
        val start = Math.floorMod(autoRotateIndex.getAndIncrement(), size)
        val rotated = (0 until size).map { i -> candidates[(start + i) % size] }
        return rotated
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
        } else ""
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

        var lastResponse = RawCompletionResponse(
            "",
            TokenUsage(),
            error = "No verified working model found. Tap 'Verify Key Access' in Settings → AI & Models or select a model manually."
        )
        var usedModel = ""
        var usedProvider = ""
        var hit429OnProfile: String? = null

        for (candidate in candidates) {
            // Avoid hammering the same key after a 429 rate-limit response
            if (hit429OnProfile == candidate.profileKey) continue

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
            if (response.httpCode == 429) {
                hit429OnProfile = candidate.profileKey
                delay(1_000L)
            } else if (response.httpCode !in listOf(402, 403, 404)) {
                break
            }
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
        deepResearch: Boolean = false,
        planMode: Boolean = false,
        demoHtmlMode: Boolean = false,
        attachedImageBase64: String? = null,
        attachedImageMime: String = "image/jpeg",
        attachedFileText: String? = null,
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

        val demoHtmlRule = if (demoHtmlMode) {
            """
            DEMO HTML MODE IS ON:
            Build a complete, modern, mobile-responsive single-file demo website in ONE ```html ... ``` code block (include inline CSS and minimal JS).
            Requirements:
            - Clean luxury aesthetic (mobile-first, smooth spacing, attractive cards, hero section, product/service grid, pricing/offers, and WhatsApp CTA button).
            - Output the FULL runnable HTML starting with <!DOCTYPE html> inside ```html ... ``` with zero placeholders or "// add more here".
            - Keep explanations to 1-2 short Hinglish lines outside the code block.
            """.trimIndent()
        } else ""

        val planRule = if (planMode) {
            """
            PLAN MODE IS ON (GIVE YOUR ABSOLUTE BEST):
            Deliver your highest-quality, best-in-class master plan. Break down the exact goal, step-by-step execution plan, best recommendations, potential mistakes/edge cases to avoid, exact ready-to-send Hinglish scripts, pricing/conversion tactics, and a clear next-step checklist.
            """.trimIndent()
        } else ""

        val researchRule = if (deepResearch) {
            """
            DEEP RESEARCH MODE IS ON:
            Think deeply and provide a structured, comprehensive, step-by-step analysis with clear headings, comparisons, pros/cons, pricing strategy, and actionable next steps.
            """.trimIndent()
        } else ""

        val systemPrompt = """
            You are LeadCloser AI, a sharp Hinglish freelance & sales closing assistant for an Indian web/bot development studio.
            Demo link: ${settings.demoUrl}
            $handleNote
            $pricingNote
            $demoHtmlRule
            $planRule
            $researchRule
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
            - set_reply_delay (value = seconds: "0", "10", "15", "30", "60", or "120")
            - send_reply (special schema: {"action":"send_reply","sender":"client name or LATEST","value":"reply text","delay_seconds":"10"})
              When the user asks to send/reply directly to a client notification (e.g. "10 second me reply kar do" or "Rahul ko reply bhejo"), emit send_reply!
            - fetch_reference_url (value = https:// URL to analyze layout/colors for a demo website)
            - generate_photo (special schema: {"action":"generate_photo","prompt":"detailed English image prompt","style":"Boutique Product","aspect":"3:4"})
              Allowed styles: "Boutique Product", "Catalog", "Model Wear", "Promo Graphics". Allowed aspects: "3:4", "1:1".
            Never include <APP_ACTION> unless the user asked to update a setting, send a reply, or generate a photo.
        """.trimIndent()

        val recent = conversation.takeLast(14)
        val messagesArray = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            recent.forEachIndexed { idx, msg ->
                val role = if (msg.role == "assistant") "assistant" else "user"
                val isLastUser = idx == recent.lastIndex && role == "user"
                val textBody = if (isLastUser && !attachedFileText.isNullOrBlank()) {
                    "${msg.content}\n\n[Attached File Content]:\n${attachedFileText.take(6_000)}"
                } else {
                    msg.content
                }

                if (isLastUser && !attachedImageBase64.isNullOrBlank()) {
                    val contentParts = JSONArray().apply {
                        put(JSONObject().put("type", "text").put("text", textBody))
                        put(
                            JSONObject()
                                .put("type", "image_url")
                                .put("image_url", JSONObject().put("url", "data:$attachedImageMime;base64,$attachedImageBase64"))
                        )
                    }
                    put(JSONObject().put("role", role).put("content", contentParts))
                } else {
                    put(JSONObject().put("role", role).put("content", textBody))
                }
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

        var lastResponse = RawCompletionResponse(
            "",
            TokenUsage(),
            error = "No verified working model found. Tap 'Verify Key Access' in Settings → AI & Models or select a model manually."
        )
        var usedModel = ""
        var usedProvider = ""
        var hit429OnProfile: String? = null

        for (candidate in candidates) {
            if (hit429OnProfile == candidate.profileKey) continue

            val response = callChatCompletions(
                settings = candidate.settings,
                messages = messagesArray,
                temperature = if (deepResearch || planMode) 0.4 else 0.5,
                enableThinking = enableThinking || deepResearch || planMode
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
                        val sender = obj.optString("sender").trim()
                        val delayRaw = obj.optString("delay_seconds", "").trim()
                        val delaySec = delayRaw.filter { it.isDigit() }.toIntOrNull() ?: -1
                        if (action.isNotEmpty()) {
                            parsedActions.add(AppAction(action, value, prompt, style, aspect, sender, delaySec))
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
            if (response.httpCode == 429) {
                hit429OnProfile = candidate.profileKey
                delay(1_000L)
            } else if (response.httpCode !in listOf(402, 403, 404)) {
                break
            }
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
    ): VerifyProbeResult = withContext(Dispatchers.IO) {
        val rootBase = normalizedRootBaseUrl(settings.apiBaseUrl)
        if (rootBase.isEmpty()) return@withContext VerifyProbeResult(ModelAccessStatus.ERROR, null, detail = "Empty URL")

        val payload = JSONObject().apply {
            put("model", modelId)
            put("max_tokens", 1)
            put("temperature", 0)
            put(
                "messages",
                JSONArray().put(JSONObject().put("role", "user").put("content", "hi"))
            )
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL("$rootBase/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("User-Agent", USER_AGENT)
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
            val retryAfter = connection.getHeaderField("retry-after")?.trim()?.toIntOrNull() ?: 0
            val errDetail = if (code !in 200..299) {
                connection.errorStream?.let { s ->
                    runCatching { BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() } }.getOrDefault("")
                }.orEmpty().take(120)
            } else ""

            val status = when {
                code in 200..299 -> ModelAccessStatus.WORKING
                code == 402 -> ModelAccessStatus.CREDITS_REQUIRED
                code == 403 || code == 404 -> ModelAccessStatus.NO_ACCESS
                code == 429 -> ModelAccessStatus.RATE_LIMITED
                else -> ModelAccessStatus.ERROR
            }
            VerifyProbeResult(status, quota, code, retryAfter, errDetail)
        } catch (e: Exception) {
            VerifyProbeResult(ModelAccessStatus.ERROR, null, detail = e.message.orEmpty().take(100))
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
                setRequestProperty("User-Agent", USER_AGENT)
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
            .sortedWith(compareBy { it.id.lowercase(Locale.US) })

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
                setRequestProperty("User-Agent", USER_AGENT)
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
        if (apiKey.isBlank() || rootBase.isBlank()) return null

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("$rootBase/auth/key").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 5_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            val code = connection.responseCode
            val headerQuota = extractQuotaFromHeaders(connection, detectedProvider.ifBlank { "Server" })
            if (code !in 200..299) return headerQuota

            val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
            val root = runCatching { JSONObject(body) }.getOrNull() ?: return headerQuota
            val data = root.optJSONObject("data") ?: root

            val limit = if (data.isNull("limit")) null else data.optDouble("limit", Double.NaN)
            val usage = data.optDouble("usage", Double.NaN)
            val limitRemaining = if (data.isNull("limit_remaining")) null else data.optDouble("limit_remaining", Double.NaN)
            val remaining = when {
                limitRemaining != null && !limitRemaining.isNaN() -> limitRemaining.coerceAtLeast(0.0)
                limit != null && !limit.isNaN() && !usage.isNaN() -> (limit - usage).coerceAtLeast(0.0)
                else -> null
            }

            val label = when {
                remaining != null -> "$${String.format(Locale.US, "%.2f", remaining)} left"
                !usage.isNaN() -> "$${String.format(Locale.US, "%.2f", usage)} used"
                else -> ""
            }

            if (label.isEmpty() && headerQuota == null) return null
            RemoteQuotaSnapshot(
                isAutoDetected = true,
                source = "$detectedProvider /auth/key",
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

        // First attempt: omit enable_thinking when false so strict gateways (Malibu/Groq/Cerebras) never reject unknown fields.
        val first = executeChatPost(rootBase, settings, messages, temperature, includeThinking = enableThinking)
        if (first.httpCode in listOf(400, 422) && enableThinking) {
            return executeChatPost(rootBase, settings, messages, temperature, includeThinking = false)
        }
        return first
    }

    private fun executeChatPost(
        rootBase: String,
        settings: AppSettings,
        messages: JSONArray,
        temperature: Double,
        includeThinking: Boolean
    ): RawCompletionResponse {
        val payload = JSONObject().apply {
            put("model", settings.model.ifBlank { AppSettings.DEFAULT_MODEL })
            put("temperature", temperature)
            if (includeThinking) put("enable_thinking", true)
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
                setRequestProperty("User-Agent", USER_AGENT)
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
                val retryAfter = connection.getHeaderField("retry-after")?.trim()?.let { " (retry after ${it}s)" }.orEmpty()
                return RawCompletionResponse("", TokenUsage(), headerQuota, code, "HTTP $code$retryAfter: ${body.take(200)}")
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
