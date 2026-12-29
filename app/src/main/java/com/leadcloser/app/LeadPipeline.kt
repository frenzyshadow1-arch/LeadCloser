package com.leadcloser.app

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import java.util.UUID

sealed class PipelineOutcome {
    data class LeadSaved(val lead: LeadItem, val tokensUsed: Int) : PipelineOutcome()
    data class NotALead(val reason: String) : PipelineOutcome()
    data class SkippedDuplicate(val reason: String) : PipelineOutcome()
    data class PausedLowQuota(val reason: String) : PipelineOutcome()
    data class Error(val message: String) : PipelineOutcome()
}

object LeadPipeline {

    suspend fun processIncomingMessage(
        context: Context,
        packageName: String,
        sender: String,
        text: String,
        contentIntent: PendingIntent? = null,
        replyAction: Notification.Action? = null,
        notificationKey: String? = null,
        bypassDedupe: Boolean = false,
        bypassQuotaPause: Boolean = false
    ): PipelineOutcome {
        val cleanSender = sender.trim().ifEmpty { "Client" }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return PipelineOutcome.NotALead("Empty message")
        }

        if (!bypassDedupe && LeadStore.isDuplicateAndMark(context, packageName, cleanSender, cleanText)) {
            return PipelineOutcome.SkippedDuplicate("Duplicate within 60 seconds")
        }

        val settings = LeadStore.loadSettings(context)
        val quota = LeadStore.refreshQuota(context)
        if (!bypassQuotaPause && settings.pauseOnLowQuota && quota.isLowQuota) {
            return PipelineOutcome.PausedLowQuota("Auto-AI paused because quota is below 5%")
        }

        val platform = SupportedPlatforms.labelFor(packageName)
        val existingLead = LeadStore.findLeadBySender(context, platform, cleanSender)
        val recentHistory = existingLead?.messageHistory.orEmpty().takeLast(6)

        val result = AiClient.classifyAndDraft(
            settings = settings,
            platform = platform,
            sender = cleanSender,
            message = cleanText,
            recentHistory = recentHistory,
            context = context
        )

        if (result.remoteQuota != null) {
            LeadStore.saveRemoteQuota(context, result.remoteQuota)
        }

        if (result.usage.totalTokens > 0) {
            LeadStore.recordTokenUsage(context, result.usage.totalTokens)
        }

        if (result.error != null) {
            return PipelineOutcome.Error(result.error)
        }

        if (!result.isClientLead) {
            return PipelineOutcome.NotALead(result.summary.ifBlank { "Not classified as a client lead" })
        }

        val incomingLead = LeadItem(
            id = existingLead?.id ?: UUID.randomUUID().toString(),
            packageName = packageName,
            platform = platform,
            sender = cleanSender,
            message = cleanText,
            messageHistory = (recentHistory + cleanText).takeLast(6),
            summary = result.summary.ifBlank { "Client inquiry detected" },
            replies = result.replies,
            status = existingLead?.status ?: LeadStatus.NEW,
            timestampMs = System.currentTimeMillis()
        )

        val saved = LeadStore.upsertLead(context, incomingLead)
        LeadStore.putPendingIntent(saved.id, contentIntent)
        DirectReplyManager.registerAction(saved.id, notificationKey, replyAction)

        if (settings.autoQueueDelayedReply && replyAction != null && saved.replies.isNotEmpty()) {
            val delaySec = if (settings.replyDelaySeconds > 0) settings.replyDelaySeconds else 15
            DirectReplyManager.scheduleOrSend(
                context = context,
                lead = saved,
                text = saved.replies.first(),
                delaySecondsOverride = delaySec
            )
        }

        NotificationHelper.showLeadAlert(
            context = context,
            sender = cleanSender,
            summary = saved.summary,
            platform = platform
        )

        return PipelineOutcome.LeadSaved(saved, result.usage.totalTokens)
    }
}
