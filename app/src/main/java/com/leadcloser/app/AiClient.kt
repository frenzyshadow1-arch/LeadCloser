package com.leadcloser.app

import android.content.Context
import kotlinx.coroutines.CancellationException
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
import java.util.concurrent.atomic.AtomicInteger

object AiClient {

    private const val USER_AGENT = "LeadCloser-Android/1.0"
    private val THINK_TAG_REGEX = Regex("(?s)<think>.*?</think>")
    private val APP_ACTION_REGEX = Regex("(?s)<APP_ACTION>\\s*(.*?)\\s*</APP_ACTION>")
    private val autoRotateIndex = AtomicInteger(0)

    private val LIGHT_MODEL_HINTS = listOf("lite", "mini", "flash", "instant", "3b", "4b", "7b", "8b", "small", "haiku", "nano")
    private val HEAVY_MODEL_HINTS = listOf("27b", "32b", "70b", "72b", "120b", "405b", "thinking", "reason", "uncens", "r1", "opus")
    private val CODING_MODEL_HINTS = listOf("coder", "code", "sonnet", "gpt-4", "qwen", "gemini", "70b", "32b", "27b", "llama", "deepseek")
    private val EXCLUDED_AUTO_HINTS = listOf(
        "allam", "arabic", "safeguard", "guard", "moderation",
        "whisper", "tts", "orpheus", "playai", "audio", "speech", "embed", "rerank", "compound"
    )

    private val BUSINESS_INTENT_KEYWORDS = listOf(
        "price", "pricing", "rate", "cost", "budget", "charge", "quote", "discount", "bargain",
        "demo", "website", "site", "catalog", "catalogue", "bot", "whatsapp", "instagram",
        "client", "lead", "customer", "reply", "pitch", "offer", "package", "proposal",
        "follow-up", "followup", "follow up", "admin", "panel", "hosting", "delivery",
        "bhej", "kar do", "kardo", "set ", "update", "reset", "photo", "image", "bana",
        "handle", "model", "quota", "think", "delay"
    )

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

    private val HTML_INTENT_KEYWORDS = listOf(
        "html", "website", "web page", "webpage", "landing page", "demo site", "demo website",
        "single-file", "single file", "portfolio site", "menu page", "storefront", "boutique site",
        "site banao", "website banao", "website bana", "demo bana", "edit html", "change color"
    )

    fun isHtmlIntent(userText: String): Boolean {
        val lower = userText.lowercase(Locale.US)
        return HTML_INTENT_KEYWORDS.any { lower.contains(it) } ||
            lower.contains("<!doctype html") || lower.contains("<html")
    }

    fun isBusinessOrActionIntent(userText: String): Boolean {
        val lower = userText.lowercase(Locale.US)
        return BUSINESS_INTENT_KEYWORDS.any { lower.contains(it) }
    }

    fun estimateContextTokens(conversation: List<ChatMessage>, systemHintChars: Int = 280): Int {
        var chars = systemHintChars
        val recent = conversation.takeLast(12)
        recent.forEachIndexed { idx, msg ->
            val html = DemoHtmlTools.extractHtmlFromMessage(msg.content)
            chars += if (html != null && idx < recent.lastIndex - 1) {
                40
            } else {
                msg.content.length
            }
        }
        return (chars / 4).coerceAtLeast(0)
    }

    private fun scoreModelForTask(modelId: String, heavyTask: Boolean): Int {
        val lower = modelId.lowercase(Locale.US)
        if (EXCLUDED_AUTO_HINTS.any { lower.contains(it) }) return -1000
        return if (heavyTask) {
            var score = 0
            if (CODING_MODEL_HINTS.any { lower.contains(it) }) score += 30
            if (HEAVY_MODEL_HINTS.any { lower.contains(it) }) score += 15
            if (LIGHT_MODEL_HINTS.any { lower.contains(it) }) score -= 10
            score
        } else {
            var score = 0
            if (LIGHT_MODEL_HINTS.any { lower.contains(it) }) score += 40
            if (HEAVY_MODEL_HINTS.any { lower.contains(it) }) score -= 25
            score
        }
    }

    /**
     * Resolves prioritized candidate models.
     * - If explicit model selected, uses that model strictly.
     * - In `auto` mode, NEVER sends literal `"model": "auto"` unless endpoint actually lists it.
     * - Picks lightweight/fast model for casual chat, strong capable model for Demo HTML / Deep Research / Think Med-High.
     * - Falls back cleanly across catalog if `auto` has no verified entries.
     */
    fun resolveRouteCandidates(
        context: Context,
        settings: AppSettings,
        heavyTask: Boolean = false
    ): List<RouteCandidate> {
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
            if (s.apiBaseUrl.isBlank() || modelId.isBlank() || modelId.equals(AppSettings.AUTO_MODEL_ID, ignoreCase = true)) return
            val sig = "$pKey|$modelId"
            if (seen.add(sig)) {
                candidates.add(RouteCandidate(s.copy(model = modelId), pKey, pLabel, modelId))
            }
        }

        // 1. Verified WORKING models on active key, ranked by task fitness
        models
            .filter {
                it.accessStatus == ModelAccessStatus.WORKING &&
                    (it.profileKey == activeKey || it.profileKey.isBlank())
            }
            .sortedByDescending { scoreModelForTask(it.id, heavyTask) }
            .forEach { m -> addCandidate(settings, activeKey, activeProvider, m.id) }

        // 2. Verified WORKING models on other saved profiles, ranked by task fitness
        models
            .filter { it.accessStatus == ModelAccessStatus.WORKING && it.profileKey.isNotBlank() && it.profileKey != activeKey }
            .sortedByDescending { scoreModelForTask(it.id, heavyTask) }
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

        // 3. If no verified WORKING models yet, check synced active catalog (skip Credits/No Access), ranked by task fitness
        if (candidates.isEmpty()) {
            models
                .filter {
                    (it.profileKey == activeKey || it.profileKey.isBlank()) &&
                        it.accessStatus != ModelAccessStatus.CREDITS_REQUIRED &&
                        it.accessStatus != ModelAccessStatus.NO_ACCESS
                }
                .sortedByDescending { scoreModelForTask(it.id, heavyTask) }
                .take(4)
                .forEach { m -> addCandidate(settings, activeKey, activeProvider, m.id) }
        }

        // 4. If synced catalog is completely empty, fall back to DEFAULT_MODEL (never literal "auto")
        if (candidates.isEmpty() && settings.apiBaseUrl.isNotBlank()) {
            addCandidate(settings, activeKey, activeProvider, AppSettings.DEFAULT_MODEL)
        }

        if (candidates.size <= 1) return candidates
        val topScore = scoreModelForTask(candidates.first().modelId, heavyTask)
        val topTier = candidates.filter { scoreModelForTask(it.modelId, heavyTask) == topScore }
        return if (topTier.size > 1) {
            val rest = candidates.drop(topTier.size)
            val start = Math.floorMod(autoRotateIndex.getAndIncrement(), topTier.size)
            val rotatedTop = (0 until topTier.size).map { i -> topTier[(start + i) % topTier.size] }
            rotatedTop + rest
        } else {
            candidates
        }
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
            "Business pricing & offer context:\n${settings.pricingInfo.trim()}"
        } else {
            "Keep pricing flexible and polite."
        }

        val systemPrompt = """
            You are a sales assistant for an Indian web/bot development studio.
            Classify whether the incoming message is a real business/client lead.
            is_client_lead MUST be true ONLY if the message is about website, catalog, bot, pricing, demo, or business inquiry.
            Otherwise set is_client_lead to false.
            $ownHandlesRule
            $pricingRule
            Return ONLY valid JSON with no markdown or extra text:
            {"is_client_lead": boolean, "summary": "1 short line", "replies": ["reply1", "reply2", "reply3"]}
            Replies: short polite Hinglish, include ${settings.demoUrl} when relevant.
        """.trimIndent()

        val historyBlock = if (recentHistory.isNotEmpty()) {
            "Recent messages:\n" + recentHistory.takeLast(6).joinToString("\n") { "- $it" } + "\n\n"
        } else ""
        val userPrompt = "Platform: $platform\nSender: $sender\n${historyBlock}Latest Message: $message"

        val messagesArray = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val candidates = if (context != null) {
            resolveRouteCandidates(context, settings, heavyTask = false)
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

        var lastResponse = RawCompletionResponse("", TokenUsage(), error = "No working AI model found. Configure or verify in Settings.")
        var usedModel = ""
        var usedProvider = ""
        var hit429OnProfile: String? = null

        for (candidate in candidates) {
            if (hit429OnProfile == candidate.profileKey) continue

            val response = executeChatRequest(
                rootBase = normalizedRootBaseUrl(candidate.settings.apiBaseUrl),
                settings = candidate.settings,
                messages = messagesArray,
                temperature = 0.3,
                thinkLevel = ThinkLevel.OFF,
                maxTokens = 450,
                heavyTimeout = false,
                useStreaming = false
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
                delay(800L)
            } else if (response.httpCode !in listOf(402, 403, 404, 500, 502, 503, 504)) {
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

    /**
     * Streaming-capable, prompt-optimized Chat call with smart auto model routing,
     * dynamic timeouts, safe thinking params, and immediate socket cancellation support.
     */
    suspend fun chatStream(
        settings: AppSettings,
        conversation: List<ChatMessage>,
        thinkLevel: ThinkLevel,
        deepResearch: Boolean = false,
        planMode: Boolean = false,
        demoHtmlMode: Boolean = false,
        attachedImageBase64: String? = null,
        attachedImageMime: String = "image/jpeg",
        attachedFileText: String? = null,
        searchSources: List<WebSearchSource> = emptyList(),
        context: Context? = null,
        onRegisterConnection: (HttpURLConnection?) -> Unit = {},
        onStage: (String) -> Unit = {},
        onStreamDelta: (String, String, String) -> Unit = { _, _, _ -> } // (accumulatedText, usedModel, usedProvider)
    ): AiChatResult = withContext(Dispatchers.IO) {
        val lastUserText = conversation.lastOrNull { it.role == "user" }?.content.orEmpty()
        val autoHtmlMode = demoHtmlMode || isHtmlIntent(lastUserText)
        val isEditingDemo = autoHtmlMode && (
            lastUserText.lowercase(Locale.US).let {
                it.contains("edit") || it.contains("update") || it.contains("change") || it.contains("fix") || it.contains("badal")
            }
        )
        val needsBusinessContext = autoHtmlMode || planMode || isBusinessOrActionIntent(lastUserText)
        val heavyTask = autoHtmlMode || deepResearch || planMode || thinkLevel == ThinkLevel.MED || thinkLevel == ThinkLevel.HIGH

        val systemPrompt = buildChatSystemPrompt(
            settings = settings,
            thinkLevel = thinkLevel,
            deepResearch = deepResearch,
            planMode = planMode,
            demoHtmlMode = autoHtmlMode,
            needsBusinessContext = needsBusinessContext,
            searchSources = searchSources
        )

        val recent = conversation.takeLast(if (needsBusinessContext || heavyTask) 6 else 4)
        val messagesArray = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            recent.forEachIndexed { idx, msg ->
                val role = if (msg.role == "assistant") "assistant" else "user"
                val isLastUser = idx == recent.lastIndex && role == "user"
                val rawBody = if (isLastUser && !attachedFileText.isNullOrBlank()) {
                    "${msg.content}\n\n[Attached File]:\n${attachedFileText.take(6_000)}"
                } else {
                    msg.content
                }
                val isLatestAssistantHtml = role == "assistant" && idx >= recent.lastIndex - 1
                val extractedPrevHtml = if (role == "assistant") DemoHtmlTools.extractHtmlFromMessage(rawBody) else null
                val textBody = if (extractedPrevHtml != null && !(isEditingDemo && isLatestAssistantHtml)) {
                    val prose = rawBody
                        .replace(Regex("(?is)```html.*?```"), "[Saved Demo: demo.html]")
                        .replace(Regex("(?is)<!doctype\\s+html.*?</html>"), "[Saved Demo: demo.html]")
                        .replace(Regex("(?is)<html.*?</html>"), "[Saved Demo: demo.html]")
                        .trim()
                    prose.ifBlank { "[Saved Demo: demo.html]" }
                } else {
                    rawBody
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

        onStage("Selecting model...")
        val candidates = if (context != null) {
            resolveRouteCandidates(context, settings, heavyTask = heavyTask)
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

        if (candidates.isEmpty()) {
            return@withContext AiChatResult(
                content = "",
                error = "No AI model available. Configure Base URL & sync models in Settings."
            )
        }

        val maxTokens = when {
            autoHtmlMode -> 4096
            deepResearch || planMode -> 2400
            thinkLevel == ThinkLevel.OFF -> 900
            else -> thinkLevel.maxTokens
        }
        val temperature = when {
            demoHtmlMode -> 0.45
            deepResearch || planMode -> 0.4
            else -> 0.6
        }

        var lastResponse = RawCompletionResponse("", TokenUsage(), error = "No working AI model responded.")
        var usedModel = ""
        var usedProvider = ""
        var attempts = 0
        val maxAttempts = candidates.size.coerceAtMost(5)

        for (candidate in candidates) {
            if (attempts >= maxAttempts) break
            attempts++

            val shortName = candidate.modelId.substringAfterLast("/")
            onStage(if (attempts == 1) "Connecting to $shortName..." else "Retrying with $shortName...")
            usedModel = candidate.modelId
            usedProvider = candidate.providerLabel

            val response = executeChatRequest(
                rootBase = normalizedRootBaseUrl(candidate.settings.apiBaseUrl),
                settings = candidate.settings,
                messages = messagesArray,
                temperature = temperature,
                thinkLevel = thinkLevel,
                maxTokens = maxTokens,
                heavyTimeout = heavyTask,
                useStreaming = true,
                onRegisterConnection = onRegisterConnection,
                onStage = onStage,
                onStreamDelta = { partial ->
                    onStreamDelta(partial, usedModel, usedProvider)
                }
            )

            if (context != null) {
                LeadStore.recordProfileUsage(context, candidate.profileKey, response.usage.totalTokens, response.remoteQuota)
                if (response.error == null) {
                    LeadStore.updateModelAccessStatus(context, candidate.modelId, candidate.profileKey, ModelAccessStatus.WORKING)
                } else if (response.httpCode > 0) {
                    classifyStatusFromHttp(response.httpCode)?.let { st ->
                        LeadStore.updateModelAccessStatus(context, candidate.modelId, candidate.profileKey, st)
                    }
                }
            }

            if (response.error == null) {
                val (cleanReply, parsedActions) = parseActionsAndClean(response.content)
                return@withContext AiChatResult(
                    content = cleanReply,
                    usage = response.usage,
                    actions = parsedActions,
                    remoteQuota = response.remoteQuota,
                    usedModel = usedModel,
                    usedProvider = usedProvider,
                    sources = searchSources,
                    finishReason = response.finishReason
                )
            }

            lastResponse = response
            val retryable = response.httpCode in listOf(400, 402, 403, 404, 429) ||
                response.httpCode in 500..599 ||
                response.isTimeout
            if (!retryable || attempts >= maxAttempts) {
                break
            }
            delay(if (response.httpCode == 429) 900L else 350L)
        }

        AiChatResult(
            content = "",
            usage = lastResponse.usage,
            remoteQuota = lastResponse.remoteQuota,
            usedModel = usedModel,
            usedProvider = usedProvider,
            sources = searchSources,
            error = lastResponse.error
        )
    }

    private fun buildChatSystemPrompt(
        settings: AppSettings,
        thinkLevel: ThinkLevel,
        deepResearch: Boolean,
        planMode: Boolean,
        demoHtmlMode: Boolean,
        needsBusinessContext: Boolean,
        searchSources: List<WebSearchSource>
    ): String {
        // Ultra-concise prompt for casual greetings / simple Q&A (cuts token bloat massively!)
        if (!needsBusinessContext && !deepResearch && !demoHtmlMode && !planMode) {
            return "You are LeadCloser AI, a helpful and concise Hinglish assistant. Reply ONLY in Roman Hinglish or Devanagari Hindi. NEVER use Arabic or Urdu script. Do NOT paste unsolicited demo links or sales pitches unless asked."
        }

        val sb = StringBuilder()
        sb.append("You are LeadCloser AI, a sharp Hinglish assistant for an Indian web/bot studio. Reply ONLY in Roman Hinglish or Devanagari Hindi. NEVER use Arabic or Urdu script.\n")

        if (needsBusinessContext) {
            val ownHandles = settings.parsedOwnHandles()
            if (ownHandles.isNotEmpty()) {
                sb.append("Owner handles (never confuse with client names): ${ownHandles.joinToString(", ")}.\n")
            }
            if (settings.pricingInfo.isNotBlank()) {
                sb.append("Pricing & Offer Info:\n${settings.pricingInfo.trim()}\n")
            }
            if (settings.demoUrl.isNotBlank()) {
                sb.append("Demo URL (share ONLY when relevant to client pitch/demo): ${settings.demoUrl}\n")
            }
        }

        if (thinkLevel == ThinkLevel.MED || thinkLevel == ThinkLevel.HIGH) {
            sb.append("Reasoning depth: ${thinkLevel.label}. Analyze carefully before answering.\n")
        }

        if (demoHtmlMode) {
            sb.append(
                """
                DEMO HTML MODE:
                Output a complete, mobile-responsive single-file demo website in ONE ```html ... ``` code block (inline CSS + minimal JS).
                Avoid generic purple/pink neon gradients or Lorem Ipsum. Use refined warm luxury typography, clean spacing, realistic sections, and a WhatsApp CTA (`https://wa.me/...`).
                Start with <!DOCTYPE html> and end with </html>. Keep text outside the code block to 1-2 short Hinglish lines.
                """.trimIndent()
            )
            sb.append("\n")
        }

        if (planMode) {
            sb.append("PLAN MODE: Provide a clear step-by-step execution plan, risks to avoid, ready Hinglish scripts, and a short checklist.\n")
        }

        if (deepResearch) {
            sb.append("DEEP RESEARCH MODE: Give a structured, thorough answer with clear headings, trade-offs, and actionable steps.\n")
            if (searchSources.isNotEmpty()) {
                sb.append("Verified web search sources:\n")
                searchSources.forEachIndexed { idx, s ->
                    sb.append("[${idx + 1}] ${s.title} — ${s.url}\n")
                    if (s.snippet.isNotBlank()) sb.append("    ${s.snippet}\n")
                }
                sb.append("Cite sources naturally using [1], [2] where relevant. Do NOT invent URLs.\n")
            }
        }

        if (needsBusinessContext) {
            sb.append(
                """
                APP CONTROL (emit ONLY when user explicitly asks to change a setting, send a reply, or generate a photo):
                <APP_ACTION>{"action":"ACTION_NAME","value":"NEW_VALUE"}</APP_ACTION>
                Actions: update_pricing, update_demo_url, add_own_handle, set_think_mode, set_model, set_quota, reset_quota, set_reply_delay ("0"|"10"|"15"|"30"|"60"|"120"),
                send_reply ({"action":"send_reply","sender":"name or LATEST","value":"text","delay_seconds":"10"}),
                generate_photo ({"action":"generate_photo","prompt":"detailed English prompt","style":"Boutique Product","aspect":"3:4"}).
                """.trimIndent()
            )
        }

        return sb.toString().trim()
    }

    private fun parseActionsAndClean(rawContent: String): Pair<String, List<AppAction>> {
        val withoutThink = rawContent.replace(THINK_TAG_REGEX, "").trim()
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
        return cleanReply to parsedActions
    }

    private data class RawCompletionResponse(
        val content: String,
        val usage: TokenUsage,
        val remoteQuota: RemoteQuotaSnapshot? = null,
        val httpCode: Int = 0,
        val isTimeout: Boolean = false,
        val error: String? = null,
        val finishReason: String = ""
    )

    private fun executeChatRequest(
        rootBase: String,
        settings: AppSettings,
        messages: JSONArray,
        temperature: Double,
        thinkLevel: ThinkLevel,
        maxTokens: Int,
        heavyTimeout: Boolean,
        useStreaming: Boolean,
        onRegisterConnection: (HttpURLConnection?) -> Unit = {},
        onStage: (String) -> Unit = {},
        onStreamDelta: (String) -> Unit = {}
    ): RawCompletionResponse {
        if (rootBase.isEmpty()) {
            return RawCompletionResponse("", TokenUsage(), error = "API Base URL is empty.")
        }

        val connectMs = if (heavyTimeout) 25_000 else 20_000
        val readMs = if (heavyTimeout) 180_000 else 45_000

        var includeReasoningParam = thinkLevel != ThinkLevel.OFF
        var includeStreamOptions = useStreaming
        var streamEnabled = useStreaming

        // Up to 3 safe automatic parameter-stripping retries on HTTP 400/422
        repeat(3) {
            val res = performSingleHttpCall(
                rootBase = rootBase,
                settings = settings,
                messages = messages,
                temperature = temperature,
                thinkLevel = thinkLevel,
                maxTokens = maxTokens,
                includeReasoningParam = includeReasoningParam,
                stream = streamEnabled,
                includeStreamOptions = includeStreamOptions,
                connectMs = connectMs,
                readMs = readMs,
                onRegisterConnection = onRegisterConnection,
                onStage = onStage,
                onStreamDelta = onStreamDelta
            )

            if (res.error == null) return res

            val errLower = res.error.lowercase(Locale.US)
            if (res.httpCode in listOf(400, 422)) {
                if (includeStreamOptions && (errLower.contains("stream_options") || errLower.contains("include_usage"))) {
                    includeStreamOptions = false
                    return@repeat
                }
                if (includeReasoningParam && (
                        errLower.contains("reasoning_effort") ||
                            errLower.contains("enable_thinking") ||
                            errLower.contains("thinking") ||
                            errLower.contains("reasoning") ||
                            errLower.contains("unknown")
                        )
                ) {
                    includeReasoningParam = false
                    return@repeat
                }
                if (streamEnabled && errLower.contains("stream")) {
                    streamEnabled = false
                    includeStreamOptions = false
                    return@repeat
                }
            }

            return res
        }

        return RawCompletionResponse("", TokenUsage(), error = "Request failed after parameter compatibility retries.")
    }

    private fun performSingleHttpCall(
        rootBase: String,
        settings: AppSettings,
        messages: JSONArray,
        temperature: Double,
        thinkLevel: ThinkLevel,
        maxTokens: Int,
        includeReasoningParam: Boolean,
        stream: Boolean,
        includeStreamOptions: Boolean,
        connectMs: Int,
        readMs: Int,
        onRegisterConnection: (HttpURLConnection?) -> Unit,
        onStage: (String) -> Unit,
        onStreamDelta: (String) -> Unit
    ): RawCompletionResponse {
        val payload = JSONObject().apply {
            put("model", settings.model.ifBlank { AppSettings.DEFAULT_MODEL })
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            if (includeReasoningParam && thinkLevel.effortParam != null) {
                put("reasoning_effort", thinkLevel.effortParam)
            }
            if (stream) {
                put("stream", true)
                if (includeStreamOptions) {
                    put("stream_options", JSONObject().put("include_usage", true))
                }
            }
            put("messages", messages)
        }

        val promptChars = messages.toString().length
        var connection: HttpURLConnection? = null
        try {
            connection = (URL("$rootBase/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = connectMs
                readTimeout = readMs
                doOutput = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", if (stream) "text/event-stream, application/json" else "application/json")
                if (settings.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
                }
            }
            onRegisterConnection(connection)

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val headerQuota = extractQuotaFromHeaders(connection, "Headers")

            if (code !in 200..299) {
                val errBody = connection.errorStream?.let { s ->
                    runCatching { BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() } }.getOrDefault("")
                }.orEmpty()
                val shortErr = extractConciseErrorMessage(code, errBody, connection.getHeaderField("retry-after"))
                return RawCompletionResponse("", TokenUsage(), headerQuota, code, false, shortErr)
            }

            val contentType = connection.contentType.orEmpty().lowercase(Locale.US)
            if (stream && contentType.contains("event-stream")) {
                onStage("Streaming reply...")
                val acc = StringBuilder()
                var usage: TokenUsage? = null
                var streamFinishReason = ""
                var lastEmitMs = 0L

                BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        val trimmed = line.trim()
                        if (trimmed.isEmpty() || trimmed.startsWith(":")) {
                            line = reader.readLine()
                            continue
                        }
                        if (trimmed.startsWith("data:")) {
                            val data = trimmed.removePrefix("data:").trim()
                            if (data == "[DONE]") break
                            runCatching {
                                val obj = JSONObject(data)
                                val choiceObj = obj.optJSONArray("choices")?.optJSONObject(0)
                                val fr = choiceObj?.optString("finish_reason").orEmpty()
                                if (fr.isNotBlank() && fr != "null") streamFinishReason = fr
                                val deltaObj = choiceObj?.optJSONObject("delta")
                                val piece = deltaObj?.optString("content").orEmpty()
                                if (piece.isNotEmpty()) {
                                    acc.append(piece)
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmitMs >= 70L) {
                                        lastEmitMs = now
                                        val previewClean = acc.toString()
                                            .replace(THINK_TAG_REGEX, "")
                                            .replace(APP_ACTION_REGEX, "")
                                        onStreamDelta(previewClean)
                                    }
                                }
                                val uObj = obj.optJSONObject("usage")
                                if (uObj != null && (uObj.has("total_tokens") || uObj.has("completion_tokens"))) {
                                    val p = uObj.optInt("prompt_tokens", 0)
                                    val c = uObj.optInt("completion_tokens", 0)
                                    val t = uObj.optInt("total_tokens", p + c)
                                    usage = TokenUsage(p, c, t)
                                }
                            }
                        }
                        line = reader.readLine()
                    }
                }

                val fullText = acc.toString()
                val finalUsage = usage ?: TokenUsage(
                    promptChars / 4,
                    fullText.length / 4,
                    ((promptChars + fullText.length) / 4).coerceAtLeast(1)
                )
                return RawCompletionResponse(fullText, finalUsage, headerQuota, code, finishReason = streamFinishReason)
            } else {
                // Standard JSON non-streaming response
                val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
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
                    TokenUsage(prompt, completion, total)
                } else {
                    val estimatedTotal = ((promptChars + content.length) / 4).coerceAtLeast(1)
                    TokenUsage(promptChars / 4, content.length / 4, estimatedTotal)
                }
                val nsFinishReason = root.optJSONArray("choices")?.optJSONObject(0)?.optString("finish_reason").orEmpty()
                return RawCompletionResponse(content, usage, headerQuota, code, finishReason = nsFinishReason)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: java.net.SocketTimeoutException) {
            return RawCompletionResponse("", TokenUsage(), httpCode = 0, isTimeout = true, error = "Request timed out — tap Retry.")
        } catch (e: Exception) {
            return RawCompletionResponse("", TokenUsage(), error = e.message?.take(120) ?: "Connection failed")
        } finally {
            onRegisterConnection(null)
            connection?.disconnect()
        }
    }

    private fun extractConciseErrorMessage(code: Int, rawBody: String, retryAfter: String?): String {
        val parsedMsg = runCatching {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()

        val retryHint = retryAfter?.trim()?.takeIf { it.isNotEmpty() }?.let { " (retry after ${it}s)" }.orEmpty()
        return when {
            code == 401 -> "Invalid API key (HTTP 401)"
            code == 402 -> "Credits required (HTTP 402)"
            code == 429 -> "Rate limited (HTTP 429)$retryHint"
            !parsedMsg.isNullOrBlank() -> "HTTP $code: ${parsedMsg.take(120)}"
            else -> "HTTP $code$retryHint"
        }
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
            put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "hi")))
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
                    val ctxLen = item.optInt("context_length", item.optInt("context_window", 128_000)).coerceAtLeast(2_048)
                    val maxOut = item.optInt("max_output_tokens", item.optInt("max_completion_tokens", 4_096)).coerceAtLeast(256)
                    models.add(
                        ModelInfo(
                            id = id,
                            owner = owner,
                            isFree = isFree,
                            profileKey = profileKey,
                            contextLength = ctxLen,
                            maxOutputTokens = maxOut
                        )
                    )
                }
            } else {
                errorMsg = extractConciseErrorMessage(code, body, null)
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
