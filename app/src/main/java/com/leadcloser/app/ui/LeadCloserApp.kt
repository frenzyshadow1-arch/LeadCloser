package com.leadcloser.app.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import android.util.Base64
import java.io.ByteArrayOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.leadcloser.app.AiClient
import com.leadcloser.app.AppAction
import com.leadcloser.app.AppSettings
import com.leadcloser.app.ChatMessage
import com.leadcloser.app.ChatRepository
import com.leadcloser.app.BannerType
import com.leadcloser.app.CloudMicRecorder
import com.leadcloser.app.DemoAsset
import com.leadcloser.app.DemoHtmlTools
import com.leadcloser.app.FollowUpReminderReceiver
import com.leadcloser.app.ChatMode
import com.leadcloser.app.DebugLogStore
import com.leadcloser.app.DirectReplyManager
import com.leadcloser.app.ImageGenClient
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject
import com.leadcloser.app.LeadItem
import com.leadcloser.app.LeadNotificationListener
import com.leadcloser.app.LeadPipeline
import com.leadcloser.app.LeadStatus
import com.leadcloser.app.LeadStore
import com.leadcloser.app.PluginConnectorClient
import com.leadcloser.app.PluginConnector
import com.leadcloser.app.MediaAsset
import com.leadcloser.app.ModelAccessStatus
import com.leadcloser.app.ModelInfo
import com.leadcloser.app.PendingDirectReply
import com.leadcloser.app.PipelineOutcome
import com.leadcloser.app.ProfileQuotaStats
import com.leadcloser.app.ProviderDetector
import com.leadcloser.app.ProviderProfile
import com.leadcloser.app.QuotaStats
import com.leadcloser.app.RemoteQuotaSnapshot
import com.leadcloser.app.SupportedPlatforms
import com.leadcloser.app.ThinkLevel
import com.leadcloser.app.VoiceGenClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class AppTab(val title: String) {
    LEADS("Leads"),
    FOLLOW_UP("Follow-up"),
    CHAT("Chat"),
    LIBRARY("Library"),
    SETTINGS("Settings")
}

private enum class SettingsSection(val label: String) {
    AI_MODELS("AI & Models"),
    QUOTA("Quota & Limits"),
    BUSINESS("Business Profile"),
    AUTOMATION("Automation & Test"),
    CONNECTORS("Connectors")
}

internal val BronzeDividerColor = Bronze.copy(alpha = 0.25f)
internal val SuccessGreen = Color(0xFF2E7D32)
internal val SuccessGreenSoft = Color(0xFFE4F2E7)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadCloserApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val leads by LeadStore.leadsFlow.collectAsState()
    val quota by LeadStore.quotaFlow.collectAsState()
    val remoteQuota by LeadStore.remoteQuotaFlow.collectAsState()
    val profileQuotas by LeadStore.profileQuotasFlow.collectAsState()
    val chatMessages by LeadStore.chatFlow.collectAsState()
    val profiles by LeadStore.profilesFlow.collectAsState()
    val syncedModels by LeadStore.modelsFlow.collectAsState()
    val mediaAssets by LeadStore.mediaFlow.collectAsState()
    val savedDemos by LeadStore.demosFlow.collectAsState()
    val settings by LeadStore.settingsFlow.collectAsState()
    val listenerConnected by LeadNotificationListener.isConnected.collectAsState()
    val activeReplyLeadIds by DirectReplyManager.activeLeadIdsFlow.collectAsState()
    val pendingReplies by DirectReplyManager.pendingRepliesFlow.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var requestedSettingsSection by remember { mutableStateOf<SettingsSection?>(null) }
    var listenerEnabled by remember { mutableStateOf(LeadNotificationListener.isPermissionEnabled(context)) }
    var chatDraft by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        LeadStore.loadSettings(context)
        LeadStore.refreshLeads(context)
        LeadStore.refreshQuota(context)
        LeadStore.refreshRemoteQuota(context)
        LeadStore.refreshProfileQuotas(context)
        LeadStore.refreshChat(context)
        LeadStore.refreshProfiles(context)
        LeadStore.refreshModels(context)
        LeadStore.refreshMedia(context)
        LeadStore.refreshDemos(context)
        listenerEnabled = LeadNotificationListener.isPermissionEnabled(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = LeadNotificationListener.isPermissionEnabled(context)
                LeadStore.refreshQuota(context)
                LeadStore.refreshRemoteQuota(context)
                LeadStore.refreshProfileQuotas(context)
                LeadStore.refreshLeads(context)
                LeadStore.refreshMedia(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        showMessage("Copied $label")
    }

    fun openExternalChat(lead: LeadItem) {
        val pending = LeadStore.getPendingIntent(lead.id)
        if (pending != null) {
            val sent = runCatching { pending.send() }.isSuccess
            if (sent) return
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(lead.packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }
                .onFailure { showMessage("Unable to open ${lead.platform}") }
        } else {
            showMessage("${lead.platform} is not installed")
        }
    }

    fun openAiChatForLead(lead: LeadItem) {
        val history = lead.messageHistory.ifEmpty { listOf(lead.message) }
            .takeLast(6)
            .joinToString("\n") { "- $it" }
        chatDraft = "Client inquiry on ${lead.platform} from \"${lead.sender}\":\n$history\n\nBest closing reply draft karo (short, polite Hinglish)."
        selectedTab = AppTab.CHAT.ordinal
    }

    fun makeDemoForLead(lead: LeadItem) {
        val current = LeadStore.loadSettings(context)
        LeadStore.saveSettings(context, current.copy(chatMode = ChatMode.THINK, thinkLevel = ThinkLevel.HIGH, thinkMode = true))
        chatDraft = "Build a polished mobile-first single-file HTML demo website for client \"${lead.sender}\" (${lead.platform}). Requirement: ${lead.message}. Include Warm Ivory/Bronze/Forest Green luxury styling, product/service cards, and a WhatsApp inquiry button."
        selectedTab = AppTab.CHAT.ordinal
    }

    fun applySmartActions(actions: List<AppAction>): Pair<List<String>, List<AppAction>> {
        val appliedLabels = mutableListOf<String>()
        val photoActions = mutableListOf<AppAction>()
        var current = LeadStore.loadSettings(context)
        var settingsChanged = false

        actions.forEach { act ->
            when (act.action.lowercase(Locale.US)) {
                "update_pricing" -> if (act.value.isNotBlank()) {
                    current = current.copy(pricingInfo = act.value.trim())
                    settingsChanged = true
                    appliedLabels.add("Pricing updated")
                }
                "update_demo_url" -> if (act.value.isNotBlank()) {
                    current = current.copy(demoUrl = act.value.trim())
                    settingsChanged = true
                    appliedLabels.add("Demo URL updated")
                }
                "add_own_handle" -> if (act.value.isNotBlank()) {
                    val existing = current.parsedOwnHandles().toMutableList()
                    val clean = act.value.trim().removePrefix("@").trim()
                    if (clean.isNotEmpty() && existing.none { it.equals(clean, ignoreCase = true) }) {
                        existing.add(clean)
                    }
                    current = current.copy(ownHandles = existing.joinToString(", "))
                    settingsChanged = true
                    appliedLabels.add("Handle added: $clean")
                }
                "set_think_mode" -> {
                    val enabled = act.value.equals("true", ignoreCase = true) ||
                        act.value.equals("on", ignoreCase = true) ||
                        act.value == "1"
                    val lvl = when (act.value.lowercase(Locale.US)) {
                        "low" -> ThinkLevel.LOW
                        "med", "medium" -> ThinkLevel.MED
                        "high" -> ThinkLevel.HIGH
                        else -> if (enabled) ThinkLevel.MED else ThinkLevel.OFF
                    }
                    current = current.copy(thinkMode = lvl != ThinkLevel.OFF, thinkLevel = lvl)
                    settingsChanged = true
                    appliedLabels.add("Think: ${lvl.label}")
                }
                "set_model" -> if (act.value.isNotBlank()) {
                    current = current.copy(model = act.value.trim())
                    settingsChanged = true
                    appliedLabels.add("Model: ${act.value.trim().substringAfterLast("/")}")
                }
                "set_quota" -> {
                    val parsed = act.value.filter { it.isDigit() }.toLongOrNull()
                    if (parsed != null && parsed >= 1_000L) {
                        LeadStore.updateTotalQuota(context, parsed)
                        appliedLabels.add("Quota: ${QuotaStats.formatCompact(parsed)}")
                    }
                }
                "reset_quota" -> {
                    LeadStore.resetQuotaUsage(context)
                    appliedLabels.add("Quota reset")
                }
                "set_reply_delay" -> {
                    val parsed = act.value.filter { it.isDigit() }.toIntOrNull()
                    if (parsed != null) {
                        val valid = AppSettings.REPLY_DELAY_OPTIONS.minByOrNull { kotlin.math.abs(it - parsed) } ?: 0
                        current = current.copy(replyDelaySeconds = valid)
                        settingsChanged = true
                        appliedLabels.add("Reply delay: ${AppSettings.formatDelayLabel(valid)}")
                    }
                }
                "send_reply" -> {
                    val replyText = act.value.trim()
                    if (replyText.isNotEmpty()) {
                        val allLeads = LeadStore.refreshLeads(context)
                        val targetLead = if (act.sender.isNotBlank() && !act.sender.equals("LATEST", ignoreCase = true)) {
                            allLeads.firstOrNull { it.sender.contains(act.sender, ignoreCase = true) }
                        } else null
                        val resolvedLead = targetLead ?: allLeads.firstOrNull()
                        if (resolvedLead != null) {
                            val delayOverride = if (act.delaySeconds >= 0) act.delaySeconds else current.replyDelaySeconds
                            DirectReplyManager.scheduleOrSend(
                                context = context,
                                lead = resolvedLead,
                                text = replyText,
                                delaySecondsOverride = delayOverride
                            ) { msg -> showMessage(msg) }
                            val labelDelay = if (delayOverride <= 0) "now" else "in ${delayOverride}s"
                            appliedLabels.add("Reply queued $labelDelay → ${resolvedLead.sender}")
                        } else {
                            appliedLabels.add("No lead found to reply")
                        }
                    }
                }
                "generate_photo" -> {
                    if (act.prompt.isNotBlank() || act.value.isNotBlank()) {
                        photoActions.add(act)
                        appliedLabels.add("Photo queued")
                    }
                }
            }
        }

        if (settingsChanged) {
            LeadStore.saveSettings(context, current)
        }
        return appliedLabels to photoActions
    }

    val isProviderConfigured = settings.apiBaseUrl.isNotBlank()
    val providerLabel = settings.detectedProvider.ifBlank {
        if (isProviderConfigured) ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey, syncedModels)
        else "Custom"
    }
    val activeProfileQuota = profileQuotas[settings.activeProfileKey()]
    val quotaPillText = when {
        activeProfileQuota != null -> activeProfileQuota.smartPillLabel(quota.totalQuota)
        remoteQuota?.balanceLabel?.isNotBlank() == true -> remoteQuota!!.balanceLabel
        remoteQuota?.remainingTokens != null -> "${QuotaStats.formatCompact(remoteQuota!!.remainingTokens!!)} left"
        remoteQuota?.remainingRequests != null -> "${remoteQuota!!.remainingRequests} req left"
        quota.totalQuota > 0L -> "${QuotaStats.formatCompact(quota.remainingTokens)} left"
        else -> "${QuotaStats.formatCompact(quota.usedTokens)} used"
    }
    val lowQuota = quota.isLowQuota && activeProfileQuota?.hasRemoteLimit() != true && remoteQuota?.isAutoDetected != true

    Scaffold(
        containerColor = WarmIvory,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WarmIvory,
                    titleContentColor = ForestGreen
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "LeadCloser",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = ForestGreen
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = CardSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, BronzeDividerColor)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                listenerConnected || listenerEnabled -> SuccessGreen
                                                isProviderConfigured -> Bronze
                                                else -> ErrorRed
                                            }
                                        )
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = providerLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                },
                actions = {
                    Surface(
                        onClick = {
                            requestedSettingsSection = SettingsSection.QUOTA
                            selectedTab = AppTab.SETTINGS.ordinal
                        },
                        color = if (lowQuota) Color(0xFFFBE9E7) else ForestGreenSoft,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (lowQuota) ErrorRed else HairlineBorder),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = quotaPillText,
                            color = if (lowQuota) ErrorRed else ForestGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = CardSurface,
                tonalElevation = 2.dp
            ) {
                AppTab.entries.forEachIndexed { index, tab ->
                    val icon = when (tab) {
                        AppTab.LEADS -> Icons.Outlined.MarkChatUnread
                        AppTab.FOLLOW_UP -> Icons.Outlined.PlaylistAddCheck
                        AppTab.CHAT -> Icons.AutoMirrored.Outlined.Chat
                        AppTab.LIBRARY -> Icons.Outlined.PhotoLibrary
                        AppTab.SETTINGS -> Icons.Outlined.Settings
                    }
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title, maxLines = 1, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ForestGreen,
                            selectedTextColor = ForestGreen,
                            indicatorColor = ForestGreenSoft,
                            unselectedIconColor = InkMuted,
                            unselectedTextColor = InkMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(WarmIvory)
        ) {
            when (AppTab.entries[selectedTab]) {
                AppTab.LEADS -> LeadsScreen(
                    leads = leads,
                    demoUrl = settings.demoUrl,
                    activeReplyLeadIds = activeReplyLeadIds,
                    pendingReplies = pendingReplies,
                    onCopyReply = { idx, reply -> copyText("Reply ${idx + 1}", reply) },
                    onSendDirectReply = { lead, reply ->
                        DirectReplyManager.scheduleOrSend(context, lead, reply) { msg ->
                            showMessage(msg)
                        }
                    },
                    onSendReplyNow = { lead ->
                        DirectReplyManager.sendNow(context, lead) { msg -> showMessage(msg) }
                    },
                    onCancelPendingReply = { leadId ->
                        DirectReplyManager.cancel(leadId)
                        showMessage("Delayed reply cancelled")
                    },
                    onCopyDemo = { url -> copyText("Demo Link", url) },
                    onOpenExternalChat = ::openExternalChat,
                    onOpenAiChat = ::openAiChatForLead,
                    onMakeDemo = ::makeDemoForLead,
                    onStatusChange = { leadId, status ->
                        LeadStore.updateLeadStatus(context, leadId, status)
                        showMessage("Moved to ${status.label}")
                    },
                    onDeleteLead = { leadId ->
                        LeadStore.deleteLead(context, leadId)
                        showMessage("Lead removed")
                    }
                )

                AppTab.FOLLOW_UP -> FollowUpScreen(
                    leads = leads,
                    onStatusChange = { leadId, newStatus ->
                        LeadStore.updateLeadStatus(context, leadId, newStatus)
                        showMessage("Moved to ${newStatus.label}")
                    }
                )

                AppTab.CHAT -> ChatScreen(
                    messages = chatMessages,
                    draft = chatDraft,
                    onDraftChange = { chatDraft = it },
                    settings = settings,
                    syncedModels = syncedModels,
                    onSelectModel = { modelId ->
                        LeadStore.saveSettings(context, settings.copy(model = modelId))
                    },
                    onSelectThinkLevel = { level ->
                        LeadStore.saveSettings(
                            context,
                            settings.copy(thinkLevel = level, thinkMode = level != ThinkLevel.OFF)
                        )
                    },
                    onApplyActions = ::applySmartActions,
                    onShareImage = { path ->
                        ImageGenClient.shareImage(context, path)
                            .onFailure { showMessage("Share failed: ${it.message}") }
                    },
                    onViewLibrary = { selectedTab = AppTab.LIBRARY.ordinal },
                    onCopy = { text -> copyText("AI reply", text) },
                    onClear = {
                        LeadStore.clearChat(context)
                    }
                )

                AppTab.LIBRARY -> LibraryScreen(
                    assets = mediaAssets,
                    savedDemos = savedDemos,
                    settings = settings,
                    onOpenSettings = { selectedTab = AppTab.SETTINGS.ordinal },
                    onNotify = ::showMessage
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    profiles = profiles,
                    syncedModels = syncedModels,
                    quota = quota,
                    remoteQuota = remoteQuota,
                    isListenerActive = listenerConnected || listenerEnabled,
                    requestedSection = requestedSettingsSection,
                    onRequestedSectionHandled = { requestedSettingsSection = null },
                    onSaveSettings = { updated ->
                        LeadStore.saveSettings(context, updated)
                    },
                    onNotify = ::showMessage,
                    onSampleLeadSaved = { selectedTab = AppTab.LEADS.ordinal }
                )
            }
        }
    }
}

@Composable
private fun LeadsScreen(
    leads: List<LeadItem>,
    demoUrl: String,
    activeReplyLeadIds: Set<String>,
    pendingReplies: Map<String, PendingDirectReply>,
    onCopyReply: (Int, String) -> Unit,
    onSendDirectReply: (LeadItem, String) -> Unit,
    onSendReplyNow: (LeadItem) -> Unit,
    onCancelPendingReply: (String) -> Unit,
    onCopyDemo: (String) -> Unit,
    onOpenExternalChat: (LeadItem) -> Unit,
    onOpenAiChat: (LeadItem) -> Unit,
    onMakeDemo: (LeadItem) -> Unit = {},
    onStatusChange: (String, LeadStatus) -> Unit,
    onDeleteLead: (String) -> Unit
) {
    if (leads.isEmpty()) {
        EmptyStateCard(
            title = "No client leads yet",
            subtitle = "Enable Notification Access under Settings → Automation & Test, then run the sample test or wait for a real inquiry."
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(leads, key = { it.id }) { lead ->
            LeadCard(
                lead = lead,
                demoUrl = demoUrl,
                hasRemoteInput = activeReplyLeadIds.contains(lead.id),
                pendingReply = pendingReplies[lead.id],
                onCopyReply = onCopyReply,
                onSendDirectReply = { reply -> onSendDirectReply(lead, reply) },
                onSendReplyNow = { onSendReplyNow(lead) },
                onCancelPendingReply = { onCancelPendingReply(lead.id) },
                onCopyDemo = onCopyDemo,
                onOpenExternalChat = { onOpenExternalChat(lead) },
                onOpenAiChat = { onOpenAiChat(lead) },
                onMakeDemo = { onMakeDemo(lead) },
                onStatusChange = { status -> onStatusChange(lead.id, status) },
                onDelete = { onDeleteLead(lead.id) }
            )
        }
    }
}

@Composable
private fun LeadCard(
    lead: LeadItem,
    demoUrl: String,
    hasRemoteInput: Boolean,
    pendingReply: PendingDirectReply?,
    onCopyReply: (Int, String) -> Unit,
    onSendDirectReply: (String) -> Unit,
    onSendReplyNow: () -> Unit,
    onCancelPendingReply: () -> Unit,
    onCopyDemo: (String) -> Unit,
    onOpenExternalChat: () -> Unit,
    onOpenAiChat: () -> Unit,
    onMakeDemo: () -> Unit = {},
    onStatusChange: (LeadStatus) -> Unit,
    onDelete: () -> Unit
) {
    val timeText = remember(lead.timestampMs) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(lead.timestampMs))
    }
    val history = remember(lead.messageHistory, lead.message) {
        lead.messageHistory.ifEmpty { listOf(lead.message) }.takeLast(6)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlatformBadge(lead.platform)
                    StatusBadge(lead.status)
                    if (history.size > 1) {
                        Text(
                            text = "${history.size} msgs",
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete lead",
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = lead.sender,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(text = timeText, fontSize = 11.sp, color = InkMuted)
            }

            // Bronze Countdown Banner while delayed RemoteInput reply is queued
            if (pendingReply != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = BronzeSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Bronze),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sending in ${pendingReply.secondsRemaining}s...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = InkDark
                            )
                            Text(
                                text = pendingReply.text,
                                fontSize = 11.sp,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        TextButton(
                            onClick = onSendReplyNow,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Send Now", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ForestGreen)
                        }
                        TextButton(
                            onClick = onCancelPendingReply,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Cancel", fontSize = 11.sp, color = ErrorRed)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Surface(
                color = SoftSand,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (history.size > 1) {
                        history.dropLast(1).forEach { prev ->
                            Text(text = prev, color = InkMuted, fontSize = 12.sp)
                        }
                    }
                    Text(
                        text = history.lastOrNull().orEmpty(),
                        color = InkDark,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = Bronze,
                    modifier = Modifier.padding(top = 2.dp).size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = lead.summary,
                    color = ForestGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LeadStatus.entries.forEach { status ->
                    val selected = lead.status == status
                    FilterChip(
                        selected = selected,
                        onClick = { onStatusChange(status) },
                        label = { Text(status.label, fontSize = 11.sp) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BronzeSoft,
                            selectedLabelColor = InkDark,
                            selectedLeadingIconColor = Bronze
                        )
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenExternalChat,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Chat", fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = onMakeDemo,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) { Text("Make Demo", fontSize = 10.sp) }
                OutlinedButton(
                    onClick = onOpenAiChat,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, Bronze),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkDark)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, tint = Bronze, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                val cardContext = LocalContext.current
                var showRemindMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { showRemindMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ForestGreen)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = "Remind", modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = showRemindMenu,
                        onDismissRequest = { showRemindMenu = false }
                    ) {
                        val now = System.currentTimeMillis()
                        val cal = java.util.Calendar.getInstance()
                        val tom11 = (cal.clone() as java.util.Calendar).apply {
                            add(java.util.Calendar.DAY_OF_YEAR, 1)
                            set(java.util.Calendar.HOUR_OF_DAY, 11)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                        }.timeInMillis
                        val tom18 = (cal.clone() as java.util.Calendar).apply {
                            add(java.util.Calendar.DAY_OF_YEAR, 1)
                            set(java.util.Calendar.HOUR_OF_DAY, 18)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                        }.timeInMillis
                        listOf(
                            "Today +2h" to (now + 2L * 60L * 60L * 1_000L),
                            "Tomorrow 11 AM" to tom11,
                            "Tomorrow 6 PM" to tom18,
                            "In 24 Hours" to (now + 24L * 60L * 60L * 1_000L)
                        ).forEach { (label, ts) ->
                            DropdownMenuItem(
                                text = { Text(label, fontSize = 12.sp) },
                                onClick = {
                                    showRemindMenu = false
                                    FollowUpReminderReceiver.scheduleAt(cardContext, lead, ts)
                                    ChatRepository.showBanner("Reminder ($label) → ${lead.sender}", BannerType.INFO)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Custom Time...", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ForestGreen) },
                            onClick = {
                                showRemindMenu = false
                                val c = java.util.Calendar.getInstance()
                                android.app.TimePickerDialog(
                                    cardContext,
                                    { _, hour, minute ->
                                        val targetCal = java.util.Calendar.getInstance().apply {
                                            set(java.util.Calendar.HOUR_OF_DAY, hour)
                                            set(java.util.Calendar.MINUTE, minute)
                                            set(java.util.Calendar.SECOND, 0)
                                            if (timeInMillis <= System.currentTimeMillis()) {
                                                add(java.util.Calendar.DAY_OF_YEAR, 1)
                                            }
                                        }
                                        FollowUpReminderReceiver.scheduleAt(cardContext, lead, targetCal.timeInMillis)
                                        val hhmm = String.format(Locale.US, "%02d:%02d", hour, minute)
                                        ChatRepository.showBanner("Reminder ($hhmm) → ${lead.sender}", BannerType.INFO)
                                    },
                                    c.get(java.util.Calendar.HOUR_OF_DAY),
                                    c.get(java.util.Calendar.MINUTE),
                                    false
                                ).show()
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = BronzeDividerColor)
            Spacer(Modifier.height(10.dp))

            Text(
                text = "Quick Replies",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkMuted
            )
            Spacer(Modifier.height(6.dp))

            lead.replies.take(3).forEachIndexed { idx, reply ->
                Surface(
                    color = WarmIvory,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(text = reply, fontSize = 13.sp, color = InkDark)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onCopyReply(idx, reply) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy ${idx + 1}", fontSize = 11.sp)
                            }
                            if (hasRemoteInput) {
                                Button(
                                    onClick = { onSendDirectReply(reply) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Send", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { onCopyDemo(demoUrl) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Bronze),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ForestGreen)
            ) {
                Icon(Icons.Outlined.Link, contentDescription = null, tint = Bronze, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Demo Link", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FollowUpScreen(
    leads: List<LeadItem>,
    onStatusChange: (String, LeadStatus) -> Unit
) {
    var activeFilter by remember { mutableStateOf<LeadStatus?>(null) }
    val filtered = if (activeFilter == null) leads else leads.filter { it.status == activeFilter }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeFilter == null,
                onClick = { activeFilter = null },
                label = { Text("All (${leads.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ForestGreen,
                    selectedLabelColor = Color.White
                )
            )
            LeadStatus.entries.forEach { status ->
                val count = leads.count { it.status == status }
                FilterChip(
                    selected = activeFilter == status,
                    onClick = { activeFilter = status },
                    label = { Text("${status.label} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ForestGreen,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                title = "No leads in this stage",
                subtitle = "Change filter or update a lead's status below."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { lead ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lead.sender,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = InkDark,
                                    modifier = Modifier.weight(1f)
                                )
                                PlatformBadge(lead.platform)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(text = lead.summary, fontSize = 13.sp, color = InkMuted)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LeadStatus.entries.forEach { status ->
                                    val selected = lead.status == status
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onStatusChange(lead.id, status) },
                                        label = { Text(status.label, fontSize = 12.sp) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BronzeSoft,
                                            selectedLabelColor = InkDark,
                                            selectedLeadingIconColor = Bronze
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    assets: List<MediaAsset>,
    savedDemos: List<DemoAsset> = emptyList(),
    settings: AppSettings,
    onOpenSettings: () -> Unit,
    onNotify: (String) -> Unit
) {
    var previewDemoHtml by remember { mutableStateOf<String?>(null) }
    if (previewDemoHtml != null) {
        DemoPreviewDialog(
            html = previewDemoHtml!!,
            onDismiss = { previewDemoHtml = null },
            onAutoFix = { _ -> previewDemoHtml = null; onNotify("Use Chat → Edit This to update the demo") },
            onNotify = onNotify
        )
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var prompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(ImageGenClient.STYLES.first()) }
    var selectedModelId by remember { mutableStateOf("flux") }
    var selectedAspect by remember { mutableStateOf("3:4") }
    var isGenerating by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf("All") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val category = if (activeCategory == "All") "Product Shoots" else activeCategory
                ImageGenClient.importFromGallery(context, uri, category = category)
                    .onSuccess { onNotify("Imported photo into $category") }
                    .onFailure { onNotify("Import failed: ${it.message}") }
            }
        }
    }

    val filteredAssets = remember(assets, activeCategory, searchQuery) {
        assets.filter { asset ->
            val catMatch = activeCategory == "All" || asset.category.equals(activeCategory, ignoreCase = true)
            val q = searchQuery.trim().lowercase(Locale.US)
            val qMatch = q.isEmpty() ||
                asset.prompt.lowercase(Locale.US).contains(q) ||
                asset.style.lowercase(Locale.US).contains(q) ||
                asset.category.lowercase(Locale.US).contains(q)
            catMatch && qMatch
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!settings.hasDedicatedImageProviderConfigured()) {
            item {
                Surface(
                    onClick = onOpenSettings,
                    color = BronzeSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Bronze),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = Bronze,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add a free Hugging Face token in Settings for HD, watermark-free FLUX photos.",
                            fontSize = 12.sp,
                            color = InkDark,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Top Card: Free AI Photo Generator
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                border = BorderStroke(1.dp, BronzeDividerColor)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Free AI Photo Generator",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = ForestGreen
                        )
                        Surface(color = SuccessGreenSoft, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "0 TOKENS",
                                color = SuccessGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Describe the photo") },
                        placeholder = { Text("e.g. Royal blue chanderi kurti on ivory backdrop") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Style", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ImageGenClient.STYLES.forEach { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = { Text(style, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BronzeSoft,
                                    selectedLabelColor = InkDark
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImageGenClient.MODEL_OPTIONS.forEach { (id, label) ->
                                FilterChip(
                                    selected = selectedModelId == id,
                                    onClick = { selectedModelId = id },
                                    label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestGreenSoft,
                                        selectedLabelColor = ForestGreen
                                    )
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImageGenClient.ASPECT_OPTIONS.forEach { aspect ->
                                FilterChip(
                                    selected = selectedAspect == aspect,
                                    onClick = { selectedAspect = aspect },
                                    label = { Text(aspect, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestGreen,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (prompt.isBlank()) {
                                    onNotify("Enter a photo prompt first")
                                    return@Button
                                }
                                isGenerating = true
                                scope.launch {
                                    val result = ImageGenClient.generateFreePhoto(
                                        context = context,
                                        prompt = prompt,
                                        style = selectedStyle,
                                        modelId = selectedModelId,
                                        aspect = selectedAspect,
                                        category = "AI Generated"
                                    )
                                    isGenerating = false
                                    result.onSuccess {
                                        onNotify("Free photo generated & saved!")
                                    }.onFailure { err ->
                                        onNotify("Generation failed: ${err.message}")
                                    }
                                }
                            },
                            enabled = !isGenerating,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generating...")
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Generate Free Photo")
                            }
                        }

                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Bronze)
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Import from Gallery", tint = Bronze, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Search + Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search library...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface,
                        focusedBorderColor = ForestGreen,
                        unfocusedBorderColor = HairlineBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ImageGenClient.CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = activeCategory == cat,
                            onClick = { activeCategory = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestGreen,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        if (filteredAssets.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No photos yet", fontWeight = FontWeight.Bold, color = ForestGreen)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Generate a free AI product photo above or import one from your gallery.",
                            fontSize = 12.sp,
                            color = InkMuted
                        )
                    }
                }
            }
        } else {
            // 2-column grid rendered cleanly inside LazyColumn rows
            val rows = filteredAssets.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { asset ->
                        MediaAssetCard(
                            asset = asset,
                            modifier = Modifier.weight(1f),
                            onShare = {
                                ImageGenClient.shareImage(context, asset.filePath)
                                    .onFailure { onNotify("Share failed: ${it.message}") }
                            },
                            onSaveGallery = {
                                scope.launch {
                                    ImageGenClient.saveToGallery(context, asset)
                                        .onSuccess { onNotify("Saved to Gallery (Pictures/LeadCloser)") }
                                        .onFailure { onNotify("Save failed: ${it.message}") }
                                }
                            },
                            onDelete = {
                                LeadStore.deleteMedia(context, asset.id)
                                onNotify("Deleted photo")
                            }
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        if (savedDemos.isNotEmpty()) {
            item(key = "saved_demos_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Saved Demos (${savedDemos.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = ForestGreen,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
            items(savedDemos.take(15), key = { "demo_${it.id}" }) { demo ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, BronzeDividerColor),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(demo.title.ifBlank { "Saved Demo" }, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${demo.score}/100", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Bronze)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { previewDemoHtml = demo.html },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) { Text("Preview", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = { DemoHtmlTools.shareHtml(context, demo.html).onFailure { onNotify("Share failed") } },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) { Text("Share .html", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = {
                                    LeadStore.deleteDemo(context, demo.id)
                                    onNotify("Demo deleted")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) { Text("Delete", fontSize = 11.sp, color = ErrorRed) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaAssetCard(
    asset: MediaAsset,
    modifier: Modifier = Modifier,
    onShare: () -> Unit,
    onSaveGallery: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (asset.aspect == "1:1") 1f else 0.75f)
            ) {
                LocalFileImage(
                    filePath = asset.filePath,
                    contentDescription = asset.prompt,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(color = Color.Black.copy(alpha = 0.62f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = asset.aspect,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Surface(color = ForestGreen.copy(alpha = 0.85f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = asset.category.take(10),
                            color = Color.White,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = asset.prompt.ifBlank { asset.style },
                    fontSize = 11.sp,
                    color = InkDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth().height(30.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share to Chat", fontSize = 10.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onSaveGallery,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Gallery", fontSize = 10.sp)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = ErrorRed, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun LocalFileImage(
    filePath: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = filePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(filePath)
                if (!f.exists()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 800 || bounds.outHeight / sample > 800) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(f.absolutePath, opts)
            }.getOrNull()
        }
    }

    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(SoftSand),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = InkMuted)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(
    settings: AppSettings,
    profiles: List<ProviderProfile>,
    syncedModels: List<ModelInfo>,
    quota: QuotaStats,
    remoteQuota: RemoteQuotaSnapshot?,
    isListenerActive: Boolean,
    requestedSection: SettingsSection? = null,
    onRequestedSectionHandled: () -> Unit = {},
    onSaveSettings: (AppSettings) -> Unit,
    onNotify: (String) -> Unit,
    onSampleLeadSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSection by remember { mutableStateOf(SettingsSection.AI_MODELS) }

    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            activeSection = requestedSection
            onRequestedSectionHandled()
        }
    }

    var profileName by remember { mutableStateOf("") }
    var apiBaseUrl by remember(settings.apiBaseUrl) { mutableStateOf(settings.apiBaseUrl) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var model by remember(settings.model) { mutableStateOf(settings.model) }
    var freeOnly by remember(settings.freeModelsOnly) { mutableStateOf(settings.freeModelsOnly) }

    var demoUrl by remember(settings.demoUrl) { mutableStateOf(settings.demoUrl) }
    var ownHandles by remember(settings.ownHandles) { mutableStateOf(settings.ownHandles) }
    var pricingInfo by remember(settings.pricingInfo) { mutableStateOf(settings.pricingInfo) }
    var pauseOnLowQuota by remember(settings.pauseOnLowQuota) { mutableStateOf(settings.pauseOnLowQuota) }
    var replyDelaySeconds by remember(settings.replyDelaySeconds) { mutableIntStateOf(settings.replyDelaySeconds) }
    var autoQueueDelayedReply by remember(settings.autoQueueDelayedReply) { mutableStateOf(settings.autoQueueDelayedReply) }
    var imageProvider by remember(settings.imageProvider) { mutableStateOf(settings.imageProvider) }
    var hfToken by remember(settings.hfToken) { mutableStateOf(settings.hfToken) }
    var cloudflareAccountId by remember(settings.cloudflareAccountId) { mutableStateOf(settings.cloudflareAccountId) }
    var cloudflareApiToken by remember(settings.cloudflareApiToken) { mutableStateOf(settings.cloudflareApiToken) }
    var customImageModel by remember(settings.customImageModel) { mutableStateOf(settings.customImageModel) }
    var totalQuotaInput by remember(quota.totalQuota) { mutableStateOf(quota.totalQuota.toString()) }

    var showKey by remember { mutableStateOf(false) }
    var showHfToken by remember { mutableStateOf(false) }
    var showCfToken by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var isRefreshingQuota by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var verifyJob by remember { mutableStateOf<Job?>(null) }
    var verifyProgress by remember { mutableStateOf("") }

    var useCloudMic by remember(settings.useCloudMic) { mutableStateOf(settings.useCloudMic) }
    var useOfflineTtsFallback by remember(settings.useOfflineTtsFallback) { mutableStateOf(settings.useOfflineTtsFallback) }
    var ttsLanguage by remember(settings.ttsLanguage) { mutableStateOf(settings.ttsLanguage.ifBlank { "hi-IN" }) }
    var ttsSpeed by remember(settings.ttsSpeed) { mutableStateOf(settings.ttsSpeed.coerceIn(0.85f, 1.2f)) }
    var ttsBaseUrl by remember(settings.ttsBaseUrl) { mutableStateOf(settings.ttsBaseUrl) }
    var ttsApiKey by remember(settings.ttsApiKey) { mutableStateOf(settings.ttsApiKey) }
    var ttsModel by remember(settings.ttsModel) { mutableStateOf(settings.ttsModel) }
    var ttsVoice by remember(settings.ttsVoice) { mutableStateOf(settings.ttsVoice) }
    var searchProviderUrl by remember(settings.searchProviderUrl) { mutableStateOf(settings.searchProviderUrl) }
    var searchApiKey by remember(settings.searchApiKey) { mutableStateOf(settings.searchApiKey) }
    var showSearchKey by remember { mutableStateOf(false) }

    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotify(if (granted) "Notification permission granted" else "Notification permission denied")
    }

    fun buildCurrentSettings(detectedOverride: String? = null): AppSettings {
        val detected = detectedOverride
            ?: if (apiBaseUrl.isNotBlank() || apiKey.isNotBlank()) {
                ProviderDetector.detectCompany(apiBaseUrl, apiKey, syncedModels)
            } else ""
        return settings.copy(
            apiBaseUrl = apiBaseUrl.trim(),
            apiKey = apiKey.trim(),
            model = model.trim().ifEmpty { AppSettings.AUTO_MODEL_ID },
            demoUrl = demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL },
            ownHandles = ownHandles.trim(),
            pricingInfo = pricingInfo.trim(),
            pauseOnLowQuota = pauseOnLowQuota,
            freeModelsOnly = freeOnly,
            detectedProvider = detected,
            replyDelaySeconds = replyDelaySeconds,
            autoQueueDelayedReply = autoQueueDelayedReply,
            imageProvider = imageProvider,
            hfToken = hfToken.trim(),
            cloudflareAccountId = cloudflareAccountId.trim(),
            cloudflareApiToken = cloudflareApiToken.trim(),
            customImageModel = customImageModel.trim(),
            useCloudMic = useCloudMic,
            useCloudTts = !useOfflineTtsFallback,
            useOfflineTtsFallback = useOfflineTtsFallback,
            ttsLanguage = ttsLanguage.ifBlank { "hi-IN" },
            ttsSpeed = ttsSpeed.coerceIn(0.85f, 1.2f),
            ttsBaseUrl = ttsBaseUrl.trim(),
            ttsApiKey = ttsApiKey.trim(),
            ttsModel = ttsModel.trim().ifEmpty { "tts-1" },
            ttsVoice = ttsVoice.trim().ifEmpty { "alloy" },
            searchProviderUrl = searchProviderUrl.trim(),
            searchApiKey = searchApiKey.trim()
        )
    }

    fun startParallelVerify(target: AppSettings, modelsToCheck: List<ModelInfo>) {
        if (modelsToCheck.isEmpty() || target.apiBaseUrl.isBlank()) return
        verifyJob?.cancel()
        val pKey = target.activeProfileKey()
        verifyJob = scope.launch {
            var checked = 0
            var workingCount = 0
            var stopped429 = false
            val batches = modelsToCheck.chunked(4)
            for (batch in batches) {
                verifyProgress = "Checking ${checked + 1}..${(checked + batch.size).coerceAtMost(modelsToCheck.size)}/${modelsToCheck.size}..."
                val results = batch.map { m ->
                    async(Dispatchers.IO) {
                        m to AiClient.verifyModelAccess(target, m.id)
                    }
                }.awaitAll()

                for ((m, probe) in results) {
                    checked++
                    if (probe.status == ModelAccessStatus.WORKING) workingCount++
                    LeadStore.updateModelAccessStatus(context, m.id, pKey, probe.status)
                    if (probe.remoteQuota != null) {
                        LeadStore.saveRemoteQuota(context, probe.remoteQuota)
                        LeadStore.recordProfileUsage(context, pKey, 0, probe.remoteQuota)
                    }
                    if (probe.httpCode == 429) {
                        stopped429 = true
                    }
                }
                if (stopped429) {
                    onNotify("Stopped early: HTTP 429 rate limit ($workingCount working found so far)")
                    break
                }
                delay(350L)
            }
            verifyProgress = ""
            verifyJob = null
            if (!stopped429) {
                onNotify("Checked all ${modelsToCheck.size} models: $workingCount working")
            }
        }
    }

    fun runSyncModelsAndQuota(target: AppSettings) {
        if (target.apiBaseUrl.isBlank()) {
            onNotify("Enter API Base URL first")
            return
        }
        isSyncing = true
        scope.launch {
            val result = AiClient.syncModelsAndQuota(target)
            isSyncing = false
            val updated = target.copy(detectedProvider = result.detectedProvider)
            onSaveSettings(updated)
            if (result.models.isNotEmpty()) {
                LeadStore.mergeModelsForProfile(context, updated.activeProfileKey(), result.models)
            }
            if (result.remoteQuota != null) {
                LeadStore.saveRemoteQuota(context, result.remoteQuota)
                LeadStore.recordProfileUsage(context, updated.activeProfileKey(), 0, result.remoteQuota)
            }
            val freeCount = result.models.count { it.isFree }
            when {
                result.error != null && result.models.isEmpty() ->
                    onNotify("Sync issue: ${result.error}")
                result.remoteQuota != null ->
                    onNotify("Synced ${result.models.size} models ($freeCount free) + live quota")
                else ->
                    onNotify("Synced ${result.models.size} models ($freeCount free) · ${result.detectedProvider}")
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = CardSurface,
            title = { Text("Import Business Profile JSON", color = ForestGreen, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    placeholder = { Text("{\"demoUrl\":\"...\",\"ownHandles\":\"...\",\"pricingInfo\":\"...\"}") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LeadStore.importBusinessProfileJson(context, importJsonText)
                            .onSuccess {
                                onNotify("Business profile imported")
                                showImportDialog = false
                                importJsonText = ""
                            }
                            .onFailure { onNotify("Invalid JSON format") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsSection.entries.forEach { section ->
                val icon = when (section) {
                    SettingsSection.AI_MODELS -> Icons.Outlined.Tune
                    SettingsSection.QUOTA -> Icons.Outlined.Speed
                    SettingsSection.BUSINESS -> Icons.Outlined.BusinessCenter
                    SettingsSection.AUTOMATION -> Icons.Outlined.NotificationsActive
                    SettingsSection.CONNECTORS -> Icons.Outlined.Link
                }
                FilterChip(
                    selected = activeSection == section,
                    onClick = { activeSection = section },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(section.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ForestGreen,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeSection) {
                SettingsSection.AI_MODELS -> {
                    if (profiles.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Saved Provider Profiles", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ForestGreen)
                                profiles.forEach { p ->
                                    val isActive = settings.activeProfileId == p.id ||
                                        (settings.apiBaseUrl == p.baseUrl && settings.apiKey == p.apiKey && p.baseUrl.isNotBlank())
                                    Surface(
                                        onClick = {
                                            apiBaseUrl = p.baseUrl
                                            apiKey = p.apiKey
                                            val switched = settings.copy(
                                                apiBaseUrl = p.baseUrl,
                                                apiKey = p.apiKey,
                                                detectedProvider = p.detectedCompany,
                                                activeProfileId = p.id
                                            )
                                            onSaveSettings(switched)
                                            LeadStore.clearRemoteQuota(context)
                                            onNotify("Switched to ${p.name}")
                                            runSyncModelsAndQuota(switched)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isActive) ForestGreenSoft else WarmIvory,
                                        border = BorderStroke(1.dp, if (isActive) ForestGreen else HairlineBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                                                Text(p.detectedCompany, fontSize = 11.sp, color = Bronze)
                                            }
                                            IconButton(
                                                onClick = {
                                                    LeadStore.deleteProfile(context, p.id)
                                                    onNotify("Profile deleted")
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete profile", tint = InkMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val detectedLabel = if (apiBaseUrl.isNotBlank() || apiKey.isNotBlank()) {
                        ProviderDetector.detectCompany(apiBaseUrl, apiKey, syncedModels)
                    } else "Custom"

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AI Provider & Models", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ForestGreen)
                                Surface(color = BronzeSoft, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = detectedLabel,
                                        color = Bronze,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = profileName,
                                onValueChange = { profileName = it },
                                label = { Text("Profile Name (optional)") },
                                placeholder = { Text("e.g. Primary OpenRouter") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppSettings.PROVIDER_PRESETS.forEach { preset ->
                                    val selected = preset.baseUrl.isNotEmpty() && apiBaseUrl.trim().trimEnd('/').equals(preset.baseUrl.trimEnd('/'), ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (preset.baseUrl.isNotEmpty()) {
                                                val match = profiles.firstOrNull {
                                                    it.baseUrl.trim().trimEnd('/').equals(preset.baseUrl.trimEnd('/'), ignoreCase = true)
                                                }
                                                apiBaseUrl = preset.baseUrl
                                                apiKey = match?.apiKey ?: ""
                                                profileName = match?.name ?: preset.name
                                                if (match != null) {
                                                    val switched = settings.copy(
                                                        apiBaseUrl = match.baseUrl,
                                                        apiKey = match.apiKey,
                                                        detectedProvider = match.detectedCompany,
                                                        activeProfileId = match.id
                                                    )
                                                    onSaveSettings(switched)
                                                    LeadStore.clearRemoteQuota(context)
                                                }
                                            } else {
                                                apiBaseUrl = ""
                                                apiKey = ""
                                                profileName = ""
                                            }
                                        },
                                        label = { Text(preset.name, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = apiBaseUrl,
                                onValueChange = { apiBaseUrl = it },
                                label = { Text("API Base URL") },
                                placeholder = { Text("https://inference.dahl.global/v1") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                label = { Text("API Key (${detectedLabel})") },
                                placeholder = { Text("Entered at runtime (saved per provider)") },
                                singleLine = true,
                                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (apiKey.isNotEmpty()) {
                                            IconButton(
                                                onClick = { apiKey = "" },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Clear key", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        TextButton(onClick = { showKey = !showKey }) {
                                            Text(if (showKey) "Hide" else "Show", fontSize = 12.sp)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = model,
                                onValueChange = { model = it },
                                label = { Text("Active Model ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val cleanUrl = apiBaseUrl.trim()
                                        val cleanKey = apiKey.trim()
                                        var nextSettings = buildCurrentSettings(detectedLabel)
                                        if (cleanUrl.isNotEmpty()) {
                                            val existing = profiles.firstOrNull {
                                                it.baseUrl.trim().trimEnd('/').equals(cleanUrl.trimEnd('/'), ignoreCase = true)
                                            }
                                            val saved = LeadStore.upsertProfile(
                                                context,
                                                ProviderProfile(
                                                    id = existing?.id ?: "",
                                                    name = profileName.trim().ifEmpty { existing?.name ?: detectedLabel },
                                                    baseUrl = cleanUrl,
                                                    apiKey = cleanKey,
                                                    detectedCompany = detectedLabel
                                                )
                                            )
                                            nextSettings = nextSettings.copy(activeProfileId = saved.id)
                                        }
                                        onSaveSettings(nextSettings)
                                        onNotify(if (cleanKey.isEmpty()) "Saved ($detectedLabel — key cleared)" else "Saved for $detectedLabel")
                                        runSyncModelsAndQuota(nextSettings)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                                ) {
                                    Text("Save & Sync")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val saved = LeadStore.upsertProfile(
                                            context,
                                            ProviderProfile(
                                                id = "",
                                                name = profileName.trim().ifEmpty { detectedLabel },
                                                baseUrl = apiBaseUrl.trim(),
                                                apiKey = apiKey.trim(),
                                                detectedCompany = detectedLabel
                                            )
                                        )
                                        onSaveSettings(buildCurrentSettings(detectedLabel).copy(activeProfileId = saved.id))
                                        profileName = ""
                                        onNotify("Saved profile: ${saved.name}")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Bronze)
                                ) {
                                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save profile", modifier = Modifier.size(18.dp))
                                }
                            }

                            OutlinedButton(
                                onClick = { runSyncModelsAndQuota(buildCurrentSettings(detectedLabel)) },
                                enabled = !isSyncing,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ForestGreen)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Syncing...")
                                } else {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sync Models & Quota")
                                }
                            }
                        }
                    }

                    val currentKey = buildCurrentSettings(detectedLabel).activeProfileKey()
                    val activeRootUrl = apiBaseUrl.trim().trimEnd('/').lowercase(Locale.US)
                    val activeKeyModels = syncedModels
                        .filter {
                            it.profileKey.isBlank() ||
                                it.profileKey == currentKey ||
                                (activeRootUrl.isNotEmpty() && it.profileKey.trimEnd('/').equals(activeRootUrl, ignoreCase = true))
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
                    if (activeKeyModels.isNotEmpty()) {
                        val workingTotal = activeKeyModels.count { it.accessStatus == ModelAccessStatus.WORKING }
                        val visibleModels = if (freeOnly) {
                            activeKeyModels.filter { it.accessStatus == ModelAccessStatus.WORKING }
                        } else {
                            activeKeyModels
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("$detectedLabel Models (${visibleModels.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ForestGreen)
                                        Text("Verified working on this key: $workingTotal", fontSize = 11.sp, color = InkMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Working Only", fontSize = 11.sp, color = InkMuted)
                                        Spacer(Modifier.width(6.dp))
                                        Switch(
                                            checked = freeOnly,
                                            onCheckedChange = {
                                                freeOnly = it
                                                onSaveSettings(buildCurrentSettings(detectedLabel).copy(freeModelsOnly = it))
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ForestGreen)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (verifyJob != null) {
                                                verifyJob?.cancel()
                                                verifyJob = null
                                                verifyProgress = ""
                                                onNotify("Verification cancelled")
                                                return@OutlinedButton
                                            }
                                            val target = buildCurrentSettings(detectedLabel)
                                            if (target.apiBaseUrl.isBlank()) {
                                                onNotify("Enter API Base URL first")
                                                return@OutlinedButton
                                            }
                                            startParallelVerify(target, activeKeyModels)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Bronze)
                                    ) {
                                        Text(
                                            text = if (verifyJob != null) "Cancel ($verifyProgress)" else "Verify Key Access",
                                            fontSize = 12.sp,
                                            color = InkDark
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            model = AppSettings.AUTO_MODEL_ID
                                            onSaveSettings(buildCurrentSettings(detectedLabel).copy(model = AppSettings.AUTO_MODEL_ID))
                                            onNotify("Switched to Auto (Smart)")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, ForestGreen)
                                    ) {
                                        Text("Auto", fontSize = 12.sp, color = ForestGreen)
                                    }
                                }

                                if (visibleModels.isEmpty()) {
                                    Text(
                                        text = "No verified working models on this key yet. Turn off 'Working Only' and tap 'Verify Key Access'.",
                                        fontSize = 12.sp,
                                        color = InkMuted,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }

                                val workingModels = visibleModels.filter { it.accessStatus == ModelAccessStatus.WORKING }
                                val paidOrErrorModels = visibleModels.filter {
                                    it.accessStatus == ModelAccessStatus.CREDITS_REQUIRED ||
                                        it.accessStatus == ModelAccessStatus.RATE_LIMITED ||
                                        it.accessStatus == ModelAccessStatus.NO_ACCESS ||
                                        it.accessStatus == ModelAccessStatus.ERROR
                                }
                                val uncheckedModels = visibleModels.filter { it.accessStatus == ModelAccessStatus.UNKNOWN }

                                @Composable
                                fun ModelRowItem(m: ModelInfo) {
                                    val selected = m.id == model
                                    Surface(
                                        onClick = {
                                            model = m.id
                                            onSaveSettings(buildCurrentSettings(detectedLabel).copy(model = m.id))
                                            onNotify("Selected ${m.id.substringAfterLast("/")}")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) ForestGreenSoft else WarmIvory,
                                        border = BorderStroke(1.dp, if (selected) ForestGreen else HairlineBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(m.id, fontSize = 12.sp, color = InkDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Spacer(Modifier.width(6.dp))
                                            val (bg, fg, labelText) = when (m.accessStatus) {
                                                ModelAccessStatus.WORKING -> Triple(SuccessGreenSoft, SuccessGreen, "200 OK")
                                                ModelAccessStatus.CREDITS_REQUIRED -> Triple(BronzeSoft, Bronze, "Paid / 402")
                                                ModelAccessStatus.RATE_LIMITED -> Triple(Color(0xFFFFF3E0), Color(0xFFE65100), "429 Wait")
                                                ModelAccessStatus.NO_ACCESS -> Triple(Color(0xFFFBE9E7), ErrorRed, "No Access")
                                                ModelAccessStatus.ERROR -> Triple(Color(0xFFFBE9E7), ErrorRed, "Error")
                                                ModelAccessStatus.UNKNOWN -> Triple(SoftSand, InkMuted, "Unchecked")
                                            }
                                            Surface(color = bg, shape = RoundedCornerShape(4.dp)) {
                                                Text(labelText, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                }

                                if (workingModels.isNotEmpty()) {
                                    Text("Working / Free (200 OK) · ${workingModels.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                                    workingModels.take(15).forEach { ModelRowItem(it) }
                                }
                                if (paidOrErrorModels.isNotEmpty()) {
                                    HorizontalDivider(color = BronzeDividerColor)
                                    Text("Paid / Quota / Unavailable · ${paidOrErrorModels.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Bronze)
                                    paidOrErrorModels.take(15).forEach { ModelRowItem(it) }
                                }
                                if (uncheckedModels.isNotEmpty()) {
                                    HorizontalDivider(color = HairlineBorder)
                                    Text("Unchecked · ${uncheckedModels.size}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = InkMuted)
                                    uncheckedModels.take(15).forEach { ModelRowItem(it) }
                                }
                            }
                        }
                    }

                    // Multi-Provider Free Image Generator Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, BronzeDividerColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Image Generator Provider",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = ForestGreen
                                )
                                Surface(color = SuccessGreenSoft, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "FLUX HD",
                                        color = SuccessGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppSettings.IMAGE_PROVIDERS.forEach { (id, label) ->
                                    FilterChip(
                                        selected = imageProvider == id,
                                        onClick = {
                                            imageProvider = id
                                            onSaveSettings(buildCurrentSettings().copy(imageProvider = id))
                                        },
                                        label = { Text(label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            when (imageProvider) {
                                AppSettings.IMAGE_PROVIDER_HF -> {
                                    Text(
                                        text = "Recommended free FLUX.1-schnell via Hugging Face Inference Router (watermark-free).",
                                        fontSize = 12.sp,
                                        color = InkMuted
                                    )
                                    OutlinedTextField(
                                        value = hfToken,
                                        onValueChange = { hfToken = it },
                                        label = { Text("Hugging Face Token") },
                                        placeholder = { Text("Entered at runtime (stored locally)") },
                                        singleLine = true,
                                        visualTransformation = if (showHfToken) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            TextButton(onClick = { showHfToken = !showHfToken }) {
                                                Text(if (showHfToken) "Hide" else "Show", fontSize = 12.sp)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                AppSettings.IMAGE_PROVIDER_CLOUDFLARE -> {
                                    Text(
                                        text = "Free daily FLUX.1-schnell via Cloudflare Workers AI.",
                                        fontSize = 12.sp,
                                        color = InkMuted
                                    )
                                    OutlinedTextField(
                                        value = cloudflareAccountId,
                                        onValueChange = { cloudflareAccountId = it },
                                        label = { Text("Cloudflare Account ID") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = cloudflareApiToken,
                                        onValueChange = { cloudflareApiToken = it },
                                        label = { Text("Cloudflare API Token") },
                                        singleLine = true,
                                        visualTransformation = if (showCfToken) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            TextButton(onClick = { showCfToken = !showCfToken }) {
                                                Text(if (showCfToken) "Hide" else "Show", fontSize = 12.sp)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                else -> {
                                    Text(
                                        text = "Reuses your API Base URL & Key above to call POST <baseUrl>/images/generations.",
                                        fontSize = 12.sp,
                                        color = InkMuted
                                    )
                                    OutlinedTextField(
                                        value = customImageModel,
                                        onValueChange = { customImageModel = it },
                                        label = { Text("Image Model Name (optional)") },
                                        placeholder = { Text("e.g. flux-1-schnell or dall-e-3") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onSaveSettings(buildCurrentSettings())
                                    onNotify("Image generator settings saved")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) {
                                Text("Save Image Provider Settings")
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Voice & Mic (Cloud Hindi Voice Default)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ForestGreen)
                            Text(
                                text = "Cloud Hindi Voice is default for natural playback (cached per message). On-device Android SpeechRecognizer is default for Mic.",
                                fontSize = 11.sp,
                                color = InkMuted
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppSettings.TTS_LANGUAGES.forEach { (tag, label) ->
                                    FilterChip(
                                        selected = ttsLanguage == tag,
                                        onClick = {
                                            ttsLanguage = tag
                                            onSaveSettings(buildCurrentSettings().copy(ttsLanguage = tag))
                                        },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Speed:", fontSize = 12.sp, color = InkDark)
                                listOf(0.85f, 1.0f, 1.15f, 1.2f).forEach { spd ->
                                    val selected = kotlin.math.abs(ttsSpeed - spd) < 0.03f
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            ttsSpeed = spd
                                            onSaveSettings(buildCurrentSettings().copy(ttsSpeed = spd))
                                        },
                                        label = { Text("${spd}x", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Bronze,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = ttsModel,
                                    onValueChange = { ttsModel = it },
                                    label = { Text("Cloud TTS Model") },
                                    placeholder = { Text("playai-tts or tts-1") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = ttsVoice,
                                    onValueChange = { ttsVoice = it },
                                    label = { Text("Voice") },
                                    placeholder = { Text("Fritz-PlayAI") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = ttsModel.equals("playai-tts", ignoreCase = true),
                                    onClick = {
                                        ttsModel = "playai-tts"
                                        ttsVoice = "Fritz-PlayAI"
                                        onSaveSettings(buildCurrentSettings().copy(ttsModel = "playai-tts", ttsVoice = "Fritz-PlayAI"))
                                    },
                                    label = { Text("Groq (playai-tts)", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestGreen,
                                        selectedLabelColor = Color.White
                                    )
                                )
                                FilterChip(
                                    selected = ttsModel.equals("tts-1", ignoreCase = true),
                                    onClick = {
                                        ttsModel = "tts-1"
                                        ttsVoice = "alloy"
                                        onSaveSettings(buildCurrentSettings().copy(ttsModel = "tts-1", ttsVoice = "alloy"))
                                    },
                                    label = { Text("OpenAI (tts-1)", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Bronze,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            OutlinedTextField(
                                value = ttsBaseUrl,
                                onValueChange = { ttsBaseUrl = it },
                                label = { Text("Cloud TTS Base URL (optional)") },
                                placeholder = { Text("Blank = uses active/saved provider") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = ttsApiKey,
                                onValueChange = { ttsApiKey = it },
                                label = { Text("Cloud TTS API Key (optional)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Offline Fallback (Android TTS)", fontSize = 12.sp, color = InkDark, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = useOfflineTtsFallback,
                                    onCheckedChange = { checked ->
                                        useOfflineTtsFallback = checked
                                        onSaveSettings(buildCurrentSettings().copy(useOfflineTtsFallback = checked, useCloudTts = !checked))
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ForestGreen)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Optional Cloud Mic (Whisper)", fontSize = 12.sp, color = InkDark, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = useCloudMic,
                                    onCheckedChange = { checked ->
                                        useCloudMic = checked
                                        onSaveSettings(buildCurrentSettings().copy(useCloudMic = checked))
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ForestGreen)
                                )
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Web Search API (Deep Research)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ForestGreen)
                            Text(
                                text = "Optional JSON search endpoint (SearXNG / Serper / Tavily / Brave). Leave blank for honest best-effort fallback.",
                                fontSize = 11.sp,
                                color = InkMuted
                            )
                            OutlinedTextField(
                                value = searchProviderUrl,
                                onValueChange = { searchProviderUrl = it },
                                label = { Text("Search Provider URL") },
                                placeholder = { Text("https://api.tavily.com/search") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = searchApiKey,
                                onValueChange = { searchApiKey = it },
                                label = { Text("Search API Key (optional)") },
                                singleLine = true,
                                visualTransformation = if (showSearchKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = { showSearchKey = !showSearchKey }) {
                                        Text(if (showSearchKey) "Hide" else "Show", fontSize = 12.sp)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveSettings(buildCurrentSettings())
                                    onNotify("Search & voice settings saved")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) {
                                Text("Save Voice & Search Settings")
                            }
                        }
                    }
                }

                SettingsSection.QUOTA -> {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, if (quota.isLowQuota) ErrorRed else Bronze)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Quota Manager", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ForestGreen)
                                if (remoteQuota?.isAutoDetected == true) {
                                    Surface(color = SuccessGreenSoft, shape = RoundedCornerShape(999.dp)) {
                                        Text("Auto-Detected", color = SuccessGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(color = BronzeSoft, shape = RoundedCornerShape(999.dp)) {
                                            Text("Local", color = Bronze, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                        }
                                        Text(
                                            text = "${QuotaStats.formatCompact(quota.remainingTokens)} left",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (quota.isLowQuota) ErrorRed else Bronze
                                        )
                                    }
                                }
                            }

                            if (remoteQuota?.isAutoDetected == true) {
                                Surface(color = ForestGreenSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Server-Side Key Quota (${remoteQuota.source})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ForestGreen)
                                        Text("Synced from server — includes usage across other apps & reinstalls.", fontSize = 10.sp, color = InkMuted)
                                        if (remoteQuota.balanceLabel.isNotBlank()) {
                                            Text("Balance / Usage: ${remoteQuota.balanceLabel}", fontSize = 12.sp, color = InkDark)
                                        }
                                        if (remoteQuota.remainingTokens != null) {
                                            val limitStr = remoteQuota.limitTokens?.let { " / ${QuotaStats.formatCompact(it)}" }.orEmpty()
                                            Text("Tokens remaining: ${QuotaStats.formatCompact(remoteQuota.remainingTokens)}$limitStr", fontSize = 12.sp, color = InkDark)
                                        }
                                        if (remoteQuota.remainingRequests != null) {
                                            val reqLimitStr = remoteQuota.limitRequests?.let { " / $it" }.orEmpty()
                                            Text("Requests remaining: ${remoteQuota.remainingRequests}$reqLimitStr", fontSize = 12.sp, color = InkDark)
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Local only (this provider does not expose global key usage headers or /auth/key).",
                                    fontSize = 11.sp,
                                    color = InkMuted
                                )
                            }

                            LinearProgressIndicator(
                                progress = { quota.usedFraction },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                                color = if (quota.isLowQuota) ErrorRed else ForestGreen,
                                trackColor = SoftSand
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Local: ${QuotaStats.formatCompact(quota.usedTokens)} / ${QuotaStats.formatCompact(quota.totalQuota)}", fontSize = 12.sp, color = InkDark)
                                Text("Today: ${QuotaStats.formatCompact(quota.todayUsedTokens)} (${quota.totalRequests} req)", fontSize = 12.sp, color = InkMuted)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = totalQuotaInput,
                                    onValueChange = { totalQuotaInput = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Total Quota (tokens)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val parsed = totalQuotaInput.toLongOrNull()
                                        if (parsed == null || parsed < 1_000L) onNotify("Enter a valid quota (>= 1000)")
                                        else {
                                            LeadStore.updateTotalQuota(context, parsed)
                                            onNotify("Total quota updated")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                    shape = RoundedCornerShape(8.dp)
                                ) { Text("Set") }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val target = buildCurrentSettings()
                                        if (target.apiBaseUrl.isBlank()) {
                                            onNotify("Configure API Base URL first")
                                            return@OutlinedButton
                                        }
                                        isRefreshingQuota = true
                                        scope.launch {
                                            val live = AiClient.refreshRemoteQuotaOnly(target)
                                            isRefreshingQuota = false
                                            if (live != null) {
                                                LeadStore.saveRemoteQuota(context, live)
                                                onNotify("Live quota refreshed")
                                            } else {
                                                onNotify("No live quota headers returned; using local tracker")
                                            }
                                        }
                                    },
                                    enabled = !isRefreshingQuota,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, ForestGreen)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isRefreshingQuota) "Checking..." else "Refresh Quota", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        LeadStore.resetQuotaUsage(context)
                                        onNotify("Local quota usage reset")
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Bronze)
                                ) { Text("Reset", fontSize = 12.sp, color = InkDark) }
                            }

                            HorizontalDivider(color = BronzeDividerColor)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Pause Auto-AI < 5%", fontSize = 13.sp, color = InkDark, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = pauseOnLowQuota,
                                    onCheckedChange = { checked ->
                                        pauseOnLowQuota = checked
                                        onSaveSettings(buildCurrentSettings().copy(pauseOnLowQuota = checked))
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ForestGreen)
                                )
                            }
                        }
                    }
                }

                SettingsSection.BUSINESS -> {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Business Profile", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ForestGreen)
                            OutlinedTextField(value = demoUrl, onValueChange = { demoUrl = it }, label = { Text("Demo URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(
                                value = ownHandles,
                                onValueChange = { ownHandles = it },
                                label = { Text("My Own Account Names / Handles") },
                                placeholder = { Text("Comma-separated (prevents AI from using your own name)") },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pricingInfo,
                                onValueChange = { pricingInfo = it },
                                label = { Text("My Pricing & Offer Info") },
                                placeholder = { Text("Website price, admin panel add-on, delivery time, hosting note...") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveSettings(buildCurrentSettings())
                                    onNotify("Business profile saved")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) { Text("Save Business Profile") }

                            HorizontalDivider(color = BronzeDividerColor)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val json = LeadStore.exportBusinessProfileJson(context)
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Business Profile JSON", json))
                                        onNotify("Exported Business Profile JSON (no API keys)")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Bronze)
                                ) {
                                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export JSON", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { showImportDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ForestGreen)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import JSON", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                SettingsSection.CONNECTORS -> {
                    val connectors by LeadStore.connectorsFlow.collectAsState()
                    var cName by remember { mutableStateOf("GitHub (Self-Code)") }
                    var cKind by remember { mutableStateOf("github") }
                    var cRepo by remember { mutableStateOf("") }
                    var cUrl by remember { mutableStateOf("") }
                    var cToken by remember { mutableStateOf("") }
                    var testingId by remember { mutableStateOf("") }

                    LaunchedEffect(Unit) { LeadStore.refreshConnectors(context) }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Add Plugin Connector", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ForestGreen)
                            Text("Connect GitHub (to read/commit code & trigger CI APK builds), Google Drive, or custom webhooks. Tokens stay local.", fontSize = 11.sp, color = InkMuted)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("github" to "GitHub", "gdrive" to "Google Drive", "webhook" to "Webhook / REST").forEach { (k, label) ->
                                    FilterChip(
                                        selected = cKind == k,
                                        onClick = {
                                            cKind = k
                                            if (cName.isBlank() || cName.startsWith("GitHub") || cName.startsWith("Google") || cName.startsWith("Webhook")) {
                                                cName = if (k == "github") "GitHub (Self-Code)" else label
                                            }
                                        },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForestGreen, selectedLabelColor = Color.White)
                                    )
                                }
                            }
                            OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Connector Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            if (cKind == "github") {
                                OutlinedTextField(value = cRepo, onValueChange = { cRepo = it }, label = { Text("Repository (owner/repo)") }, placeholder = { Text("username/LeadCloser") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            } else {
                                OutlinedTextField(value = cUrl, onValueChange = { cUrl = it }, label = { Text("Endpoint URL") }, placeholder = { Text("https://...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            OutlinedTextField(
                                value = cToken,
                                onValueChange = { cToken = it },
                                label = { Text("Token / API Key (optional)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    LeadStore.upsertConnector(
                                        context,
                                        PluginConnector(
                                            id = "",
                                            name = cName.trim().ifBlank { cKind },
                                            kind = cKind,
                                            endpointUrl = cUrl.trim(),
                                            repoOrResource = cRepo.trim(),
                                            token = cToken.trim(),
                                            enabled = true
                                        )
                                    )
                                    cRepo = ""
                                    cUrl = ""
                                    cToken = ""
                                    onNotify("Connector saved")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Connector") }
                        }
                    }

                    connectors.forEach { conn ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            border = BorderStroke(1.dp, BronzeDividerColor)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(conn.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                                        Text(
                                            text = "${conn.kind.uppercase()} · ${conn.repoOrResource.ifBlank { conn.endpointUrl }}",
                                            fontSize = 10.sp,
                                            color = InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { LeadStore.deleteConnector(context, conn.id); onNotify("Connector removed") }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            testingId = conn.id
                                            scope.launch {
                                                val res = PluginConnectorClient.testConnection(conn)
                                                testingId = ""
                                                onNotify(res.getOrElse { "Failed: ${it.message?.take(40)}" })
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) { Text(if (testingId == conn.id) "Testing..." else "Test", fontSize = 11.sp) }
                                    if (conn.kind == "github") {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    val res = PluginConnectorClient.githubTriggerWorkflow(conn)
                                                    onNotify(res.getOrElse { "CI Error: ${it.message?.take(40)}" })
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) { Text("Build APK", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.AUTOMATION -> {
                    val debugLogs by DebugLogStore.logsFlow.collectAsState()
                    var personalBlocklist by remember(settings.personalBlocklist) { mutableStateOf(settings.personalBlocklist) }
                    var clientKeywords by remember(settings.clientKeywords) { mutableStateOf(settings.clientKeywords) }
                    var groupWhitelist by remember(settings.groupWhitelist) { mutableStateOf(settings.groupWhitelist) }
                    var confirmBeforeSend by remember(settings.confirmBeforeSend) { mutableStateOf(settings.confirmBeforeSend) }
                    var includeKeysInBackup by remember { mutableStateOf(false) }
                    var showBackupImport by remember { mutableStateOf(false) }
                    var backupImportText by remember { mutableStateOf("") }

                    LaunchedEffect(Unit) { DebugLogStore.refresh(context) }

                    if (showBackupImport) {
                        AlertDialog(
                            onDismissRequest = { showBackupImport = false },
                            containerColor = CardSurface,
                            title = { Text("Import Backup JSON", color = ForestGreen, fontWeight = FontWeight.Bold) },
                            text = {
                                OutlinedTextField(
                                    value = backupImportText,
                                    onValueChange = { backupImportText = it },
                                    minLines = 4,
                                    maxLines = 8,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        LeadStore.importFullBackupJson(context, backupImportText)
                                            .onSuccess { msg ->
                                                onNotify(msg)
                                                showBackupImport = false
                                                backupImportText = ""
                                            }
                                            .onFailure { onNotify("Invalid backup JSON") }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                                ) { Text("Restore") }
                            },
                            dismissButton = {
                                TextButton(onClick = { showBackupImport = false }) { Text("Cancel") }
                            }
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Client-Only Auto-Reply Guard", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ForestGreen)
                            Text("Strictly ignores group chats and personal contacts. Only triggers for saved Leads or client keywords.", fontSize = 11.sp, color = InkMuted)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Confirm before sending", fontSize = 13.sp, color = InkDark)
                                Switch(
                                    checked = confirmBeforeSend,
                                    onCheckedChange = { checked ->
                                        confirmBeforeSend = checked
                                        onSaveSettings(buildCurrentSettings().copy(confirmBeforeSend = checked))
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ForestGreen)
                                )
                            }
                            OutlinedTextField(
                                value = personalBlocklist,
                                onValueChange = { personalBlocklist = it },
                                label = { Text("Personal Blocklist (comma-separated)") },
                                placeholder = { Text("Family/friend names or numbers") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = clientKeywords,
                                onValueChange = { clientKeywords = it },
                                label = { Text("Client Keywords (blank = defaults)") },
                                placeholder = { Text("price, rate, demo, website, order...") },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = groupWhitelist,
                                onValueChange = { groupWhitelist = it },
                                label = { Text("Group Whitelist (optional, comma-separated)") },
                                placeholder = { Text("Leave blank to block all groups") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveSettings(
                                        buildCurrentSettings().copy(
                                            personalBlocklist = personalBlocklist.trim(),
                                            clientKeywords = clientKeywords.trim(),
                                            groupWhitelist = groupWhitelist.trim(),
                                            confirmBeforeSend = confirmBeforeSend
                                        )
                                    )
                                    onNotify("Client guard rules saved")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Guard Rules") }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Backup & Restore", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ForestGreen)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = includeKeysInBackup,
                                    onCheckedChange = { includeKeysInBackup = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Bronze)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Include API Keys (OFF by default)", fontSize = 12.sp, color = InkDark)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val json = LeadStore.exportFullBackupJson(context, includeKeysInBackup)
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(share, "Export LeadCloser Backup")) }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Export JSON", fontSize = 12.sp) }
                                OutlinedButton(
                                    onClick = { showBackupImport = true },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Import JSON", fontSize = 12.sp) }
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Last Error / API Log (${debugLogs.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ForestGreen)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("Debug Log", debugLogs.joinToString("\n")))
                                        onNotify("Copied debug log")
                                    }) { Text("Copy", fontSize = 11.sp) }
                                    TextButton(onClick = {
                                        DebugLogStore.clear(context)
                                        onNotify("Log cleared")
                                    }) { Text("Clear", fontSize = 11.sp, color = ErrorRed) }
                                }
                            }
                            if (debugLogs.isEmpty()) {
                                Text("No recent errors logged.", fontSize = 11.sp, color = InkMuted)
                            } else {
                                debugLogs.take(8).forEach { line ->
                                    Text(line, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = InkDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    // Direct Reply Delay Timer Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, BronzeDividerColor)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Direct Reply & Delay Timer", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ForestGreen)
                            Text("Reply Delay", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppSettings.REPLY_DELAY_OPTIONS.forEach { sec ->
                                    FilterChip(
                                        selected = replyDelaySeconds == sec,
                                        onClick = {
                                            replyDelaySeconds = sec
                                            onSaveSettings(buildCurrentSettings().copy(replyDelaySeconds = sec))
                                            onNotify("Reply delay: ${AppSettings.formatDelayLabel(sec)}")
                                        },
                                        label = { Text(AppSettings.formatDelayLabel(sec), fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto-Queue Delayed Reply", fontSize = 13.sp, color = InkDark)
                                    Text("Queues first AI reply when RemoteInput is active (off by default).", fontSize = 11.sp, color = InkMuted)
                                }
                                Switch(
                                    checked = autoQueueDelayedReply,
                                    onCheckedChange = { checked ->
                                        autoQueueDelayedReply = checked
                                        onSaveSettings(buildCurrentSettings().copy(autoQueueDelayedReply = checked))
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ForestGreen)
                                )
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Listener & Background Health", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ForestGreen)
                                Surface(
                                    color = if (isListenerActive) SuccessGreenSoft else Color(0xFFFBE9E7),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (isListenerActive) SuccessGreen else ErrorRed))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isListenerActive) "Connected" else "Not Connected",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isListenerActive) SuccessGreen else ErrorRed
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val alreadyGranted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (alreadyGranted) onNotify("Notification permission already granted")
                                        else notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onNotify("Not required below Android 13")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ForestGreen)
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Grant Notification Permission")
                            }

                            Button(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                        .onFailure { onNotify("Unable to open Notification Listener settings") }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) { Text("Open Notification Listener Settings") }

                            OutlinedButton(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                                        .onFailure { onNotify("Unable to open Battery Optimization settings") }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Bronze),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = InkDark)
                            ) {
                                Icon(Icons.Outlined.BatterySaver, contentDescription = null, tint = Bronze, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Keep Running (Battery Settings)")
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, Bronze)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Instant Pipeline Test", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkDark)
                            Text(
                                "Sends \"Bhai website ka price kya hai?\" through your configured AI endpoint, tracks tokens, and fires a local alert if classified as a lead.",
                                fontSize = 13.sp,
                                color = InkMuted
                            )
                            Button(
                                onClick = {
                                    val updated = buildCurrentSettings()
                                    onSaveSettings(updated)
                                    isTesting = true
                                    scope.launch {
                                        val outcome = LeadPipeline.processIncomingMessage(
                                            context = context,
                                            packageName = SupportedPlatforms.WHATSAPP,
                                            sender = "Sample Client",
                                            text = "Bhai website ka price kya hai?",
                                            bypassDedupe = true,
                                            bypassQuotaPause = true
                                        )
                                        isTesting = false
                                        when (outcome) {
                                            is PipelineOutcome.LeadSaved -> {
                                                onNotify("Sample lead saved (${outcome.tokensUsed} tokens)")
                                                onSampleLeadSaved()
                                            }
                                            is PipelineOutcome.NotALead -> onNotify("Not a lead: ${outcome.reason}")
                                            is PipelineOutcome.SkippedDuplicate -> onNotify(outcome.reason)
                                            is PipelineOutcome.PausedLowQuota -> onNotify(outcome.reason)
                                            is PipelineOutcome.Error -> onNotify("Error: ${outcome.message}")
                                        }
                                    }
                                },
                                enabled = !isTesting,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Bronze)
                            ) {
                                if (isTesting) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Testing...")
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Test Sample Lead")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PlatformBadge(platform: String) {
    Surface(color = ForestGreenSoft, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = platform,
            color = ForestGreen,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun StatusBadge(status: LeadStatus) {
    Surface(color = BronzeSoft, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = status.label,
            color = InkDark,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestGreen)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
            }
        }
    }
}

