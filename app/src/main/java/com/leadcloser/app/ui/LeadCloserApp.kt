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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlaylistAddCheck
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.leadcloser.app.AppSettings
import com.leadcloser.app.LeadItem
import com.leadcloser.app.LeadPipeline
import com.leadcloser.app.LeadStatus
import com.leadcloser.app.LeadStore
import com.leadcloser.app.PipelineOutcome
import com.leadcloser.app.SupportedPlatforms
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppTab(val title: String) {
    LEADS("Leads"),
    FOLLOW_UP("Follow-up"),
    SETTINGS("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadCloserApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val leads by LeadStore.leadsFlow.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var currentSettings by remember { mutableStateOf(LeadStore.loadSettings(context)) }

    LaunchedEffect(Unit) {
        LeadStore.refreshLeads(context)
        currentSettings = LeadStore.loadSettings(context)
    }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        showMessage("Copied $label")
    }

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
                            fontSize = 21.sp,
                            color = ForestGreen
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = BronzeSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "MVP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Bronze,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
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
                        AppTab.SETTINGS -> Icons.Outlined.Settings
                    }
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title) },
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

                AppTab.SETTINGS -> SettingsScreen(
                    initialSettings = currentSettings,
                    onSave = { updated ->
                        LeadStore.saveSettings(context, updated)
                        currentSettings = updated
                        showMessage("Settings saved")
                    },
                    onNotify = { showMessage(it) },
                    onSampleLeadSaved = { selectedTab = 0 }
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
    onDelete: () -> Unit
) {
    val timeText = remember(lead.timestampMs) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(lead.timestampMs))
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

            Spacer(Modifier.height(8.dp))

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
                Text(
                    text = lead.message,
                    color = InkDark,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(10.dp)
                )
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

            val replies = lead.replies.take(3)
            replies.forEachIndexed { idx, reply ->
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
private fun SettingsScreen(
    initialSettings: AppSettings,
    onSave: (AppSettings) -> Unit,
    onNotify: (String) -> Unit,
    onSampleLeadSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apiBaseUrl by remember(initialSettings) { mutableStateOf(initialSettings.apiBaseUrl) }
    var apiKey by remember(initialSettings) { mutableStateOf(initialSettings.apiKey) }
    var model by remember(initialSettings) { mutableStateOf(initialSettings.model) }
    var demoUrl by remember(initialSettings) { mutableStateOf(initialSettings.demoUrl) }
    var showKey by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotify(if (granted) "Notification permission granted" else "Notification permission denied")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                    text = "Permissions",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = ForestGreen
                )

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
            }
        }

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
                    text = "AI Endpoint Settings",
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
                        androidx.compose.material3.TextButton(onClick = { showKey = !showKey }) {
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

                Button(
                    onClick = {
                        onSave(
                            AppSettings(
                                apiBaseUrl = apiBaseUrl.trim(),
                                apiKey = apiKey.trim(),
                                model = model.trim().ifEmpty { AppSettings.DEFAULT_MODEL },
                                demoUrl = demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL }
                            )
                        )
                    },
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
                    text = "Sends \"Bhai website ka price kya hai?\" through your configured AI endpoint and triggers a local notification if classified as a lead.",
                    fontSize = 13.sp,
                    color = InkMuted
                )

                Button(
                    onClick = {
                        val updated = AppSettings(
                            apiBaseUrl = apiBaseUrl.trim(),
                            apiKey = apiKey.trim(),
                            model = model.trim().ifEmpty { AppSettings.DEFAULT_MODEL },
                            demoUrl = demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL }
                        )
                        LeadStore.saveSettings(context, updated)
                        onSave(updated)

                        isTesting = true
                        scope.launch {
                            val outcome = LeadPipeline.processIncomingMessage(
                                context = context,
                                packageName = SupportedPlatforms.WHATSAPP,
                                sender = "Sample Client",
                                text = "Bhai website ka price kya hai?",
                                bypassDedupe = true
                            )
                            isTesting = false
                            when (outcome) {
                                is PipelineOutcome.LeadSaved -> {
                                    onNotify("Sample lead detected & notified!")
                                    onSampleLeadSaved()
                                }
                                is PipelineOutcome.NotALead -> onNotify("Not a lead: ${outcome.reason}")
                                is PipelineOutcome.SkippedDuplicate -> onNotify(outcome.reason)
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
