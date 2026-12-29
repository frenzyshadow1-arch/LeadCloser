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
import com.leadcloser.app.CloudMicRecorder
import com.leadcloser.app.DemoAsset
import com.leadcloser.app.DemoHtmlTools
import com.leadcloser.app.FollowUpReminderReceiver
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
    AUTOMATION("Automation & Test")
}

private val BronzeDividerColor = Bronze.copy(alpha = 0.25f)
private val SuccessGreen = Color(0xFF2E7D32)
private val SuccessGreenSoft = Color(0xFFE4F2E7)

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
    val settings by LeadStore.settingsFlow.collectAsState()
    val listenerConnected by LeadNotificationListener.isConnected.collectAsState()
    val activeReplyLeadIds by DirectReplyManager.activeLeadIdsFlow.collectAsState()
    val pendingReplies by DirectReplyManager.pendingRepliesFlow.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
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
                    current = current.copy(thinkMode = enabled)
                    settingsChanged = true
                    appliedLabels.add("Think Mode ${if (enabled) "ON" else "OFF"}")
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
        activeProfileQuota != null -> activeProfileQuota.smartPillLabel()
        remoteQuota?.balanceLabel?.isNotBlank() == true -> remoteQuota!!.balanceLabel
        remoteQuota?.remainingTokens != null -> "${QuotaStats.formatCompact(remoteQuota!!.remainingTokens!!)} left"
        remoteQuota?.remainingRequests != null -> "${remoteQuota!!.remainingRequests} rpm"
        else -> "Used: ${QuotaStats.formatCompact(quota.usedTokens)}"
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
                        showMessage("Model switched to ${modelId.substringAfterLast("/")}")
                    },
                    onToggleThinkMode = { enabled ->
                        LeadStore.saveSettings(context, settings.copy(thinkMode = enabled))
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
                        showMessage("Chat cleared")
                    },
                    onNotify = ::showMessage
                )

                AppTab.LIBRARY -> LibraryScreen(
                    assets = mediaAssets,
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
                OutlinedButton(
                    onClick = {
                        val ok = FollowUpReminderReceiver.schedule24hReminder(cardContext, lead)
                        if (ok) {
                            android.widget.Toast.makeText(
                                cardContext,
                                "Reminder set for 24h → ${lead.sender}",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ForestGreen)
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = "Remind in 24h", modifier = Modifier.size(16.dp))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatScreen(
    messages: List<ChatMessage>,
    draft: String,
    onDraftChange: (String) -> Unit,
    settings: AppSettings,
    syncedModels: List<ModelInfo>,
    onSelectModel: (String) -> Unit,
    onToggleThinkMode: (Boolean) -> Unit,
    onApplyActions: (List<AppAction>) -> Pair<List<String>, List<AppAction>>,
    onShareImage: (String) -> Unit,
    onViewLibrary: () -> Unit,
    onCopy: (String) -> Unit,
    onClear: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var isSending by remember { mutableStateOf(false) }
    var isGeneratingPhoto by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }

    val playingAudioPath by VoiceGenClient.playingPathFlow.collectAsState()
    var generatingVoiceForId by remember { mutableStateOf<String?>(null) }

    var plusMenuExpanded by remember { mutableStateOf(false) }
    var deepResearchMode by remember { mutableStateOf(false) }
    var planMode by remember { mutableStateOf(false) }
    var demoHtmlMode by remember { mutableStateOf(false) }
    var previewHtml by remember { mutableStateOf<String?>(null) }
    var isRecordingMic by remember { mutableStateOf(false) }
    var isTranscribingMic by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            CloudMicRecorder.start(context)
                .onSuccess {
                    isRecordingMic = true
                    onNotify("Recording... tap mic again to send")
                }
                .onFailure { onNotify("Mic error: ${it.message}") }
        } else {
            onNotify("Microphone permission denied")
        }
    }
    var attachedImageBase64 by remember { mutableStateOf<String?>(null) }
    var attachedImageLabel by remember { mutableStateOf("") }
    var attachedFileText by remember { mutableStateOf<String?>(null) }
    var attachedFileLabel by remember { mutableStateOf("") }

    val chatImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    runCatching {
                        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                            ?: return@runCatching null
                        val baos = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, 75, baos)
                        bmp.recycle()
                        Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    }.getOrNull()
                }
                if (encoded != null) {
                    attachedImageBase64 = encoded
                    attachedImageLabel = "Photo attached"
                    onNotify("Photo attached to chat")
                } else {
                    onNotify("Could not read selected photo")
                }
            }
        }
    }

    val chatFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val fileText = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText().take(6_000)
                        }
                    }.getOrNull()
                }
                if (!fileText.isNullOrBlank()) {
                    attachedFileText = fileText
                    attachedFileLabel = "Doc attached (${fileText.length} chars)"
                    onNotify("Document attached to chat")
                } else {
                    onNotify("Could not read text from file")
                }
            }
        }
    }

    val pickerModels = remember(syncedModels, settings.model) {
        val activeKey = settings.activeProfileKey()
        val autoItem = ModelInfo(
            id = AppSettings.AUTO_MODEL_ID,
            owner = "Smart",
            isFree = true,
            accessStatus = ModelAccessStatus.WORKING
        )
        val activeModels = syncedModels
            .filter { it.profileKey == activeKey || it.profileKey.isBlank() }
            .sortedWith(
                compareByDescending<ModelInfo> { it.accessStatus == ModelAccessStatus.WORKING }
                    .thenBy { it.id.lowercase(Locale.US) }
            )
        listOf(autoItem) + activeModels.filterNot { it.id == AppSettings.AUTO_MODEL_ID }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendMessage(overrideText: String? = null) {
        val text = (overrideText ?: draft).trim()
        if ((text.isEmpty() && attachedImageBase64 == null && attachedFileText == null) || isSending) return
        if (settings.apiBaseUrl.isBlank()) {
            onNotify("Configure API Base URL in Settings → AI & Models")
            return
        }

        val displayMsg = buildString {
            if (planMode) append("[Plan Mode] ")
            if (deepResearchMode) append("[Deep Research] ")
            if (attachedImageLabel.isNotBlank()) append("[$attachedImageLabel] ")
            if (attachedFileLabel.isNotBlank()) append("[$attachedFileLabel] ")
            append(text.ifBlank { "Analyze attached item." })
        }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            content = displayMsg
        )
        val imgB64 = attachedImageBase64
        val docText = attachedFileText
        val useDeepResearch = deepResearchMode
        val usePlanMode = planMode
        val useDemoHtmlMode = demoHtmlMode

        attachedImageBase64 = null
        attachedImageLabel = ""
        attachedFileText = null
        attachedFileLabel = ""

        LeadStore.appendChatMessage(context, userMsg)
        onDraftChange("")
        isSending = true

        val conversationSnapshot = messages + userMsg
        val activeSettings = LeadStore.loadSettings(context)
        scope.launch {
            val result = AiClient.chat(
                settings = activeSettings,
                conversation = conversationSnapshot,
                enableThinking = activeSettings.thinkMode,
                deepResearch = useDeepResearch,
                planMode = usePlanMode,
                demoHtmlMode = useDemoHtmlMode,
                attachedImageBase64 = imgB64,
                attachedFileText = docText,
                context = context
            )
            if (result.remoteQuota != null) {
                LeadStore.saveRemoteQuota(context, result.remoteQuota)
            }
            if (result.usage.totalTokens > 0) {
                LeadStore.recordTokenUsage(context, result.usage.totalTokens)
            }
            isSending = false
            if (result.error != null) {
                onNotify("Chat error: ${result.error}")
            } else {
                val (applied, photoActions) = if (result.actions.isNotEmpty()) {
                    onApplyActions(result.actions)
                } else emptyList<String>() to emptyList<AppAction>()

                LeadStore.appendChatMessage(
                    context,
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = "assistant",
                        content = result.content.ifBlank {
                            if (applied.isNotEmpty()) "Done! Action applied." else "(Empty response)"
                        },
                        totalTokens = result.usage.totalTokens,
                        appliedActions = applied,
                        usedModel = result.usedModel,
                        usedProvider = result.usedProvider
                    )
                )

                // Execute free AI photo generation tool calls automatically
                photoActions.forEach { photoAct ->
                    val imgPrompt = photoAct.prompt.ifBlank { photoAct.value }
                    val style = photoAct.style.takeIf { it in ImageGenClient.STYLES } ?: "Boutique Product"
                    val aspect = photoAct.aspect.takeIf { it in ImageGenClient.ASPECT_OPTIONS } ?: "3:4"

                    isGeneratingPhoto = true
                    val imgResult = ImageGenClient.generateFreePhoto(
                        context = context,
                        prompt = imgPrompt,
                        style = style,
                        modelId = "flux",
                        aspect = aspect,
                        category = "AI Generated"
                    )
                    isGeneratingPhoto = false

                    imgResult.onSuccess { asset ->
                        LeadStore.appendChatMessage(
                            context,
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
                        onNotify("Photo generation failed: ${err.message}")
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chat Toolbar: Model Picker + Think Mode + Clear Chat
        Surface(
            color = CardSurface,
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { modelMenuExpanded = true },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, BronzeDividerColor),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = settings.model.substringAfterLast("/").take(18),
                            fontSize = 11.sp,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Select model",
                            tint = Bronze,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = modelMenuExpanded,
                        onDismissRequest = { modelMenuExpanded = false },
                        modifier = Modifier
                            .background(CardSurface)
                            .widthIn(min = 240.dp, max = 320.dp)
                    ) {
                        pickerModels.take(40).forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = m.id,
                                            fontSize = 12.sp,
                                            color = if (m.id == settings.model) ForestGreen else InkDark,
                                            fontWeight = if (m.id == settings.model) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (m.isFree) {
                                            Surface(color = SuccessGreenSoft, shape = RoundedCornerShape(4.dp)) {
                                                Text(
                                                    text = "FREE",
                                                    color = SuccessGreen,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    modelMenuExpanded = false
                                    onSelectModel(m.id)
                                }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Think", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = InkMuted)
                    Spacer(Modifier.width(4.dp))
                    Switch(
                        checked = settings.thinkMode,
                        onCheckedChange = onToggleThinkMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ForestGreen
                        )
                    )
                }

                IconButton(
                    onClick = onClear,
                    enabled = messages.isNotEmpty(),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Clear Chat",
                        tint = if (messages.isNotEmpty()) InkMuted else HairlineBorder,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (isGeneratingPhoto) {
            Surface(
                color = BronzeSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = ForestGreen, modifier = Modifier.size(14.dp))
                    Text("Generating free photo via FLUX-Free...", fontSize = 12.sp, color = InkDark)
                }
            }
        }

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        color = ForestGreenSoft,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(26.dp))
                        }
                    }
                    Text(
                        text = "LeadCloser Sales AI",
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen,
                        fontSize = 20.sp
                    )
                    Text(
                        text = "Draft Hinglish closing replies, update settings, or ask to generate free product photos.",
                        fontSize = 13.sp,
                        color = InkMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionChip("Handle price bargain") {
                            sendMessage("Client bol raha hai price zyada hai. Polite aur confident Hinglish reply draft karo jo value justify kare.")
                        }
                        QuickActionChip("Pitch Demo + Admin") {
                            sendMessage("Short Hinglish pitch likho jisme mera demo URL aur admin panel add-on highlight ho.")
                        }
                        QuickActionChip("Follow-up politely") {
                            sendMessage("Client ne demo dekh ke reply nahi kiya. 1 polite Hinglish follow-up message draft karo.")
                        }
                        QuickActionChip("Update my pricing") {
                            onDraftChange("Mera basic price 799 aur admin panel add-on 499 kar do")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        isGeneratingVoice = generatingVoiceForId == msg.id,
                        isPlayingAudio = msg.audioPath.isNotBlank() && playingAudioPath == msg.audioPath,
                        onCopy = { onCopy(msg.content) },
                        onShareImage = { onShareImage(msg.imagePath) },
                        onViewLibrary = onViewLibrary,
                        onGenerateVoice = {
                            if (generatingVoiceForId == null) {
                                generatingVoiceForId = msg.id
                                scope.launch {
                                    VoiceGenClient.generateVoiceNote(context, msg.content, LeadStore.loadSettings(context))
                                        .onSuccess { vr ->
                                            LeadStore.attachAudioToMessage(context, msg.id, vr.filePath)
                                            onNotify("Voice ready (${vr.source})")
                                        }
                                        .onFailure { err ->
                                            onNotify("Voice failed: ${err.message}")
                                        }
                                    generatingVoiceForId = null
                                }
                            }
                        },
                        onTogglePlayAudio = {
                            VoiceGenClient.togglePlay(msg.audioPath) { err -> onNotify(err) }
                        },
                        onShareAudio = {
                            VoiceGenClient.shareAudio(context, msg.audioPath)
                                .onFailure { err -> onNotify("Share audio failed: ${err.message}") }
                        },
                        onPreviewHtml = { html -> previewHtml = html }
                    )
                }
            }
        }

        previewHtml?.let { htmlToPreview ->
            DemoPreviewDialog(
                html = htmlToPreview,
                onDismiss = { previewHtml = null },
                onAutoFix = { issueSummary ->
                    previewHtml = null
                    sendMessage("Fix these issues in the demo HTML and output the updated complete <!DOCTYPE html>:\n$issueSummary")
                },
                onNotify = onNotify
            )
        }

        // Rounded Pill Input Bar + Left '+' Upload/Mode Button + Circular Send Button
        Surface(color = WarmIvory, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (deepResearchMode || attachedImageLabel.isNotBlank() || attachedFileLabel.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (deepResearchMode) {
                            FilterChip(
                                selected = true,
                                onClick = { deepResearchMode = false },
                                leadingIcon = { Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Off", modifier = Modifier.size(14.dp)) },
                                label = { Text("Deep Research", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreenSoft,
                                    selectedLabelColor = ForestGreen
                                )
                            )
                        }
                        if (attachedImageLabel.isNotBlank()) {
                            FilterChip(
                                selected = true,
                                onClick = {
                                    attachedImageBase64 = null
                                    attachedImageLabel = ""
                                },
                                leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
                                label = { Text(attachedImageLabel, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BronzeSoft,
                                    selectedLabelColor = InkDark
                                )
                            )
                        }
                        if (attachedFileLabel.isNotBlank()) {
                            FilterChip(
                                selected = true,
                                onClick = {
                                    attachedFileText = null
                                    attachedFileLabel = ""
                                },
                                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
                                label = { Text(attachedFileLabel, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BronzeSoft,
                                    selectedLabelColor = InkDark
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            onClick = { plusMenuExpanded = true },
                            shape = CircleShape,
                            color = CardSurface,
                            border = BorderStroke(1.dp, BronzeDividerColor),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Add, contentDescription = "Upload or mode", tint = ForestGreen, modifier = Modifier.size(22.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = plusMenuExpanded,
                            onDismissRequest = { plusMenuExpanded = false },
                            modifier = Modifier.background(CardSurface)
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = ForestGreen) },
                                text = { Text("Upload Photo", fontSize = 13.sp) },
                                onClick = {
                                    plusMenuExpanded = false
                                    chatImageLauncher.launch("image/*")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null, tint = Bronze) },
                                text = { Text("Upload Text / Doc", fontSize = 13.sp) },
                                onClick = {
                                    plusMenuExpanded = false
                                    chatFileLauncher.launch("text/*")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, tint = ForestGreen) },
                                text = { Text(if (demoHtmlMode) "Turn Off Demo Website" else "Demo Website (HTML)", fontSize = 13.sp) },
                                onClick = {
                                    plusMenuExpanded = false
                                    demoHtmlMode = !demoHtmlMode
                                    onNotify(if (demoHtmlMode) "Demo Website Mode ON" else "Demo Website Mode OFF")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.BusinessCenter, contentDescription = null, tint = Bronze) },
                                text = { Text("Template: Boutique / Menu / Gym", fontSize = 12.sp) },
                                onClick = {
                                    plusMenuExpanded = false
                                    demoHtmlMode = true
                                    onDraftChange("Build a premium mobile-first Boutique Store demo website with Hero, Catalog grid, Pricing, and WhatsApp CTA button.")
                                    onNotify("Demo template loaded — edit name or tap Send")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Bronze) },
                                text = { Text(if (planMode) "Turn Off Plan Mode" else "Plan Mode (Best Effort)", fontSize = 13.sp) },
                                onClick = {
                                    plusMenuExpanded = false
                                    planMode = !planMode
                                    onNotify(if (planMode) "Plan Mode ON (Best Effort)" else "Plan Mode OFF")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Psychology, contentDescription = null, tint = ForestGreen) },
                                text = { Text(if (deepResearchMode) "Turn Off Deep Research" else "Deep Research Mode", fontSize = 13.sp) },
                                onClick = {
                                    plusMenuExpanded = false
                                    deepResearchMode = !deepResearchMode
                                    onNotify(if (deepResearchMode) "Deep Research ON" else "Deep Research OFF")
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Bronze) },
                                text = { Text("Generate Free Photo", fontSize = 13.sp) },
                                onClick = {
                                    plusMenuExpanded = false
                                    onDraftChange("Ek royal blue chanderi kurti ki boutique product photo bana do")
                                }
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    OutlinedTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        placeholder = { Text(if (deepResearchMode) "Ask for deep research..." else "Ask AI or tap + to upload...", fontSize = 14.sp) },
                        shape = RoundedCornerShape(28.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardSurface,
                            unfocusedContainerColor = CardSurface,
                            focusedBorderColor = ForestGreen,
                            unfocusedBorderColor = HairlineBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        onClick = {
                            if (isTranscribingMic) return@Surface
                            if (isRecordingMic) {
                                isRecordingMic = false
                                val file = CloudMicRecorder.stopAndGetFile()
                                if (file == null) {
                                    onNotify("Recording too short")
                                    return@Surface
                                }
                                isTranscribingMic = true
                                onNotify("Transcribing via Cloud...")
                                scope.launch {
                                    CloudMicRecorder.transcribe(context, file, LeadStore.loadSettings(context))
                                        .onSuccess { transcript ->
                                            onDraftChange(if (draft.isBlank()) transcript else "$draft $transcript")
                                            onNotify("Voice transcribed")
                                        }
                                        .onFailure { err ->
                                            onNotify("Cloud Mic failed: ${err.message}")
                                        }
                                    isTranscribingMic = false
                                }
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    CloudMicRecorder.start(context)
                                        .onSuccess {
                                            isRecordingMic = true
                                            onNotify("Recording... tap mic again to stop")
                                        }
                                        .onFailure { onNotify("Mic error: ${it.message}") }
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        shape = CircleShape,
                        color = when {
                            isRecordingMic -> ErrorRed
                            isTranscribingMic -> BronzeSoft
                            else -> CardSurface
                        },
                        border = BorderStroke(1.dp, if (isRecordingMic) ErrorRed else BronzeDividerColor),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isTranscribingMic) {
                                CircularProgressIndicator(color = ForestGreen, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(
                                    imageVector = if (isRecordingMic) Icons.Outlined.Stop else Icons.Outlined.GraphicEq,
                                    contentDescription = "Cloud Mic",
                                    tint = if (isRecordingMic) Color.White else ForestGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    val canSend = !isSending && (draft.isNotBlank() || attachedImageBase64 != null || attachedFileText != null)
                    Surface(
                        onClick = { sendMessage() },
                        enabled = canSend,
                        shape = CircleShape,
                        color = if (canSend) ForestGreen else HairlineBorder,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSending) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BronzeDividerColor),
        shadowElevation = 1.dp
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = ForestGreen,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

private fun formatBasicMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    val normalized = text
        .replace(Regex("(?m)^\\s*[-*]\\s+"), "• ")
    val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`)")
    var cursor = 0
    tokenRegex.findAll(normalized).forEach { match ->
        if (match.range.first > cursor) {
            append(normalized.substring(cursor, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(token.substring(2, token.length - 2))
                }
            }
            token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = SoftSand
                    )
                ) {
                    append(token.substring(1, token.length - 1))
                }
            }
            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < normalized.length) {
        append(normalized.substring(cursor))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(
    message: ChatMessage,
    isGeneratingVoice: Boolean,
    isPlayingAudio: Boolean,
    onCopy: () -> Unit,
    onShareImage: () -> Unit,
    onViewLibrary: () -> Unit,
    onGenerateVoice: () -> Unit,
    onTogglePlayAudio: () -> Unit,
    onShareAudio: () -> Unit,
    onPreviewHtml: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isUser = message.role == "user"
    val extractedHtml = remember(message.content, isUser) {
        if (isUser) null else DemoHtmlTools.extractHtmlFromMessage(message.content)
    }
    val auditReport = remember(extractedHtml) {
        extractedHtml?.let { DemoHtmlTools.auditHtml(it) }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isUser) ForestGreen else CardSurface,
            shadowElevation = if (isUser) 0.dp else 1.dp,
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 14.dp
            ),
            border = if (isUser) null else BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .padding(
                    start = if (isUser) 44.dp else 0.dp,
                    end = if (isUser) 0.dp else 20.dp
                )
                .widthIn(max = 330.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (extractedHtml != null && auditReport != null) {
                    val scoreBg = if (auditReport.score >= 80) SuccessGreenSoft else BronzeSoft
                    val scoreFg = if (auditReport.score >= 80) SuccessGreen else Bronze
                    Surface(
                        color = WarmIvory,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BronzeDividerColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Demo Website (.html)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ForestGreen)
                                Surface(color = scoreBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "Score ${auditReport.score}/100",
                                        color = scoreFg,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onPreviewHtml(extractedHtml) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) { Text("Preview", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            DemoHtmlTools.saveToDownloads(context, extractedHtml)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    border = BorderStroke(1.dp, Bronze),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) { Text("Save", fontSize = 11.sp, color = InkDark) }
                                OutlinedButton(
                                    onClick = { DemoHtmlTools.shareHtml(context, extractedHtml) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) { Text("Share", fontSize = 11.sp, color = InkDark) }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (message.imagePath.isNotBlank()) {
                    LocalFileImage(
                        filePath = message.imagePath,
                        contentDescription = message.content,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                }
                SelectionContainer {
                    if (isUser) {
                        Text(
                            text = message.content,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    } else {
                        Text(
                            text = remember(message.content) { formatBasicMarkdown(message.content) },
                            color = InkDark,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
                if (message.audioPath.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = ForestGreenSoft,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            IconButton(onClick = onTogglePlayAudio, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isPlayingAudio) "Stop" else "Play",
                                    tint = ForestGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (isPlayingAudio) "Playing voice..." else "Voice note ready",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = ForestGreen,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onShareAudio,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Share", fontSize = 11.sp)
                            }
                        }
                    }
                }
                if (message.imagePath.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onShareImage,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onViewLibrary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, Bronze),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("View in Library", fontSize = 12.sp, color = InkDark)
                        }
                    }
                }
            }
        }

        if (!isUser) {
            if (message.appliedActions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                ) {
                    message.appliedActions.forEach { label ->
                        Surface(
                            color = SuccessGreenSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "Applied: $label",
                                color = SuccessGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            FlowRow(
                verticalArrangement = Arrangement.Center,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp, start = 4.dp)
            ) {
                TextButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", fontSize = 11.sp)
                }
                TextButton(
                    onClick = onGenerateVoice,
                    enabled = !isGeneratingVoice,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    if (isGeneratingVoice) {
                        CircularProgressIndicator(strokeWidth = 1.5.dp, modifier = Modifier.size(12.dp))
                    } else {
                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, modifier = Modifier.size(13.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGeneratingVoice) "Making..." else "Voice", fontSize = 11.sp)
                }
                if (message.totalTokens > 0) {
                    Text(text = "${message.totalTokens} tokens", fontSize = 11.sp, color = InkMuted, modifier = Modifier.padding(top = 5.dp))
                }
                if (message.usedProvider.isNotBlank() || message.usedModel.isNotBlank()) {
                    val tag = listOfNotNull(
                        message.usedProvider.takeIf { it.isNotBlank() },
                        message.usedModel.substringAfterLast("/").take(14).takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    Text(text = tag, fontSize = 10.sp, color = Bronze, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    assets: List<MediaAsset>,
    settings: AppSettings,
    onOpenSettings: () -> Unit,
    onNotify: (String) -> Unit
) {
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
private fun LocalFileImage(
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
    onSaveSettings: (AppSettings) -> Unit,
    onNotify: (String) -> Unit,
    onSampleLeadSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSection by remember { mutableStateOf(SettingsSection.AI_MODELS) }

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

    var ttsBaseUrl by remember(settings.ttsBaseUrl) { mutableStateOf(settings.ttsBaseUrl) }
    var ttsApiKey by remember(settings.ttsApiKey) { mutableStateOf(settings.ttsApiKey) }
    var ttsModel by remember(settings.ttsModel) { mutableStateOf(settings.ttsModel) }
    var ttsVoice by remember(settings.ttsVoice) { mutableStateOf(settings.ttsVoice) }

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
            ttsBaseUrl = ttsBaseUrl.trim(),
            ttsApiKey = ttsApiKey.trim(),
            ttsModel = ttsModel.trim().ifEmpty { "tts-1" },
            ttsVoice = ttsVoice.trim().ifEmpty { "alloy" }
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
                                                apiBaseUrl = preset.baseUrl
                                                if (profileName.isBlank()) profileName = preset.name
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
                                label = { Text("API Key") },
                                placeholder = { Text("Entered at runtime (stored locally)") },
                                singleLine = true,
                                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = { showKey = !showKey }) {
                                        Text(if (showKey) "Hide" else "Show", fontSize = 12.sp)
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
                                        val updated = buildCurrentSettings(detectedLabel)
                                        onSaveSettings(updated)
                                        onNotify("AI settings saved")
                                        runSyncModelsAndQuota(updated)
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
                    val activeKeyModels = syncedModels.filter { it.profileKey == currentKey || it.profileKey.isBlank() }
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
                                    Text(
                                        text = "${QuotaStats.formatCompact(quota.remainingTokens)} left",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (quota.isLowQuota) ErrorRed else Bronze
                                    )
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

                SettingsSection.AUTOMATION -> {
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

@Composable
private fun DemoPreviewDialog(
    html: String,
    onDismiss: () -> Unit,
    onAutoFix: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audit = remember(html) { DemoHtmlTools.auditHtml(html) }

    var showCode by remember { mutableStateOf(false) }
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
                        modifier = Modifier.fillMaxWidth().height(320.dp)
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
                        modifier = Modifier.fillMaxWidth().height(320.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.allowFileAccess = false
                                    settings.domStorageEnabled = true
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
                                                val cleaned = raw?.trim('"')?.replace("\\\"", "\"")?.replace("\\\\", "\\") ?: return@evaluateJavascript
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) { Text("Save", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = {
                            DemoHtmlTools.shareHtml(context, html)
                                .onFailure { onNotify("Share failed: ${it.message}") }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) { Text("Share", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = {
                            DemoHtmlTools.openInBrowser(context, html)
                                .onFailure { onNotify("No browser app found") }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) { Text("Browser", fontSize = 11.sp) }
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
