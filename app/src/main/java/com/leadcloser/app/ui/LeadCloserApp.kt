package com.leadcloser.app.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.leadcloser.app.AiClient
import com.leadcloser.app.AppAction
import com.leadcloser.app.AppSettings
import com.leadcloser.app.ChatMessage
import com.leadcloser.app.LeadItem
import com.leadcloser.app.LeadNotificationListener
import com.leadcloser.app.LeadPipeline
import com.leadcloser.app.LeadStatus
import com.leadcloser.app.LeadStore
import com.leadcloser.app.ModelInfo
import com.leadcloser.app.PipelineOutcome
import com.leadcloser.app.ProviderDetector
import com.leadcloser.app.ProviderProfile
import com.leadcloser.app.QuotaStats
import com.leadcloser.app.RemoteQuotaSnapshot
import com.leadcloser.app.SupportedPlatforms
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class AppTab(val title: String) {
    LEADS("Leads"),
    FOLLOW_UP("Follow-up"),
    CHAT("Chat"),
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
    val chatMessages by LeadStore.chatFlow.collectAsState()
    val profiles by LeadStore.profilesFlow.collectAsState()
    val syncedModels by LeadStore.modelsFlow.collectAsState()
    val settings by LeadStore.settingsFlow.collectAsState()
    val listenerConnected by LeadNotificationListener.isConnected.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var listenerEnabled by remember { mutableStateOf(LeadNotificationListener.isPermissionEnabled(context)) }
    var chatDraft by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        LeadStore.loadSettings(context)
        LeadStore.refreshLeads(context)
        LeadStore.refreshQuota(context)
        LeadStore.refreshRemoteQuota(context)
        LeadStore.refreshChat(context)
        LeadStore.refreshProfiles(context)
        LeadStore.refreshModels(context)
        listenerEnabled = LeadNotificationListener.isPermissionEnabled(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = LeadNotificationListener.isPermissionEnabled(context)
                LeadStore.refreshQuota(context)
                LeadStore.refreshRemoteQuota(context)
                LeadStore.refreshLeads(context)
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

    fun applySmartActions(actions: List<AppAction>): List<String> {
        val appliedLabels = mutableListOf<String>()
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
            }
        }

        if (settingsChanged) {
            LeadStore.saveSettings(context, current)
        }
        return appliedLabels
    }

    val isProviderConfigured = settings.apiBaseUrl.isNotBlank()
    val providerLabel = settings.detectedProvider.ifBlank {
        if (isProviderConfigured) ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey, syncedModels)
        else "Custom"
    }
    val quotaPillText = when {
        remoteQuota?.balanceLabel?.isNotBlank() == true -> remoteQuota!!.balanceLabel
        remoteQuota?.remainingTokens != null -> "${QuotaStats.formatCompact(remoteQuota!!.remainingTokens!!)} left"
        else -> "${QuotaStats.formatCompact(quota.remainingTokens)} left"
    }
    val lowQuota = quota.isLowQuota && remoteQuota?.isAutoDetected != true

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
                        AppTab.SETTINGS -> Icons.Outlined.Settings
                    }
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title, maxLines = 1, fontSize = 11.sp) },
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
                    onCopyReply = { idx, reply -> copyText("Reply ${idx + 1}", reply) },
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
                    onCopy = { text -> copyText("AI reply", text) },
                    onClear = {
                        LeadStore.clearChat(context)
                        showMessage("Chat cleared")
                    },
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
    onCopyReply: (Int, String) -> Unit,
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
                onCopyReply = onCopyReply,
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
    onCopyReply: (Int, String) -> Unit,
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
                Text(
                    text = timeText,
                    fontSize = 11.sp,
                    color = InkMuted
                )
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
                            Text(
                                text = prev,
                                color = InkMuted,
                                fontSize = 12.sp
                            )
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
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(15.dp)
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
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
                    Icon(
                        Icons.AutoMirrored.Outlined.Chat,
                        contentDescription = null,
                        tint = Bronze,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Chat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = reply,
                            fontSize = 13.sp,
                            color = InkDark,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onCopyReply(idx, reply) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Copy ${idx + 1}", fontSize = 12.sp)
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
                Icon(
                    Icons.Outlined.Link,
                    contentDescription = null,
                    tint = Bronze,
                    modifier = Modifier.size(16.dp)
                )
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
                            Text(
                                text = lead.summary,
                                fontSize = 13.sp,
                                color = InkMuted
                            )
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
                                                Icon(
                                                    Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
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
    onApplyActions: (List<AppAction>) -> List<String>,
    onCopy: (String) -> Unit,
    onClear: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var isSending by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }

    val pickerModels = remember(syncedModels, settings.model) {
        val sorted = syncedModels.sortedWith(
            compareByDescending<ModelInfo> { it.isFree }.thenBy { it.id.lowercase(Locale.US) }
        )
        if (sorted.any { it.id == settings.model }) sorted
        else listOf(ModelInfo(id = settings.model, owner = "", isFree = false)) + sorted
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendMessage(overrideText: String? = null) {
        val text = (overrideText ?: draft).trim()
        if (text.isEmpty() || isSending) return
        if (settings.apiBaseUrl.isBlank()) {
            onNotify("Configure API Base URL in Settings → AI & Models")
            return
        }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            content = text
        )
        LeadStore.appendChatMessage(context, userMsg)
        onDraftChange("")
        isSending = true

        val conversationSnapshot = messages + userMsg
        val activeSettings = LeadStore.loadSettings(context)
        scope.launch {
            val result = AiClient.chat(
                settings = activeSettings,
                conversation = conversationSnapshot,
                enableThinking = activeSettings.thinkMode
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
                val applied = if (result.actions.isNotEmpty()) {
                    onApplyActions(result.actions)
                } else emptyList()

                LeadStore.appendChatMessage(
                    context,
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = "assistant",
                        content = result.content.ifBlank {
                            if (applied.isNotEmpty()) "Done! Settings updated." else "(Empty response)"
                        },
                        totalTokens = result.usage.totalTokens,
                        appliedActions = applied
                    )
                )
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
                                            Surface(
                                                color = SuccessGreenSoft,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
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
                    Text(
                        text = "Think",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkMuted
                    )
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
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = "LeadCloser Sales AI",
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen,
                        fontSize = 20.sp
                    )
                    Text(
                        text = "Draft Hinglish closing replies or control app settings naturally by chatting.",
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
                        onCopy = { onCopy(msg.content) }
                    )
                }
            }
        }

        // Rounded Pill Input Bar + Circular Forest Green Send Button
        Surface(
            color = WarmIvory,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text("Ask AI or change settings...", fontSize = 14.sp) },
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
                    onClick = { sendMessage() },
                    enabled = !isSending && draft.isNotBlank(),
                    shape = CircleShape,
                    color = if (!isSending && draft.isNotBlank()) ForestGreen else HairlineBorder,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSending) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(message: ChatMessage, onCopy: () -> Unit) {
    val isUser = message.role == "user"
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
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = message.content,
                color = if (isUser) Color.White else InkDark,
                fontSize = 14.sp,
                modifier = Modifier.padding(12.dp)
            )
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp, start = 4.dp)
            ) {
                TextButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", fontSize = 11.sp)
                }
                if (message.totalTokens > 0) {
                    Text(
                        text = "${message.totalTokens} tokens",
                        fontSize = 11.sp,
                        color = InkMuted
                    )
                }
            }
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
    var totalQuotaInput by remember(quota.totalQuota) { mutableStateOf(quota.totalQuota.toString()) }

    var showKey by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var isRefreshingQuota by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }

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
            model = model.trim().ifEmpty { AppSettings.DEFAULT_MODEL },
            demoUrl = demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL },
            ownHandles = ownHandles.trim(),
            pricingInfo = pricingInfo.trim(),
            pauseOnLowQuota = pauseOnLowQuota,
            freeModelsOnly = freeOnly,
            detectedProvider = detected
        )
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
                LeadStore.saveModels(context, result.models)
            }
            if (result.remoteQuota != null) {
                LeadStore.saveRemoteQuota(context, result.remoteQuota)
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
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 4 Category Filter Chips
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
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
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
                    // Provider Profiles Card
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
                                Text(
                                    text = "Saved Provider Profiles",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = ForestGreen
                                )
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
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = p.name,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = InkDark
                                                )
                                                Text(
                                                    text = p.detectedCompany,
                                                    fontSize = 11.sp,
                                                    color = Bronze
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    LeadStore.deleteProfile(context, p.id)
                                                    onNotify("Profile deleted")
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete profile",
                                                    tint = InkMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Endpoint & Sync Card
                    val detectedLabel = if (apiBaseUrl.isNotBlank() || apiKey.isNotBlank()) {
                        ProviderDetector.detectCompany(apiBaseUrl, apiKey, syncedModels)
                    } else "Custom"

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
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
                                    text = "AI Provider & Models",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = ForestGreen
                                )
                                Surface(
                                    color = BronzeSoft,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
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

                            OutlinedTextField(
                                value = apiBaseUrl,
                                onValueChange = { apiBaseUrl = it },
                                label = { Text("API Base URL") },
                                placeholder = { Text("https://openrouter.ai/api/v1") },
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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

                    // Synced Models List with Free Only Toggle
                    if (syncedModels.isNotEmpty()) {
                        val visibleModels = if (freeOnly) syncedModels.filter { it.isFree } else syncedModels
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Synced Models (${visibleModels.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = ForestGreen
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Free Only", fontSize = 12.sp, color = InkMuted)
                                        Spacer(Modifier.width(6.dp))
                                        Switch(
                                            checked = freeOnly,
                                            onCheckedChange = {
                                                freeOnly = it
                                                onSaveSettings(buildCurrentSettings().copy(freeModelsOnly = it))
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = ForestGreen
                                            )
                                        )
                                    }
                                }

                                visibleModels.take(30).forEach { m ->
                                    val selected = m.id == model
                                    Surface(
                                        onClick = {
                                            model = m.id
                                            onSaveSettings(buildCurrentSettings().copy(model = m.id))
                                            onNotify("Selected ${m.id.substringAfterLast("/")}")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) ForestGreenSoft else WarmIvory,
                                        border = BorderStroke(1.dp, if (selected) ForestGreen else HairlineBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = m.id,
                                                fontSize = 12.sp,
                                                color = InkDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (m.isFree) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(
                                                    color = SuccessGreenSoft,
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "FREE",
                                                        color = SuccessGreen,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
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

                SettingsSection.QUOTA -> {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, if (quota.isLowQuota) ErrorRed else Bronze)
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
                                    text = "Quota Manager",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = ForestGreen
                                )
                                if (remoteQuota?.isAutoDetected == true) {
                                    Surface(
                                        color = SuccessGreenSoft,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "Auto-Detected",
                                            color = SuccessGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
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
                                Surface(
                                    color = ForestGreenSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Live Provider Quota (${remoteQuota.source})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ForestGreen
                                        )
                                        if (remoteQuota.balanceLabel.isNotBlank()) {
                                            Text("Balance: ${remoteQuota.balanceLabel}", fontSize = 12.sp, color = InkDark)
                                        }
                                        if (remoteQuota.remainingTokens != null) {
                                            val limitStr = remoteQuota.limitTokens?.let { " / ${QuotaStats.formatCompact(it)}" }.orEmpty()
                                            Text(
                                                "Tokens remaining: ${QuotaStats.formatCompact(remoteQuota.remainingTokens)}$limitStr",
                                                fontSize = 12.sp,
                                                color = InkDark
                                            )
                                        }
                                        if (remoteQuota.remainingRequests != null) {
                                            Text(
                                                "Requests remaining: ${remoteQuota.remainingRequests}",
                                                fontSize = 12.sp,
                                                color = InkDark
                                            )
                                        }
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { quota.usedFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (quota.isLowQuota) ErrorRed else ForestGreen,
                                trackColor = SoftSand
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Local: ${QuotaStats.formatCompact(quota.usedTokens)} / ${QuotaStats.formatCompact(quota.totalQuota)}",
                                    fontSize = 12.sp,
                                    color = InkDark
                                )
                                Text(
                                    text = "Today: ${QuotaStats.formatCompact(quota.todayUsedTokens)} (${quota.totalRequests} req)",
                                    fontSize = 12.sp,
                                    color = InkMuted
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
                                        if (parsed == null || parsed < 1_000L) {
                                            onNotify("Enter a valid quota (>= 1000)")
                                        } else {
                                            LeadStore.updateTotalQuota(context, parsed)
                                            onNotify("Total quota updated")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Set")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
                                ) {
                                    Text("Reset", fontSize = 12.sp, color = InkDark)
                                }
                            }

                            HorizontalDivider(color = BronzeDividerColor)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pause Auto-AI < 5%",
                                    fontSize = 13.sp,
                                    color = InkDark,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = pauseOnLowQuota,
                                    onCheckedChange = { checked ->
                                        pauseOnLowQuota = checked
                                        onSaveSettings(buildCurrentSettings().copy(pauseOnLowQuota = checked))
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = ForestGreen
                                    )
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
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Business Profile",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = ForestGreen
                            )

                            OutlinedTextField(
                                value = demoUrl,
                                onValueChange = { demoUrl = it },
                                label = { Text("Demo URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = ownHandles,
                                onValueChange = { ownHandles = it },
                                label = { Text("My Own Account Names / Handles") },
                                placeholder = { Text("Comma-separated (prevents AI from using your own name)") },
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = pricingInfo,
                                onValueChange = { pricingInfo = it },
                                label = { Text("My Pricing & Offer Info") },
                                placeholder = { Text("Website price, admin panel add-on, delivery time, hosting note...") },
                                singleLine = false,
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
                            ) {
                                Text("Save Business Profile")
                            }

                            HorizontalDivider(color = BronzeDividerColor)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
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
                                    text = "Listener & Background Health",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = ForestGreen
                                )
                                Surface(
                                    color = if (isListenerActive) SuccessGreenSoft else Color(0xFFFBE9E7),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isListenerActive) SuccessGreen else ErrorRed)
                                        )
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
                                        if (alreadyGranted) {
                                            onNotify("Notification permission already granted")
                                        } else {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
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
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                    }.onFailure {
                                        onNotify("Unable to open Notification Listener settings")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) {
                                Text("Open Notification Listener Settings")
                            }

                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                    }.onFailure {
                                        onNotify("Unable to open Battery Optimization settings")
                                    }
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
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Instant Pipeline Test",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = InkDark
                            )
                            Text(
                                text = "Sends \"Bhai website ka price kya hai?\" through your configured AI endpoint, tracks tokens, and fires a local alert if classified as a lead.",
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
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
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
    Surface(
        color = ForestGreenSoft,
        shape = RoundedCornerShape(6.dp)
    ) {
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
    Surface(
        color = BronzeSoft,
        shape = RoundedCornerShape(6.dp)
    ) {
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ForestGreen
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
        }
    }
}
