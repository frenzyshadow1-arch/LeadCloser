package com.leadcloser.app

import android.content.Context
import java.util.UUID

sealed class PipelineOutcome {
    data class LeadSaved(val lead: LeadItem) : PipelineOutcome()
    data class NotALead(val reason: String) : PipelineOutcome()
    data class SkippedDuplicate(val reason: String) : PipelineOutcome()
    data class Error(val message: String) : PipelineOutcome()
}

object LeadPipeline {

    suspend fun processIncomingMessage(
        context: Context,
        packageName: String,
        sender: String,
        text: String,
        bypassDedupe: Boolean = false
    ): PipelineOutcome {
        val cleanSender = sender.trim().ifEmpty { "Unknown" }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return PipelineOutcome.NotALead("Empty message")
        }

        if (!bypassDedupe && LeadStore.isDuplicateAndMark(context, packageName, cleanSender, cleanText)) {
            return PipelineOutcome.SkippedDuplicate("Duplicate within 60 seconds")
        }

        val platform = SupportedPlatforms.labelFor(packageName)
        val settings = LeadStore.loadSettings(context)
        val result = AiClient.classifyAndDraft(
            settings = settings,
            platform = platform,
            sender = cleanSender,
            message = cleanText
        )

        if (result.error != null) {
            return PipelineOutcome.Error(result.error)
        }

        if (!result.isClientLead) {
            return PipelineOutcome.NotALead(result.summary.ifBlank { "Not classified as a client lead" })
        }

        val lead = LeadItem(
            id = UUID.randomUUID().toString(),
            packageName = packageName,
            platform = platform,
            sender = cleanSender,
            message = cleanText,
            summary = result.summary.ifBlank { "Client inquiry detected" },
            replies = result.replies,
            status = LeadStatus.NEW,
            timestampMs = System.currentTimeMillis()
        )

        LeadStore.addLead(context, lead)
        NotificationHelper.showLeadAlert(
            context = context,
            sender = cleanSender,
            summary = lead.summary,
            platform = platform
        )

        return PipelineOutcome.LeadSaved(lead)
    }
}
