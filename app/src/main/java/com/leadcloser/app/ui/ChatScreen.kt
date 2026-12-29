package com.leadcloser.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.Base64
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.leadcloser.app.AppAction
import com.leadcloser.app.AppSettings
import com.leadcloser.app.BannerMessage
import com.leadcloser.app.AiClient
import com.leadcloser.app.BannerType
import com.leadcloser.app.ChatMode
import com.leadcloser.app.QuotaStats
import com.leadcloser.app.ChatMessage
import com.leadcloser.app.ChatRepository
import com.leadcloser.app.CloudMicRecorder
import com.leadcloser.app.DebugLogStore
import com.leadcloser.app.DemoHtmlTools
import com.leadcloser.app.LeadStore
import com.leadcloser.app.ModelAccessStatus
import com.leadcloser.app.ModelInfo
import com.leadcloser.app.OnDeviceSpeechHelper
import com.leadcloser.app.ThinkLevel
import com.leadcloser.app.VoiceGenClient
import com.leadcloser.app.WebSearchSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

private val UrlExtractRegex = Regex("""https?://[^\s<>"')\]]+""")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatScreen(
    messages: List<ChatMessage>,
    draft: String,
    onDraftChange: (String) -> Unit,
    settings: AppSettings,
    syncedModels: List<ModelInfo>,
    onSelectModel: (String) -> Unit,
    onSelectThinkLevel: (ThinkLevel) -> Unit,
    onApplyActions: (List<AppAction>) -> Pair<List<String>, List<AppAction>>,
    onShareImage: (String) -> Unit,
    onViewLibrary: () -> Unit,
    onCopy: (String) -> Unit,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val isGenerating by ChatRepository.isGeneratingFlow.collectAsState()
    val stageText by ChatRepository.stageTextFlow.collectAsState()
    val elapsedSeconds by ChatRepository.elapsedSecondsFlow.collectAsState()
    val banner by ChatRepository.bannerFlow.collectAsState()
    val sessions by LeadStore.sessionsFlow.collectAsState()
    val activeSessionId by LeadStore.activeSessionIdFlow.collectAsState()
    val speakingMessageId by VoiceGenClient.speakingMessageIdFlow.collectAsState()
    val playingAudioPath by VoiceGenClient.playingPathFlow.collectAsState()

    var showModelMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showSessionsDialog by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var researchEnabled by remember { mutableStateOf(false) }
    var showErrorDetails by remember { mutableStateOf<String?>(null) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var previewHtml by remember { mutableStateOf<String?>(null) }
    var chatMode by remember(settings.chatMode) { mutableStateOf(settings.chatMode) }

    var attachedImageBase64 by remember { mutableStateOf<String?>(null) }
    var attachedImageLabel by remember { mutableStateOf("") }
    var attachedFileText by remember { mutableStateOf<String?>(null) }
    var attachedFileLabel by remember { mutableStateOf("") }

    var isListeningOnDevice by remember { mutableStateOf(false) }
    var isRecordingCloud by remember { mutableStateOf(false) }
    var isTranscribingCloud by remember { mutableStateOf(false) }

    val draftBeforeVoice = remember { mutableStateOf("") }

    val intentSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            val base = draft.trim()
            onDraftChange(if (base.isEmpty()) spoken else "$base $spoken")
        }
    }

    val speechHelper = remember {
        OnDeviceSpeechHelper(
            context = context,
            onPartialText = { partial ->
                val base = draftBeforeVoice.value.trim()
                onDraftChange(if (base.isEmpty()) partial else "$base $partial")
            },
            onFinalText = { finalText ->
                val base = draftBeforeVoice.value.trim()
                onDraftChange(if (base.isEmpty()) finalText else "$base $finalText")
            },
            onStateChanged = { listening ->
                isListeningOnDevice = listening
            },
            onError = { msg, tryFallback ->
                ChatRepository.showBanner(msg, BannerType.WARNING)
                if (tryFallback) {
                    runCatching {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, settings.ttsLanguage.ifBlank { "hi-IN" })
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Hindi or English...")
                        }
                        intentSpeechLauncher.launch(intent)
                    }
                }
            }
        )
    }

    LaunchedEffect(Unit) { LeadStore.refreshSessions(context) }

    DisposableEffect(Unit) {
        onDispose {
            speechHelper.cancelAndDestroy()
            if (isRecordingCloud) {
                CloudMicRecorder.stopSilently()
            }
        }
    }

    val startOnDeviceMic = {
        draftBeforeVoice.value = draft
        speechHelper.startListening(settings.ttsLanguage.ifBlank { "hi-IN" })
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            ChatRepository.showBanner("Microphone permission required", BannerType.WARNING)
            return@rememberLauncherForActivityResult
        }
        if (settings.useCloudMic) {
            CloudMicRecorder.start(context)
                .onSuccess { isRecordingCloud = true }
                .onFailure {
                    ChatRepository.showBanner("Cloud mic failed — using on-device mic", BannerType.WARNING)
                    startOnDeviceMic()
                }
        } else {
            startOnDeviceMic()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream) ?: error("Invalid image")
                        val scaled = if (bmp.width > 1024) {
                            val ratio = 1024f / bmp.width
                            Bitmap.createScaledBitmap(bmp, 1024, (bmp.height * ratio).toInt().coerceAtLeast(1), true)
                        } else bmp
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    } ?: error("Cannot read image")
                }.onSuccess { b64 ->
                    withContext(Dispatchers.Main) {
                        attachedImageBase64 = b64
                        attachedImageLabel = "Photo attached"
                        ChatRepository.showBanner("Photo attached", BannerType.INFO)
                    }
                }.onFailure {
                    withContext(Dispatchers.Main) {
                        ChatRepository.showBanner("Image attach failed", BannerType.ERROR)
                    }
                }
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(8000) }
                        ?: error("Cannot read file")
                }.onSuccess { text ->
                    withContext(Dispatchers.Main) {
                        attachedFileText = text
                        attachedFileLabel = uri.lastPathSegment?.substringAfterLast("/")?.take(22) ?: "Document"
                        ChatRepository.showBanner("Document attached", BannerType.INFO)
                    }
                }.onFailure {
                    withContext(Dispatchers.Main) {
                        ChatRepository.showBanner("File attach failed", BannerType.ERROR)
                    }
                }
            }
        }
    }

    val activeProfileKey = settings.activeProfileKey()
    val sortedModels = remember(syncedModels, activeProfileKey) {
        val activeRoot = settings.apiBaseUrl.trim().trimEnd('/').lowercase()
        syncedModels
            .filter {
                it.profileKey.isBlank() ||
                    it.profileKey == activeProfileKey ||
                    (activeRoot.isNotEmpty() && it.profileKey.trimEnd('/').equals(activeRoot, ignoreCase = true))
            }
            .sortedWith(
                compareBy<ModelInfo> {
                    when {
                        it.accessStatus == ModelAccessStatus.WORKING && it.isFree -> 0
                        it.accessStatus == ModelAccessStatus.WORKING -> 1
                        it.accessStatus == ModelAccessStatus.UNKNOWN && it.isFree -> 2
                        it.accessStatus == ModelAccessStatus.UNKNOWN -> 3
                        it.accessStatus == ModelAccessStatus.RATE_LIMITED -> 4
                        else -> 5
                    }
                }.thenBy { it.id }
            )
    }

    val currentModelShort = if (settings.model == AppSettings.AUTO_MODEL_ID || settings.model.isBlank()) {
        "auto"
    } else {
        settings.model.substringAfterLast("/").take(18)
    }
    val activeModelInfo = sortedModels.firstOrNull { it.id == settings.model } ?: sortedModels.firstOrNull()
    val modelContextLimit = activeModelInfo?.contextLength ?: 128_000
    val estimatedContextTokens = remember(messages) { AiClient.estimateContextTokens(messages) }
    val contextMeterText = "${QuotaStats.formatCompact(estimatedContextTokens.toLong())} / ${QuotaStats.formatCompact(modelContextLimit.toLong())}" 

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun triggerSend(overridePrompt: String? = null) {
        val text = (overridePrompt ?: draft).trim()
        if (text.isEmpty() && attachedImageBase64 == null && attachedFileText == null) return

        val imgB64 = attachedImageBase64
        val imgLbl = attachedImageLabel
        val fText = attachedFileText
        val fLbl = attachedFileLabel

        if (overridePrompt == null) {
            onDraftChange("")
            attachedImageBase64 = null
            attachedImageLabel = ""
            attachedFileText = null
            attachedFileLabel = ""
        }

        val useResearch = researchEnabled || chatMode == ChatMode.RESEARCH
        val useThink = chatMode == ChatMode.THINK || chatMode == ChatMode.DEEP_THINK
        ChatRepository.sendPrompt(
            context = context,
            promptText = text,
            deepResearch = useResearch,
            planMode = useThink,
            demoHtmlMode = false,
            attachedImageBase64 = imgB64,
            attachedImageLabel = imgLbl,
            attachedFileText = fText,
            attachedFileLabel = fLbl,
            onActions = onApplyActions
        )
    }

    fun handleMicTap() {
        if (isListeningOnDevice) {
            speechHelper.stopListening()
            return
        }
        if (isRecordingCloud) {
            isRecordingCloud = false
            isTranscribingCloud = true
            scope.launch {
                val wav = CloudMicRecorder.stopAndGetFile()
                if (wav == null) {
                    isTranscribingCloud = false
                    ChatRepository.showBanner("No audio captured", BannerType.WARNING)
                    return@launch
                }
                val res = CloudMicRecorder.transcribe(context, wav, settings)
                isTranscribingCloud = false
                res.onSuccess { text ->
                    val base = draft.trim()
                    onDraftChange(if (base.isEmpty()) text else "$base $text")
                }.onFailure { err ->
                    val msg = err.message.orEmpty()
                    if (msg.contains("400") || msg.contains("404") || msg.contains("501")) {
                        ChatRepository.showBanner("Cloud mic unsupported ($msg) — switched to device mic", BannerType.WARNING)
                        startOnDeviceMic()
                    } else {
                        ChatRepository.showBanner("Mic error: ${msg.take(50)}", BannerType.ERROR)
                    }
                }
            }
            return
        }

        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        if (settings.useCloudMic) {
            CloudMicRecorder.start(context)
                .onSuccess { isRecordingCloud = true }
                .onFailure {
                    ChatRepository.showBanner("Cloud mic unavailable — using device mic", BannerType.WARNING)
                    startOnDeviceMic()
                }
        } else {
            startOnDeviceMic()
        }
    }

    if (showErrorDetails != null) {
        AlertDialog(
            onDismissRequest = { showErrorDetails = null },
            containerColor = CardSurface,
            title = { Text("Error Details", fontWeight = FontWeight.Bold, color = ErrorRed) },
            text = {
                SelectionContainer {
                    Text(showErrorDetails.orEmpty(), fontSize = 12.sp, color = InkDark)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCopy(showErrorDetails.orEmpty())
                    showErrorDetails = null
                }) { Text("Copy") }
            },
            dismissButton = {
                TextButton(onClick = { showErrorDetails = null }) { Text("Close") }
            }
        )
    }

    if (showSessionsDialog) {
        AlertDialog(
            onDismissRequest = { showSessionsDialog = false },
            containerColor = CardSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Chats (${sessions.size})", fontWeight = FontWeight.Bold, color = ForestGreen, fontSize = 16.sp)
                    Button(
                        onClick = {
                            if (isGenerating) ChatRepository.stopGeneration(context)
                            LeadStore.createNewChatSession(context)
                            showSessionsDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) { Text("+ New Chat", fontSize = 11.sp) }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sessions.isEmpty()) {
                        Text("No saved chats yet.", fontSize = 12.sp, color = InkMuted)
                    } else {
                        sessions.forEach { session ->
                            val isActive = session.id == activeSessionId
                            Surface(
                                onClick = {
                                    if (isGenerating) ChatRepository.stopGeneration(context)
                                    LeadStore.switchChatSession(context, session.id)
                                    showSessionsDialog = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isActive) ForestGreenSoft else WarmIvory,
                                border = BorderStroke(1.dp, if (isActive) ForestGreen else HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title.ifBlank { "New Chat" },
                                            fontSize = 13.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = InkDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${session.messageCount} msgs",
                                            fontSize = 10.sp,
                                            color = InkMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { LeadStore.deleteChatSession(context, session.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete chat", tint = InkMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSessionsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            containerColor = CardSurface,
            title = { Text("Website Templates", fontWeight = FontWeight.Bold, color = ForestGreen, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Boutique Store" to "Create a clean mobile-first single-file HTML demo website for an Indian boutique store with Warm Ivory, Bronze, and Forest Green palette, hero section, product grid with prices, and WhatsApp order button.",
                        "Restaurant / Menu" to "Create a clean mobile-first single-file HTML demo website for a cafe/restaurant with categorized menu, prices, chef specials, opening hours, and WhatsApp table booking button.",
                        "Gym / Fitness Studio" to "Create a clean mobile-first single-file HTML demo website for a local gym with membership plans, trainer highlights, schedule, transformation section, and WhatsApp trial booking button."
                    ).forEach { (title, prompt) ->
                        Surface(
                            onClick = {
                                showTemplateDialog = false
                                onDraftChange(prompt)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = WarmIvory,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = InkDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplateDialog = false }) { Text("Close") }
            }
        )
    }

    if (previewHtml != null) {
        DemoPreviewDialog(
            html = previewHtml!!,
            onDismiss = { previewHtml = null },
            onAutoFix = { issues ->
                val html = previewHtml!!
                previewHtml = null
                triggerSend(
                    "Fix these issues in the HTML demo website and return the complete updated single-file HTML:\n$issues\n\n```html\n${html.take(14000)}\n```"
                )
            },
            onNotify = { msg -> ChatRepository.showBanner(msg, BannerType.INFO) }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Row 1: Compact Model Picker + Clear Chat
        Surface(
            color = CardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box {
                        Surface(
                            onClick = { showModelMenu = true },
                            shape = RoundedCornerShape(999.dp),
                            color = WarmIvory,
                            border = BorderStroke(1.dp, BronzeDividerColor)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = currentModelShort,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 170.dp)
                                )
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Select model",
                                    tint = InkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showModelMenu,
                            onDismissRequest = { showModelMenu = false },
                            modifier = Modifier.widthIn(min = 240.dp, max = 320.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("auto", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ForestGreen)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Smart pick by task", fontSize = 11.sp, color = InkMuted)
                                    }
                                },
                                onClick = {
                                    showModelMenu = false
                                    onSelectModel(AppSettings.AUTO_MODEL_ID)
                                }
                            )
                            HorizontalDivider(color = HairlineBorder)
                            if (sortedModels.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Sync models in Settings", fontSize = 12.sp, color = InkMuted) },
                                    onClick = { showModelMenu = false }
                                )
                            } else {
                                sortedModels.take(30).forEach { m ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = m.id.substringAfterLast("/"),
                                                    fontSize = 12.sp,
                                                    color = InkDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (m.accessStatus == ModelAccessStatus.WORKING) {
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("OK", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                                                } else if (m.isFree) {
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("FREE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Bronze)
                                                }
                                            }
                                        },
                                        onClick = {
                                            showModelMenu = false
                                            onSelectModel(m.id)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Mode Dropdown right beside the auto model picker: Instant / Think / Deep Thinking
                    Box {
                        Surface(
                            onClick = { showModeMenu = true },
                            shape = RoundedCornerShape(999.dp),
                            color = if (chatMode == ChatMode.INSTANT) WarmIvory else ForestGreen,
                            border = BorderStroke(1.dp, if (chatMode == ChatMode.INSTANT) BronzeDividerColor else ForestGreen)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = chatMode.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (chatMode == ChatMode.INSTANT) InkDark else Color.White,
                                    maxLines = 1
                                )
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Select mode",
                                    tint = if (chatMode == ChatMode.INSTANT) InkMuted else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showModeMenu,
                            onDismissRequest = { showModeMenu = false },
                            modifier = Modifier.widthIn(min = 170.dp)
                        ) {
                            listOf(ChatMode.INSTANT, ChatMode.THINK, ChatMode.DEEP_THINK).forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (chatMode == mode) FontWeight.Bold else FontWeight.Normal,
                                            color = if (chatMode == mode) ForestGreen else InkDark
                                        )
                                    },
                                    onClick = {
                                        showModeMenu = false
                                        chatMode = mode
                                        val level = when (mode) {
                                            ChatMode.INSTANT -> ThinkLevel.OFF
                                            ChatMode.THINK -> ThinkLevel.MED
                                            ChatMode.DEEP_THINK -> ThinkLevel.HIGH
                                            ChatMode.RESEARCH -> ThinkLevel.MED
                                        }
                                        onSelectThinkLevel(level)
                                        LeadStore.saveSettings(
                                            context,
                                            settings.copy(chatMode = mode, thinkLevel = level, thinkMode = level != ThinkLevel.OFF)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = WarmIvory,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Text(
                                text = contextMeterText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = InkMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                LeadStore.refreshSessions(context)
                                showSessionsDialog = true
                            },
                            color = ForestGreenSoft,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Chats (${sessions.size.coerceAtLeast(1)})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ForestGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
            }
        }

        // Pinned dismissible 1-line themed banner (never covers input box or keyboard)
        if (banner != null) {
            ChatBanner(
                banner = banner!!,
                onDismiss = { ChatRepository.dismissBanner() },
                onDetails = { details -> showErrorDetails = details }
            )
        }

        // Main Chat Area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item(key = "empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ForestGreenSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "LeadCloser AI Assistant",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        Text(
                            text = "Hinglish replies, demo websites, pricing updates & quick photo ideas.",
                            fontSize = 12.sp,
                            color = InkMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "Handle price bargain" to "Client bol raha hai rate zyada hai. Polite Hinglish bargain reply do.",
                                "Pitch Demo + Admin" to "Client ko demo website aur admin panel add-on pitch karne ka short reply banao.",
                                "Follow-up politely" to "Purane lead ko bina pushy lage polite Hinglish follow-up bhejne ka text likho.",
                                "Update my pricing" to "Mera current pricing aur demo URL update karne mein help karo."
                            ).forEach { (label, prompt) ->
                                Surface(
                                    onClick = { onDraftChange(prompt) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = CardSurface,
                                    border = BorderStroke(1.dp, BronzeDividerColor)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ForestGreen,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        settings = settings,
                        isSpeaking = speakingMessageId == msg.id,
                        isPlayingAudio = msg.audioPath.isNotBlank() && playingAudioPath == msg.audioPath,
                        onCopy = onCopy,
                        onShareText = { text ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(share, "Share message"))
                            }
                        },
                        onToggleVoice = {
                            if (msg.audioPath.isNotBlank()) {
                                VoiceGenClient.togglePlay(msg.audioPath) { err ->
                                    ChatRepository.showBanner(err, BannerType.ERROR)
                                }
                            } else if (settings.useOfflineTtsFallback) {
                                VoiceGenClient.toggleSpeakMessage(
                                    context = context,
                                    messageId = msg.id,
                                    rawText = msg.content,
                                    settings = settings,
                                    onNotice = { n -> ChatRepository.showBanner(n, BannerType.WARNING) },
                                    onError = { e -> ChatRepository.showBanner(e, BannerType.ERROR) }
                                )
                            } else {
                                scope.launch {
                                    val res = VoiceGenClient.generateCloudVoiceFile(
                                        context = context,
                                        text = msg.content,
                                        settings = settings,
                                        cacheKey = msg.id
                                    )
                                    res.onSuccess { vr ->
                                        LeadStore.updateChatMessage(context, msg.id, persist = true) {
                                            it.copy(audioPath = vr.filePath)
                                        }
                                        VoiceGenClient.togglePlay(vr.filePath)
                                    }.onFailure { err ->
                                        DebugLogStore.append(context, "Voice", err.message ?: "Cloud voice error")
                                        ChatRepository.showBanner(
                                            "Cloud voice unavailable — playing offline voice",
                                            BannerType.WARNING
                                        )
                                        VoiceGenClient.toggleSpeakMessage(
                                            context = context,
                                            messageId = msg.id,
                                            rawText = msg.content,
                                            settings = settings,
                                            onNotice = { n -> ChatRepository.showBanner(n, BannerType.WARNING) },
                                            onError = { e -> ChatRepository.showBanner(e, BannerType.ERROR) }
                                        )
                                    }
                                }
                            }
                        },
                        onRetry = { failedPrompt ->
                            LeadStore.removeChatMessage(context, msg.id)
                            triggerSend(failedPrompt)
                        },
                        onPreviewHtml = { html -> previewHtml = html },
                        onSaveHtml = { html ->
                            scope.launch {
                                DemoHtmlTools.saveToDownloads(context, html)
                                    .onSuccess { p -> ChatRepository.showBanner("Saved: $p", BannerType.INFO) }
                                    .onFailure { e -> ChatRepository.showBanner("Save failed: ${e.message?.take(40)}", BannerType.ERROR) }
                            }
                        },
                        onShareHtml = { html ->
                            DemoHtmlTools.shareHtml(context, html)
                                .onFailure { e -> ChatRepository.showBanner("Share failed: ${e.message?.take(40)}", BannerType.ERROR) }
                        },
                        onEditHtml = { onDraftChange("Edit this demo website: ") },
                        onContinueCutOff = { ChatRepository.continueCutOffMessage(context, msg.id) },
                        onShareImage = onShareImage,
                        onViewLibrary = onViewLibrary
                    )
                }
            }

            if (isGenerating) {
                item(key = "live_progress") {
                    LiveProgressCard(
                        stage = stageText.ifBlank { "Working..." },
                        elapsedSeconds = elapsedSeconds
                    )
                }
            }
        }

        // Attachment chips (if any)
        if (attachedImageBase64 != null || attachedFileText != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardSurface)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (attachedImageBase64 != null) {
                    AttachmentChip(
                        label = attachedImageLabel.ifBlank { "Photo" },
                        onRemove = {
                            attachedImageBase64 = null
                            attachedImageLabel = ""
                        }
                    )
                }
                if (attachedFileText != null) {
                    AttachmentChip(
                        label = attachedFileLabel.ifBlank { "Doc" },
                        onRemove = {
                            attachedFileText = null
                            attachedFileLabel = ""
                        }
                    )
                }
            }
        }

        // Compact Bottom Input Bar
        Surface(
            color = CardSurface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                HorizontalDivider(color = HairlineBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // + Button (34dp circle)
                    Box {
                        Surface(
                            onClick = { showAttachMenu = true },
                            shape = CircleShape,
                            color = WarmIvory,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Tools and attach",
                                    tint = ForestGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showAttachMenu,
                            onDismissRequest = { showAttachMenu = false },
                            modifier = Modifier.widthIn(min = 240.dp)
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Psychology,
                                        null,
                                        tint = if (researchEnabled) ForestGreen else Bronze,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (researchEnabled) "Research Mode: ON ✓" else "Research Mode (Web Search)",
                                        fontSize = 13.sp,
                                        fontWeight = if (researchEnabled) FontWeight.Bold else FontWeight.Normal,
                                        color = if (researchEnabled) ForestGreen else InkDark,
                                        maxLines = 1
                                    )
                                },
                                onClick = {
                                    showAttachMenu = false
                                    researchEnabled = !researchEnabled
                                    ChatRepository.showBanner(
                                        if (researchEnabled) "Research Mode ON" else "Research Mode OFF",
                                        BannerType.INFO
                                    )
                                }
                            )
                            HorizontalDivider(color = HairlineBorder)
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, null, tint = ForestGreen, modifier = Modifier.size(18.dp)) },
                                text = { Text("Upload Photo", fontSize = 13.sp, maxLines = 1) },
                                onClick = {
                                    showAttachMenu = false
                                    imagePicker.launch("image/*")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Description, null, tint = ForestGreen, modifier = Modifier.size(18.dp)) },
                                text = { Text("Upload Text / Doc", fontSize = 13.sp, maxLines = 1) },
                                onClick = {
                                    showAttachMenu = false
                                    filePicker.launch("text/*")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null, tint = Bronze, modifier = Modifier.size(18.dp)) },
                                text = { Text("Generate Free Photo", fontSize = 13.sp, maxLines = 1) },
                                onClick = {
                                    showAttachMenu = false
                                    onDraftChange("Ek royal blue chanderi kurti ki boutique product photo bana do")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Description, null, tint = Bronze, modifier = Modifier.size(18.dp)) },
                                text = {
                                    Text(
                                        text = "Website Templates\n(Boutique / Menu / Gym)",
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        lineHeight = 16.sp
                                    )
                                },
                                onClick = {
                                    showAttachMenu = false
                                    showTemplateDialog = true
                                }
                            )
                        }
                    }

                    // Input Text Field (compact 1-line placeholder, expands up to 4 lines)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        placeholder = {
                            Text(
                                text = "Ask AI...",
                                fontSize = 13.sp,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        minLines = 1,
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = WarmIvory,
                            unfocusedContainerColor = WarmIvory,
                            focusedBorderColor = ForestGreen,
                            unfocusedBorderColor = HairlineBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    // Mic button (40dp circle, pulsing red while listening + cancel tap)
                    val isMicActive = isListeningOnDevice || isRecordingCloud
                    val pulseAlpha = if (isMicActive) {
                        val transition = rememberInfiniteTransition(label = "micPulse")
                        val a by transition.animateFloat(
                            initialValue = 0.55f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
                            label = "alpha"
                        )
                        a
                    } else 1f

                    if (isMicActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (isListeningOnDevice) speechHelper.cancelAndDestroy()
                                    if (isRecordingCloud) {
                                        CloudMicRecorder.stopSilently()
                                        isRecordingCloud = false
                                    }
                                },
                                shape = CircleShape,
                                color = SoftSand,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Cancel mic", tint = InkDark, modifier = Modifier.size(14.dp))
                                }
                            }
                            Surface(
                                onClick = { handleMicTap() },
                                shape = CircleShape,
                                color = ErrorRed,
                                modifier = Modifier.size(34.dp).alpha(pulseAlpha)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.GraphicEq, contentDescription = "Stop listening", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = { handleMicTap() },
                            shape = CircleShape,
                            color = WarmIvory,
                            border = BorderStroke(1.dp, HairlineBorder),
                            enabled = !isTranscribingCloud,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isTranscribingCloud) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ForestGreen)
                                } else {
                                    Icon(Icons.Outlined.GraphicEq, contentDescription = "Voice input", tint = ForestGreen, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    // Send / Active Square Stop button (40dp)
                    if (isGenerating) {
                        Surface(
                            onClick = { ChatRepository.stopGeneration(context) },
                            shape = RoundedCornerShape(10.dp),
                            color = ErrorRed,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Stop, contentDescription = "Stop", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        val canSend = draft.isNotBlank() || attachedImageBase64 != null || attachedFileText != null
                        Surface(
                            onClick = { if (canSend) triggerSend() },
                            shape = CircleShape,
                            color = if (canSend) ForestGreen else ForestGreen.copy(alpha = 0.35f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = "Send",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    selected: Boolean,
    showDropdownArrow: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) ForestGreen else WarmIvory,
        border = BorderStroke(1.dp, if (selected) ForestGreen else HairlineBorder)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Color.White else InkDark,
                maxLines = 1
            )
            if (showDropdownArrow) {
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (selected) Color.White else InkMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBanner(
    banner: BannerMessage,
    onDismiss: () -> Unit,
    onDetails: (String) -> Unit
) {
    var dragOffset by remember(banner) { mutableFloatStateOf(0f) }
    val bgColor = when (banner.type) {
        BannerType.INFO -> ForestGreen
        BannerType.WARNING -> Bronze
        BannerType.ERROR -> ErrorRed
    }

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(dragOffset.roundToInt(), 0) }
            .pointerInput(banner) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(dragOffset) > 120f) onDismiss() else dragOffset = 0f
                    },
                    onDragCancel = { dragOffset = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffset += dragAmount
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = banner.text,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (banner.type == BannerType.ERROR && !banner.details.isNullOrBlank()) {
                Text(
                    text = "Details",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onDetails(banner.details) }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Icon(
                Icons.Outlined.Close,
                contentDescription = "Dismiss",
                tint = Color.White,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onDismiss() }
            )
        }
    }
}

@Composable
private fun LiveProgressCard(
    stage: String,
    elapsedSeconds: Int
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BronzeDividerColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = ForestGreen
            )
            Text(
                text = stage,
                fontSize = 12.sp,
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${elapsedSeconds}s",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Bronze
            )
        }
    }
}

@Composable
private fun AttachmentChip(
    label: String,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ForestGreenSoft,
        border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text(label, fontSize = 11.sp, color = ForestGreen, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Outlined.Close,
                contentDescription = "Remove",
                tint = ForestGreen,
                modifier = Modifier
                    .size(13.dp)
                    .clickable { onRemove() }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(
    message: ChatMessage,
    settings: AppSettings,
    isSpeaking: Boolean,
    isPlayingAudio: Boolean,
    onCopy: (String) -> Unit,
    onShareText: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onRetry: (String) -> Unit,
    onPreviewHtml: (String) -> Unit,
    onSaveHtml: (String) -> Unit,
    onShareHtml: (String) -> Unit,
    onEditHtml: () -> Unit = {},
    onContinueCutOff: () -> Unit = {},
    onShareImage: (String) -> Unit,
    onViewLibrary: () -> Unit
) {
    val context = LocalContext.current
    val isUser = message.role == "user"
    val bubbleColor = if (isUser) ForestGreen else CardSurface
    val textColor = if (isUser) Color.White else InkDark

    val extractedHtml = remember(message.content, message.isStreaming) {
        if (!isUser && !message.isStreaming) DemoHtmlTools.extractHtmlFromMessage(message.content) else null
    }
    val urls = remember(message.content) {
        if (!isUser && extractedHtml == null) {
            UrlExtractRegex.findAll(message.content)
                .map { it.value.trimEnd('.', ',', ')', ';') }
                .distinct()
                .take(4)
                .toList()
        } else emptyList()
    }
    var sourcesExpanded by remember(message.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 14.dp
            ),
            border = if (isUser) null else BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.widthIn(max = 318.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isUser && message.modeTag.isNotBlank()) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = message.modeTag,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                if (!isUser && message.warningTag.isNotBlank()) {
                    Surface(
                        color = BronzeSoft,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Bronze.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = message.warningTag,
                            fontSize = 10.sp,
                            color = InkDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (extractedHtml != null) {
                    val proseOnly = message.content
                        .replace(Regex("(?is)```html.*?```"), "")
                        .replace(Regex("(?is)<!doctype\\s+html.*?</html>"), "")
                        .replace(Regex("(?is)<html.*?</html>"), "")
                        .trim()
                    if (proseOnly.isNotBlank()) {
                        SelectionContainer {
                            Text(
                                text = formatBasicMarkdown(proseOnly),
                                fontSize = 13.sp,
                                color = textColor,
                                lineHeight = 19.sp
                            )
                        }
                    }
                    DemoArtifactCard(
                        html = extractedHtml,
                        onCopyHtml = { onCopy(extractedHtml) },
                        onSaveHtml = { onSaveHtml(extractedHtml) },
                        onPreview = { onPreviewHtml(extractedHtml) },
                        onShareHtml = { onShareHtml(extractedHtml) },
                        onEditHtml = onEditHtml
                    )
                } else if (message.content.isNotBlank()) {
                    SelectionContainer {
                        Text(
                            text = if (isUser) AnnotatedString(message.content) else formatBasicMarkdown(message.content),
                            fontSize = 13.sp,
                            color = textColor,
                            lineHeight = 19.sp
                        )
                    }
                } else if (message.isStreaming) {
                    Text("Thinking...", fontSize = 12.sp, color = InkMuted)
                }

                // Clickable link chips so URLs never wrap trailing slashes awkwardly
                if (urls.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        urls.forEach { url ->
                            Surface(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = WarmIvory,
                                border = BorderStroke(1.dp, BronzeDividerColor)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Outlined.Link, null, tint = ForestGreen, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = url.removePrefix("https://").removePrefix("http://").take(28),
                                        fontSize = 10.sp,
                                        color = ForestGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Generated photo preview
                if (message.imagePath.isNotBlank()) {
                    LocalFileImage(
                        filePath = message.imagePath,
                        contentDescription = message.content,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onShareImage(message.imagePath) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) { Text("Share", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = onViewLibrary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) { Text("View in Library", fontSize = 11.sp) }
                    }
                }

                // Applied Smart Action chips
                if (message.appliedActions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        message.appliedActions.forEach { act ->
                            Surface(
                                color = SuccessGreenSoft,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Applied: $act",
                                    fontSize = 10.sp,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Collapsible Sources list (Deep Research)
                if (message.sources.isNotEmpty()) {
                    Surface(
                        onClick = { sourcesExpanded = !sourcesExpanded },
                        shape = RoundedCornerShape(8.dp),
                        color = WarmIvory,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sources (${message.sources.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ForestGreen
                                )
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = InkMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            if (sourcesExpanded) {
                                Spacer(Modifier.height(4.dp))
                                message.sources.forEach { src: WebSearchSource ->
                                    Text(
                                        text = "• ${src.title.ifBlank { src.url }}",
                                        fontSize = 10.sp,
                                        color = ForestGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
                                                }
                                            }
                                            .padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isUser && message.isCutOff && !message.isStreaming) {
                    Button(
                        onClick = onContinueCutOff,
                        colors = ButtonDefaults.buttonColors(containerColor = Bronze),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Continue", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Persistent failed message state with Retry & Copy
                if (message.errorText.isNotBlank()) {
                    Surface(
                        color = Color(0xFFFBE9E7),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = message.errorText,
                                fontSize = 11.sp,
                                color = ErrorRed,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (message.failedPrompt.isNotBlank()) {
                                    Text(
                                        text = "Retry",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ForestGreen,
                                        modifier = Modifier.clickable { onRetry(message.failedPrompt) }
                                    )
                                }
                                Text(
                                    text = "Copy",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = InkDark,
                                    modifier = Modifier.clickable { onCopy(message.errorText) }
                                )
                            }
                        }
                    }
                }

                // 2-Line Footer for Assistant messages
                if (!isUser && !message.isStreaming && message.content.isNotBlank()) {
                    HorizontalDivider(color = HairlineBorder)
                    val voiceActive = isSpeaking || isPlayingAudio
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FooterAction(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Copy",
                            onClick = { onCopy(message.content) }
                        )
                        FooterAction(
                            icon = if (voiceActive) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                            label = if (voiceActive) "Stop" else "Voice",
                            tint = if (voiceActive) ErrorRed else InkMuted,
                            onClick = onToggleVoice
                        )
                        FooterAction(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            onClick = { onShareText(message.content) }
                        )
                    }

                    val metaParts = buildList {
                        if (message.totalTokens > 0) add("${message.totalTokens} tokens")
                        if (message.usedProvider.isNotBlank()) add(message.usedProvider)
                        if (message.usedModel.isNotBlank()) add(message.usedModel.substringAfterLast("/"))
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString(" · "),
                            fontSize = 10.sp,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FooterAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = InkMuted,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable { onClick() }
            .padding(vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, fontSize = 11.sp, color = tint, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DemoArtifactCard(
    html: String,
    onCopyHtml: () -> Unit,
    onSaveHtml: () -> Unit,
    onPreview: () -> Unit,
    onShareHtml: () -> Unit,
    onEditHtml: () -> Unit = {}
) {
    val audit = remember(html) { DemoHtmlTools.auditHtml(html) }
    val scoreBg = if (audit.score >= 80) SuccessGreenSoft else BronzeSoft
    val scoreFg = if (audit.score >= 80) SuccessGreen else Bronze

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = WarmIvory,
        border = BorderStroke(1.dp, BronzeDividerColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Description, null, tint = ForestGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Demo Website (.html)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ForestGreen)
                }
                Surface(color = scoreBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = "${audit.score}/100",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = scoreFg,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "${html.length / 1024} KB · ${if (audit.issues.isEmpty()) "Audit passed" else "${audit.issues.size} suggestions"}",
                fontSize = 10.sp,
                color = InkMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCopyHtml,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f).height(30.dp)
                ) { Text("Copy HTML", fontSize = 10.sp, maxLines = 1) }
                OutlinedButton(
                    onClick = onSaveHtml,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f).height(30.dp)
                ) { Text("Save .html", fontSize = 10.sp, maxLines = 1) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onPreview,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f).height(30.dp)
                ) { Text("Preview", fontSize = 10.sp, maxLines = 1) }
                OutlinedButton(
                    onClick = onShareHtml,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f).height(30.dp)
                ) { Text("Share .html", fontSize = 10.sp, maxLines = 1) }
                OutlinedButton(
                    onClick = onEditHtml,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f).height(30.dp)
                ) { Text("Edit This", fontSize = 10.sp, maxLines = 1) }
            }
        }
    }
}

private fun formatBasicMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x14000000))) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
internal fun DemoPreviewDialog(
    html: String,
    onDismiss: () -> Unit,
    onAutoFix: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audit = remember(html) { DemoHtmlTools.auditHtml(html) }

    var showCode by remember { mutableStateOf(false) }
    var isMobileViewport by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var jsErrors by remember { mutableStateOf<List<String>>(emptyList()) }
    var layoutStatus by remember { mutableStateOf("Inspecting...") }

    val allIssues = remember(audit, jsErrors, layoutStatus) {
        buildList {
            addAll(audit.issues)
            jsErrors.forEach { add("JS Error: $it") }
            if (layoutStatus.startsWith("Overflow")) add(layoutStatus)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
        containerColor = WarmIvory,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Demo Preview", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ForestGreen)
                Surface(
                    color = if (audit.score >= 80 && allIssues.isEmpty()) SuccessGreenSoft else BronzeSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${audit.score}/100",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (audit.score >= 80 && allIssues.isEmpty()) SuccessGreen else Bronze,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showCode,
                        onClick = { showCode = false },
                        label = { Text("Preview", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = showCode,
                        onClick = { showCode = true },
                        label = { Text("Code", fontSize = 11.sp) }
                    )
                    if (!showCode) {
                        FilterChip(
                            selected = isMobileViewport,
                            onClick = { isMobileViewport = !isMobileViewport },
                            label = { Text(if (isMobileViewport) "Mobile" else "Desktop", fontSize = 11.sp) }
                        )
                    }
                    Text(
                        text = layoutStatus,
                        fontSize = 10.sp,
                        color = InkMuted,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(start = 4.dp)
                    )
                }

                if (showCode) {
                    Surface(
                        color = CardSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().height(300.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = html,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = InkDark,
                                modifier = Modifier.verticalScroll(rememberScrollState()).padding(8.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().height(440.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    webViewRef = this
                                    settings.javaScriptEnabled = true
                                    settings.allowFileAccess = false
                                    settings.domStorageEnabled = true
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                                            if (msg.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                                jsErrors = (jsErrors + msg.message().take(80)).distinct().take(3)
                                            }
                                            return true
                                        }
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            view?.evaluateJavascript(DemoHtmlTools.WEBVIEW_INSPECT_JS) { raw ->
                                                val cleaned = raw?.trim('"')?.replace("\\\"", "\"")?.replace("\\\\", "\\")
                                                    ?: return@evaluateJavascript
                                                runCatching {
                                                    val obj = JSONObject(cleaned)
                                                    val overflow = obj.optBoolean("overflow", false)
                                                    val brokenImgs = obj.optInt("brokenImgs", 0)
                                                    layoutStatus = when {
                                                        overflow -> "Overflow detected"
                                                        brokenImgs > 0 -> "$brokenImgs broken img"
                                                        else -> "Mobile OK"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    loadDataWithBaseURL("https://demo.local/", html, "text/html", "UTF-8", null)
                                }
                            },
                            update = { wv ->
                                wv.settings.useWideViewPort = !isMobileViewport
                                wv.settings.loadWithOverviewMode = !isMobileViewport
                                wv.settings.userAgentString = if (isMobileViewport) {
                                    null
                                } else {
                                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36"
                                }
                                wv.reload()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (allIssues.isNotEmpty()) {
                    Surface(
                        color = BronzeSoft,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Audit Findings (${allIssues.size}):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkDark)
                            allIssues.take(3).forEach { issue ->
                                Text("• $issue", fontSize = 10.sp, color = InkMuted)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                DemoHtmlTools.saveToDownloads(context, html)
                                    .onSuccess { path -> onNotify("Saved: $path") }
                                    .onFailure { err -> onNotify("Save failed: ${err.message}") }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) { Text("Save", fontSize = 10.sp) }
                    OutlinedButton(
                        onClick = {
                            val wv = webViewRef
                            if (wv == null || wv.width <= 0 || wv.height <= 0) {
                                onNotify("Preview still loading")
                            } else {
                                runCatching {
                                    val w = wv.width.coerceAtMost(1080)
                                    val h = wv.height.coerceAtMost(1920)
                                    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                                    val canvas = android.graphics.Canvas(bmp)
                                    wv.draw(canvas)
                                    DemoHtmlTools.shareScreenshot(context, bmp).getOrThrow()
                                }.onFailure { onNotify("Screenshot failed") }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) { Text("Screenshot", fontSize = 10.sp, maxLines = 1) }
                    OutlinedButton(
                        onClick = {
                            DemoHtmlTools.shareHtml(context, html)
                                .onFailure { onNotify("Share failed: ${it.message}") }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) { Text(".html", fontSize = 10.sp) }
                }
            }
        },
        confirmButton = {
            if (allIssues.isNotEmpty()) {
                Button(
                    onClick = { onAutoFix(allIssues.joinToString("\n") { "- $it" }) },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) { Text("Auto-Fix", fontSize = 12.sp) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
