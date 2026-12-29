package com.leadcloser.app

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.util.UUID

/**
 * App-level singleton repository holding active Chat requests and banners.
 * Uses SupervisorJob + Dispatchers.IO so switching tabs never cancels active requests.
 */
object ChatRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isGenerating = MutableStateFlow(false)
    val isGeneratingFlow: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _stageText = MutableStateFlow("")
    val stageTextFlow: StateFlow<String> = _stageText.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSecondsFlow: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private val _banner = MutableStateFlow<BannerMessage?>(null)
    val bannerFlow: StateFlow<BannerMessage?> = _banner.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var timerJob: Job? = null

    @Volatile
    private var bannerDismissJob: Job? = null

    @Volatile
    private var activeConnection: HttpURLConnection? = null

    fun showBanner(text: String, type: BannerType = BannerType.INFO, details: String? = null) {
        bannerDismissJob?.cancel()
        _banner.value = BannerMessage(text = text.trim().take(120), type = type, details = details)
        if (type == BannerType.INFO) {
            bannerDismissJob = scope.launch {
                delay(2_500L)
                _banner.value = null
            }
        }
    }

    fun dismissBanner() {
        bannerDismissJob?.cancel()
        _banner.value = null
    }

    fun stopGeneration(context: Context? = null) {
        val job = activeJob
        activeJob = null
        timerJob?.cancel()
        timerJob = null
        runCatching { activeConnection?.disconnect() }
        activeConnection = null
        job?.cancel()
        _isGenerating.value = false
        _stageText.value = ""
        _elapsedSeconds.value = 0

        if (context != null) {
            val msgs = LeadStore.chatFlow.value
            val streaming = msgs.lastOrNull { it.isStreaming }
            if (streaming != null) {
                LeadStore.updateChatMessage(context, streaming.id, persist = true) { msg ->
                    msg.copy(
                        content = msg.content.ifBlank { "(Stopped)" },
                        isStreaming = false
                    )
                }
            }
        }
        showBanner("Generation stopped", BannerType.WARNING)
    }

    fun sendPrompt(
        context: Context,
        promptText: String,
        deepResearch: Boolean,
        planMode: Boolean,
        demoHtmlMode: Boolean,
        attachedImageBase64: String? = null,
        attachedImageLabel: String = "",
        attachedFileText: String? = null,
        attachedFileLabel: String = "",
        onActions: (List<AppAction>) -> Pair<List<String>, List<AppAction>>
    ) {
        val appCtx = context.applicationContext
        val settings = LeadStore.loadSettings(appCtx)
        if (settings.apiBaseUrl.isBlank()) {
            showBanner("Set API Base URL in Settings → AI & Models", BannerType.ERROR)
            return
        }

        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isEmpty() && attachedImageBase64 == null && attachedFileText == null) return

        // Cancel any previous running request cleanly
        if (_isGenerating.value) {
            stopGeneration(appCtx)
        }

        val modeTag = when {
            demoHtmlMode -> "Demo HTML"
            deepResearch -> "Deep Research"
            planMode -> "Plan"
            else -> ""
        }

        val displayMsg = buildString {
            if (attachedImageLabel.isNotBlank()) append("[$attachedImageLabel] ")
            if (attachedFileLabel.isNotBlank()) append("[$attachedFileLabel] ")
            append(cleanPrompt.ifBlank { "Analyze attached item." })
        }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            content = displayMsg,
            modeTag = modeTag
        )
        LeadStore.appendChatMessage(appCtx, userMsg)

        val assistantId = UUID.randomUUID().toString()
        val placeholder = ChatMessage(
            id = assistantId,
            role = "assistant",
            content = "",
            modeTag = modeTag,
            isStreaming = true
        )
        LeadStore.appendChatMessage(appCtx, placeholder)

        _isGenerating.value = true
        _stageText.value = if (deepResearch) "Preparing search queries..." else "Selecting model..."
        _elapsedSeconds.value = 0

        timerJob?.cancel()
        timerJob = scope.launch {
            var sec = 0
            while (_isGenerating.value) {
                delay(1_000L)
                sec++
                _elapsedSeconds.value = sec
            }
        }

        val job = scope.launch {
            try {
                var sources: List<WebSearchSource> = emptyList()
                var warningTag = ""

                if (deepResearch) {
                    val queries = WebSearchClient.deriveQueries(cleanPrompt)
                    val outcome = WebSearchClient.search(
                        settings = settings,
                        queries = queries,
                        onStage = { stage -> _stageText.value = stage }
                    )
                    sources = outcome.sources
                    if (outcome.blockedOrUnavailable) {
                        warningTag = outcome.note
                        _stageText.value = "Synthesizing from model knowledge..."
                    } else {
                        _stageText.value = "Found ${sources.size} sources · Synthesizing..."
                    }
                }

                val conversationSnapshot = LeadStore.chatFlow.value.filter { it.id != assistantId }
                val result = AiClient.chatStream(
                    settings = settings,
                    conversation = conversationSnapshot,
                    thinkLevel = settings.thinkLevel,
                    deepResearch = deepResearch,
                    planMode = planMode,
                    demoHtmlMode = demoHtmlMode,
                    attachedImageBase64 = attachedImageBase64,
                    attachedFileText = attachedFileText,
                    searchSources = sources,
                    context = appCtx,
                    onRegisterConnection = { conn -> activeConnection = conn },
                    onStage = { stage -> _stageText.value = stage },
                    onStreamDelta = { partial, usedModel, usedProvider ->
                        LeadStore.updateChatMessage(appCtx, assistantId, persist = false) { msg ->
                            msg.copy(
                                content = partial,
                                usedModel = usedModel,
                                usedProvider = usedProvider,
                                sources = sources,
                                warningTag = warningTag,
                                isStreaming = true
                            )
                        }
                    }
                )

                if (result.remoteQuota != null) {
                    LeadStore.saveRemoteQuota(appCtx, result.remoteQuota)
                }
                if (result.usage.totalTokens > 0) {
                    LeadStore.recordTokenUsage(appCtx, result.usage.totalTokens)
                }

                if (result.error != null) {
                    LeadStore.updateChatMessage(appCtx, assistantId, persist = true) { msg ->
                        msg.copy(
                            content = msg.content.trim(),
                            errorText = result.error,
                            failedPrompt = cleanPrompt,
                            usedModel = result.usedModel,
                            usedProvider = result.usedProvider,
                            sources = sources,
                            warningTag = warningTag,
                            isStreaming = false
                        )
                    }
                    DebugLogStore.append(appCtx, "Chat", "${result.usedProvider}/${result.usedModel}: ${result.error}")
                    showBanner(result.error, BannerType.ERROR, details = result.error)
                } else {
                    val (applied, photoActions) = if (result.actions.isNotEmpty()) {
                        onActions(result.actions)
                    } else {
                        emptyList<String>() to emptyList()
                    }

                    val lowerReply = result.content.lowercase()
                    val looksLikeHtml = lowerReply.contains("<!doctype html") || lowerReply.contains("<html")
                    val missingClosingHtml = looksLikeHtml && !lowerReply.contains("</html>")
                    val isCutOff = result.finishReason.equals("length", ignoreCase = true) || missingClosingHtml

                    LeadStore.updateChatMessage(appCtx, assistantId, persist = true) { msg ->
                        msg.copy(
                            content = result.content.ifBlank {
                                if (applied.isNotEmpty()) "Done! Action applied." else "(Empty response)"
                            },
                            totalTokens = result.usage.totalTokens,
                            appliedActions = applied,
                            usedModel = result.usedModel,
                            usedProvider = result.usedProvider,
                            sources = sources,
                            warningTag = warningTag,
                            errorText = "",
                            failedPrompt = "",
                            isStreaming = false,
                            isCutOff = isCutOff
                        )
                    }

                    // Auto-save Demo HTML into Saved Demos if generated
                    val html = DemoHtmlTools.extractHtmlFromMessage(result.content)
                    if (html != null) {
                        val audit = DemoHtmlTools.auditHtml(html)
                        LeadStore.saveDemo(
                            appCtx,
                            DemoAsset(
                                id = UUID.randomUUID().toString(),
                                title = cleanPrompt.take(36).ifBlank { "Demo Website" },
                                html = html,
                                score = audit.score
                            )
                        )
                    }

                    // Execute free photo generation tool calls automatically
                    photoActions.forEach { photoAct ->
                        val imgPrompt = photoAct.prompt.ifBlank { photoAct.value }
                        val style = photoAct.style.takeIf { it in ImageGenClient.STYLES } ?: "Boutique Product"
                        val aspect = photoAct.aspect.takeIf { it in ImageGenClient.ASPECT_OPTIONS } ?: "3:4"

                        _stageText.value = "Generating photo..."
                        val imgResult = ImageGenClient.generateFreePhoto(
                            context = appCtx,
                            prompt = imgPrompt,
                            style = style,
                            modelId = "flux",
                            aspect = aspect,
                            category = "AI Generated"
                        )
                        imgResult.onSuccess { asset ->
                            LeadStore.appendChatMessage(
                                appCtx,
                                ChatMessage(
                                    id = UUID.randomUUID().toString(),
                                    role = "assistant",
                                    content = "Generated ($style · $aspect): ${asset.prompt}",
                                    appliedActions = listOf("Saved to Library"),
                                    imagePath = asset.filePath,
                                    imageAssetId = asset.id
                                )
                            )
                        }.onFailure { err ->
                            showBanner("Photo failed: ${err.message?.take(60) ?: "error"}", BannerType.ERROR)
                        }
                    }
                }
            } catch (_: CancellationException) {
                // Already handled cleanly in stopGeneration()
            } catch (e: Exception) {
                LeadStore.updateChatMessage(appCtx, assistantId, persist = true) { msg ->
                    msg.copy(
                        errorText = e.message?.take(120) ?: "Unexpected error",
                        failedPrompt = cleanPrompt,
                        isStreaming = false
                    )
                }
                showBanner(e.message?.take(80) ?: "Unexpected error", BannerType.ERROR)
            } finally {
                timerJob?.cancel()
                timerJob = null
                activeConnection = null
                _isGenerating.value = false
                _stageText.value = ""
                _elapsedSeconds.value = 0
                activeJob = null
            }
        }

        job.invokeOnCompletion {
            if (job.isCancelled) {
                runCatching { activeConnection?.disconnect() }
            }
        }
        activeJob = job
    }

    fun continueCutOffMessage(
        context: Context,
        messageId: String
    ) {
        val appCtx = context.applicationContext
        if (_isGenerating.value) return
        val existing = LeadStore.chatFlow.value.firstOrNull { it.id == messageId } ?: return
        val settings = LeadStore.loadSettings(appCtx)
        if (settings.apiBaseUrl.isBlank()) {
            showBanner("Set API Base URL in Settings", BannerType.ERROR)
            return
        }

        _isGenerating.value = true
        _stageText.value = "Continuing HTML..."
        _elapsedSeconds.value = 0

        val tail = existing.content.takeLast(1200)
        val prompt = "Continue EXACTLY from where the previous HTML cut off. Output ONLY the remaining code until </html> without repeating what was already sent.\n\nPrevious ending:\n$tail"
        val continuationTurn = listOf(
            ChatMessage(id = UUID.randomUUID().toString(), role = "user", content = prompt)
        )

        val job = scope.launch {
            try {
                val result = AiClient.chatStream(
                    settings = settings,
                    conversation = continuationTurn,
                    thinkLevel = ThinkLevel.MED,
                    demoHtmlMode = true,
                    context = appCtx,
                    onRegisterConnection = { activeConnection = it },
                    onStage = { _stageText.value = it }
                )
                if (result.usage.totalTokens > 0) {
                    LeadStore.recordTokenUsage(appCtx, result.usage.totalTokens)
                }
                if (result.error != null) {
                    showBanner(result.error, BannerType.ERROR)
                } else {
                    val combined = existing.content + "\n" + result.content
                    val stillCutOff = result.finishReason.equals("length", ignoreCase = true) ||
                        !combined.lowercase().contains("</html>")
                    LeadStore.updateChatMessage(appCtx, messageId, persist = true) { msg ->
                        msg.copy(
                            content = combined,
                            totalTokens = msg.totalTokens + result.usage.totalTokens,
                            isCutOff = stillCutOff,
                            isStreaming = false
                        )
                    }
                    DemoHtmlTools.extractHtmlFromMessage(combined)?.let { html ->
                        val audit = DemoHtmlTools.auditHtml(html)
                        LeadStore.saveDemo(
                            appCtx,
                            DemoAsset(
                                id = UUID.randomUUID().toString(),
                                title = "Continued Demo",
                                html = html,
                                score = audit.score
                            )
                        )
                    }
                }
            } finally {
                activeConnection = null
                _isGenerating.value = false
                _stageText.value = ""
                _elapsedSeconds.value = 0
                activeJob = null
            }
        }
        activeJob = job
    }
}
