package com.leadcloser.app

import android.app.Notification
import android.app.RemoteInput
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object DirectReplyManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // In-memory only: NEVER serialize Notification.Action or RemoteInput.
    private val actionsByLeadId = ConcurrentHashMap<String, Notification.Action>()
    private val leadIdByNotificationKey = ConcurrentHashMap<String, String>()
    private val countdownJobs = ConcurrentHashMap<String, Job>()

    private val _activeLeadIds = MutableStateFlow<Set<String>>(emptySet())
    val activeLeadIdsFlow: StateFlow<Set<String>> = _activeLeadIds.asStateFlow()

    private val _pendingReplies = MutableStateFlow<Map<String, PendingDirectReply>>(emptyMap())
    val pendingRepliesFlow: StateFlow<Map<String, PendingDirectReply>> = _pendingReplies.asStateFlow()

    fun extractReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            val inputs = action.remoteInputs
            inputs != null && inputs.isNotEmpty() && action.actionIntent != null
        }
    }

    fun registerAction(leadId: String, notificationKey: String?, action: Notification.Action?) {
        if (action == null) return
        actionsByLeadId[leadId] = action
        if (!notificationKey.isNullOrBlank()) {
            leadIdByNotificationKey[notificationKey] = leadId
        }
        _activeLeadIds.value = actionsByLeadId.keys.toSet()
    }

    fun removeByNotificationKey(notificationKey: String?) {
        if (notificationKey.isNullOrBlank()) return
        val leadId = leadIdByNotificationKey.remove(notificationKey) ?: return
        actionsByLeadId.remove(leadId)
        _activeLeadIds.value = actionsByLeadId.keys.toSet()
    }

    fun removeActionForLead(leadId: String) {
        actionsByLeadId.remove(leadId)
        leadIdByNotificationKey.entries.removeIf { it.value == leadId }
        cancel(leadId)
        _activeLeadIds.value = actionsByLeadId.keys.toSet()
    }

    fun hasActiveAction(leadId: String): Boolean = actionsByLeadId.containsKey(leadId)

    /**
     * Queues a reply using the configured delay (or sends immediately if delay == 0 or forceInstant).
     * Returns true if sent immediately, false if scheduled with a countdown.
     */
    fun scheduleOrSend(
        context: Context,
        lead: LeadItem,
        text: String,
        delaySecondsOverride: Int? = null,
        forceInstant: Boolean = false,
        onResult: (String) -> Unit = {}
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        val settings = LeadStore.loadSettings(context)
        val rawDelay = if (forceInstant) 0 else (delaySecondsOverride ?: settings.replyDelaySeconds)
        val delaySec = if (!forceInstant && settings.confirmBeforeSend && rawDelay <= 0) 10 else rawDelay

        if (delaySec <= 0) {
            cancel(lead.id)
            val msg = executeSend(context, lead, cleanText)
            onResult(msg)
            return
        }

        // Cancel any existing countdown for this lead before starting a new one.
        countdownJobs[lead.id]?.cancel()

        val initial = PendingDirectReply(
            leadId = lead.id,
            text = cleanText,
            secondsRemaining = delaySec,
            totalSeconds = delaySec
        )
        _pendingReplies.value = _pendingReplies.value + (lead.id to initial)

        val job = scope.launch {
            var remaining = delaySec
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                val currentMap = _pendingReplies.value
                if (!currentMap.containsKey(lead.id)) return@launch
                if (remaining > 0) {
                    _pendingReplies.value = currentMap + (
                        lead.id to PendingDirectReply(
                            leadId = lead.id,
                            text = cleanText,
                            secondsRemaining = remaining,
                            totalSeconds = delaySec
                        )
                    )
                }
            }
            countdownJobs.remove(lead.id)
            _pendingReplies.value = _pendingReplies.value - lead.id
            val msg = executeSend(context.applicationContext, lead, cleanText)
            onResult(msg)
        }
        countdownJobs[lead.id] = job
    }

    fun sendNow(context: Context, lead: LeadItem, onResult: (String) -> Unit = {}) {
        val pending = _pendingReplies.value[lead.id] ?: return
        countdownJobs[lead.id]?.cancel()
        countdownJobs.remove(lead.id)
        _pendingReplies.value = _pendingReplies.value - lead.id
        val msg = executeSend(context, lead, pending.text)
        onResult(msg)
    }

    fun cancel(leadId: String) {
        countdownJobs[leadId]?.cancel()
        countdownJobs.remove(leadId)
        _pendingReplies.value = _pendingReplies.value - leadId
    }

    private fun executeSend(context: Context, lead: LeadItem, text: String): String {
        val action = actionsByLeadId[lead.id]
        val remoteInputs = action?.remoteInputs
        if (action == null || remoteInputs == null || remoteInputs.isEmpty()) {
            copyAndOpenFallback(context, lead, text)
            return "Reply action expired — copied & opened ${lead.platform}"
        }

        val intent = Intent()
        val bundle = Bundle()
        remoteInputs.forEach { input ->
            bundle.putCharSequence(input.resultKey, text)
        }
        RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)

        return try {
            action.actionIntent.send(context, 0, intent)
            LeadStore.appendSentReplyToLead(context, lead.id, text)
            "Reply sent to ${lead.sender}"
        } catch (_: Exception) {
            actionsByLeadId.remove(lead.id)
            _activeLeadIds.value = actionsByLeadId.keys.toSet()
            copyAndOpenFallback(context, lead, text)
            "Reply expired — copied & opened ${lead.platform}"
        }
    }

    private fun copyAndOpenFallback(context: Context, lead: LeadItem, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("LeadCloser Reply", text))

        val pending = LeadStore.getPendingIntent(lead.id)
        if (pending != null) {
            if (runCatching { pending.send() }.isSuccess) return
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(lead.packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }
        }
    }
}
