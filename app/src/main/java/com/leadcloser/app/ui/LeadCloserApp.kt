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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.leadcloser.app.AppSettings
import com.leadcloser.app.ChatMessage
import com.leadcloser.app.LeadItem
import com.leadcloser.app.LeadNotificationListener
import com.leadcloser.app.LeadPipeline
import com.leadcloser.app.LeadStatus
import com.leadcloser.app.LeadStore
import com.leadcloser.app.PipelineOutcome
import com.leadcloser.app.QuotaStats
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadCloserApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val leads by LeadStore.leadsFlow.collectAsState()
    val quota by LeadStore.quotaFlow.collectAsState()
    val chatMessages by LeadStore.chatFlow.collectAsState()
    val listenerConnected by LeadNotificationListener.isConnected.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var currentSettings by remember { mutableStateOf(LeadStore.loadSettings(context)) }
    var listenerEnabled by remember { mutableStateOf(LeadNotificationListener.isPermissionEnabled(context)) }
    var chatDraft by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        LeadStore.refreshLeads(context)
        LeadStore.refreshQuota(context)
        LeadStore.refreshChat(context)
        currentSettings = LeadStore.loadSettings(context)
        listenerEnabled = LeadNotificationListener.isPermissionEnabled(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = LeadNotificationListener.isPermissionEnabled(context)
                LeadStore.refreshQuota(context)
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

    val remainingText = "${QuotaStats.formatCompact(quota.remainingTokens)} left"
    val pillBg = if (quota.isLowQuota) Color(0xFFFBE9E7) else ForestGreenSoft
    val pillFg = if (quota.isLowQuota) ErrorRed else ForestGreen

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
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = BronzeSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "MVP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Bronze,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (quota.isLowQuota) ErrorRed else HairlineBorder),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = remainingText,
                            color = pillFg,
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
                tonalElevation = 0.dp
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
                        label = { Text(tab.title, maxLines = 1) },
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
                    demoUrl = currentSettings.demoUrl,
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
                    settings = currentSettings,
                    onCopy = { text -> copyText("AI reply", text) },
                    onClear = {
                        LeadStore.clearChat(context)
                        showMessage("Chat cleared")
                    },
                    onNotify = ::showMessage
                )

                AppTab.SETTINGS -> SettingsScreen(
                    initialSettings = currentSettings,
                    quota = quota,
                    isListenerActive = listenerConnected || listenerEnabled,
                    onSaveSettings = { updated ->
                        LeadStore.saveSettings(context, updated)
                        currentSettings = updated
                        showMessage("Settings saved")
                    },
                    onSaveTotalQuota = { newTotal ->
                        LeadStore.updateTotalQuota(context, newTotal)
                        showMessage("Total quota updated")
                    },
                    onResetQuota = {
                        LeadStore.resetQuotaUsage(context)
                        showMessage("Quota usage reset")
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
            subtitle = "Enable Notification Access in Settings, then test with the Sample Lead button or wait for an incoming inquiry."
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
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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

            Spacer(Modifier.height(6.dp))

            Surface(
                color = SoftSand,
                shape = RoundedCornerShape(8.dp),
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

            // Quick status switcher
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

            // Open Chat + In-App AI Chat row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenExternalChat,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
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
                    shape = RoundedCornerShape(8.dp),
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
            HorizontalDivider(color = HairlineBorder)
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
                    shape = RoundedCornerShape(8.dp),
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
                shape = RoundedCornerShape(8.dp),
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
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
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

@Composable
private fun ChatScreen(
    messages: List<ChatMessage>,
    draft: String,
    onDraftChange: (String) -> Unit,
    settings: AppSettings,
    onCopy: (String) -> Unit,
    onClear: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var thinkMode by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendMessage() {
        val text = draft.trim()
        if (text.isEmpty() || isSending) return
        if (settings.apiBaseUrl.isBlank()) {
            onNotify("Set API Base URL in Settings first")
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
        scope.launch {
            val result = AiClient.chat(
                settings = settings,
                conversation = conversationSnapshot,
                enableThinking = thinkMode
            )
            if (result.usage.totalTokens > 0) {
                LeadStore.recordTokenUsage(context, result.usage.totalTokens)
            }
            isSending = false
            if (result.error != null) {
                onNotify("Chat error: ${result.error}")
            } else {
                LeadStore.appendChatMessage(
                    context,
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = "assistant",
                        content = result.content.ifBlank { "(Empty response)" },
                        totalTokens = result.usage.totalTokens
                    )
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chat top bar: Think Mode toggle + Clear Chat
        Surface(
            color = CardSurface,
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Think Mode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkDark
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = thinkMode,
                        onCheckedChange = { thinkMode = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ForestGreen
                        )
                    )
                }

                TextButton(
                    onClick = onClear,
                    enabled = messages.isNotEmpty()
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Clear Chat", fontSize = 12.sp)
                }
            }
        }

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "LeadCloser Sales AI",
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Paste a client objection or tap \"Chat\" on any Lead card to draft Hinglish closing replies using your pricing & demo URL.",
                            fontSize = 13.sp,
                            color = InkMuted
                        )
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

        // Composer
        Surface(
            color = CardSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text("Ask AI to draft a reply or handle objection...") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = ::sendMessage,
                    enabled = !isSending && draft.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(52.dp)
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage, onCopy: () -> Unit) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isUser) ForestGreen else CardSurface,
            shape = RoundedCornerShape(
                topStart = 12.dp,
                topEnd = 12.dp,
                bottomStart = if (isUser) 12.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 12.dp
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

@Composable
private fun SettingsScreen(
    initialSettings: AppSettings,
    quota: QuotaStats,
    isListenerActive: Boolean,
    onSaveSettings: (AppSettings) -> Unit,
    onSaveTotalQuota: (Long) -> Unit,
    onResetQuota: () -> Unit,
    onNotify: (String) -> Unit,
    onSampleLeadSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apiBaseUrl by remember(initialSettings) { mutableStateOf(initialSettings.apiBaseUrl) }
    var apiKey by remember(initialSettings) { mutableStateOf(initialSettings.apiKey) }
    var model by remember(initialSettings) { mutableStateOf(initialSettings.model) }
    var demoUrl by remember(initialSettings) { mutableStateOf(initialSettings.demoUrl) }
    var ownHandles by remember(initialSettings) { mutableStateOf(initialSettings.ownHandles) }
    var pricingInfo by remember(initialSettings) { mutableStateOf(initialSettings.pricingInfo) }
    var pauseOnLowQuota by remember(initialSettings) { mutableStateOf(initialSettings.pauseOnLowQuota) }
    var totalQuotaInput by remember(quota.totalQuota) { mutableStateOf(quota.totalQuota.toString()) }

    var showKey by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotify(if (granted) "Notification permission granted" else "Notification permission denied")
    }

    fun currentFormSettings(): AppSettings = AppSettings(
        apiBaseUrl = apiBaseUrl.trim(),
        apiKey = apiKey.trim(),
        model = model.trim().ifEmpty { AppSettings.DEFAULT_MODEL },
        demoUrl = demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL },
        ownHandles = ownHandles.trim(),
        pricingInfo = pricingInfo.trim(),
        pauseOnLowQuota = pauseOnLowQuota
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Quota Manager Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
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
                    Text(
                        text = "${QuotaStats.formatCompact(quota.remainingTokens)} left",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (quota.isLowQuota) ErrorRed else Bronze
                    )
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
                        text = "Used: ${QuotaStats.formatCompact(quota.usedTokens)} / ${QuotaStats.formatCompact(quota.totalQuota)}",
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
                                onSaveTotalQuota(parsed)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Set")
                    }
                    OutlinedButton(
                        onClick = onResetQuota,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Reset usage",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pause Auto-AI when quota < 5%",
                        fontSize = 13.sp,
                        color = InkDark,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = pauseOnLowQuota,
                        onCheckedChange = { checked ->
                            pauseOnLowQuota = checked
                            onSaveSettings(currentFormSettings().copy(pauseOnLowQuota = checked))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ForestGreen
                        )
                    )
                }
            }
        }

        // 2. Permissions & Background Health
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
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
                        text = "Permissions & Health",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ForestGreen
                    )
                    Surface(
                        color = if (isListenerActive) Color(0xFFE3F2E7) else Color(0xFFFBE9E7),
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
                                    .background(if (isListenerActive) Color(0xFF2E7D32) else ErrorRed)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isListenerActive) "Connected" else "Not Connected",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isListenerActive) Color(0xFF2E7D32) else ErrorRed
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
                    Icon(
                        Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = Color.White
                    )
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
                    Icon(
                        Icons.Outlined.BatterySaver,
                        contentDescription = null,
                        tint = Bronze,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Keep Running (Battery Settings)")
                }
            }
        }

        // 3. AI Endpoint & Business Context
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "AI Endpoint & Business Context",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = ForestGreen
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
                    placeholder = { Text("Enter at runtime (stored locally)") },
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
                    label = { Text("Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                    placeholder = { Text("Comma-separated (e.g. my_studio, my_name)") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = pricingInfo,
                    onValueChange = { pricingInfo = it },
                    label = { Text("My Pricing & Offer Info") },
                    placeholder = { Text("Website price, admin panel add-on, delivery time, free hosting note...") },
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSaveSettings(currentFormSettings()) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save Settings")
                }
            }
        }

        // 4. Instant Pipeline Test
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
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
                    text = "Sends \"Bhai website ka price kya hai?\" through your configured AI endpoint, records token usage, and triggers a local notification if classified as a lead.",
                    fontSize = 13.sp,
                    color = InkMuted
                )

                Button(
                    onClick = {
                        val updated = currentFormSettings()
                        LeadStore.saveSettings(context, updated)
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Bronze,
                        contentColor = Color.White
                    )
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
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Test Sample Lead")
                    }
                }
            }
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
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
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
