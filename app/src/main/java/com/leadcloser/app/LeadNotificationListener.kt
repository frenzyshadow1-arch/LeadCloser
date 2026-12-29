package com.leadcloser.app

import android.app.Notification
import android.app.Person
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LeadNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val packageName = sbn.packageName ?: return
        if (packageName !in SupportedPlatforms.ALLOWED_PACKAGES) return

        val notification = sbn.notification ?: return
        if (sbn.isOngoing) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val settings = LeadStore.loadSettings(applicationContext)
        val ownHandles = settings.parsedOwnHandles()

        val isGroupChat = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        val extracted = extractSenderAndText(extras, ownHandles) ?: return
        if (isNoiseMessage(extracted.text)) return

        val savedLeads = LeadStore.leadsFlow.value
        if (!ClientReplyFilter.shouldProcess(extracted.sender, extracted.text, isGroupChat, settings, savedLeads)) {
            return
        }

        val pendingIntent = notification.contentIntent
        val replyAction = DirectReplyManager.extractReplyAction(notification)
        val notificationKey = sbn.key

        serviceScope.launch {
            LeadPipeline.processIncomingMessage(
                context = applicationContext,
                packageName = packageName,
                sender = extracted.sender,
                text = extracted.text,
                contentIntent = pendingIntent,
                replyAction = replyAction,
                notificationKey = notificationKey,
                bypassDedupe = false
            )
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        DirectReplyManager.removeByNotificationKey(sbn?.key)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val NOISE_SUBSTRINGS = listOf(
            "liked a message",
            "liked your message",
            "reacted",
            "sent a reel",
            "sent an attachment",
            "started following",
            "mentioned you",
            "typing",
            "new messages"
        )

        private val SUMMARY_COUNT_REGEX = Regex("\\b\\d+\\s+new\\s+messages?\\b", RegexOption.IGNORE_CASE)
        private val BRACKET_PREFIX_REGEX = Regex("^\\[([^\\]]+)]\\s*(.+)$")

        fun isPermissionEnabled(context: Context): Boolean {
            return NotificationManagerCompat
                .getEnabledListenerPackages(context)
                .contains(context.packageName)
        }

        internal data class ExtractedMessage(val sender: String, val text: String)

        internal fun isNoiseMessage(text: String): Boolean {
            val normalized = text.trim().lowercase()
            if (normalized.isEmpty()) return true
            if (NOISE_SUBSTRINGS.any { normalized.contains(it) }) return true
            if (SUMMARY_COUNT_REGEX.containsMatchIn(normalized)) return true
            return false
        }

        private fun extractSenderAndText(
            extras: Bundle,
            ownHandles: List<String>
        ): ExtractedMessage? {
            // 1. Prefer Notification.EXTRA_MESSAGES (MessagingStyle) when available.
            val fromMessagingStyle = extractFromMessagingStyle(extras)
            val rawSender: String
            val rawText: String

            if (fromMessagingStyle != null) {
                rawSender = fromMessagingStyle.sender
                rawText = fromMessagingStyle.text
            } else {
                rawSender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                rawText = (
                    extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                        ?: extras.getCharSequence(Notification.EXTRA_TEXT)
                    )?.toString()?.trim().orEmpty()
            }

            if (rawText.isBlank()) return null

            val resolvedSender = resolveRealSender(rawSender, ownHandles)
            if (resolvedSender.isBlank()) return null

            return ExtractedMessage(sender = resolvedSender, text = rawText)
        }

        @Suppress("DEPRECATION")
        private fun extractFromMessagingStyle(extras: Bundle): ExtractedMessage? {
            val parcelables = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
            } else {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES)
                    ?.mapNotNull { it as? Bundle }
                    ?.toTypedArray()
            } ?: return null

            for (i in parcelables.indices.reversed()) {
                val msg = parcelables[i]
                val text = msg.getCharSequence("text")?.toString()?.trim().orEmpty()
                if (text.isEmpty()) continue

                val personSender = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        msg.getParcelable("sender_person", Person::class.java)
                    } else {
                        msg.getParcelable("sender_person") as? Person
                    }
                    person?.name?.toString()?.trim()
                } else {
                    null
                }

                val sender = personSender
                    ?.takeIf { it.isNotEmpty() }
                    ?: msg.getCharSequence("sender")?.toString()?.trim()
                    ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
                    ?: ""

                return ExtractedMessage(sender = sender, text = text)
            }
            return null
        }

        internal fun resolveRealSender(rawTitle: String, ownHandles: List<String>): String {
            var candidate = rawTitle.trim()
            if (candidate.isEmpty()) return ""

            val loweredHandles = ownHandles.map { it.lowercase() }.toSet()

            // Handle "[my_account] real_sender"
            val bracketMatch = BRACKET_PREFIX_REGEX.matchEntire(candidate)
            if (bracketMatch != null) {
                val receiving = bracketMatch.groupValues[1].trim()
                val rest = bracketMatch.groupValues[2].trim()
                candidate = if (rest.isNotEmpty()) rest else receiving
            } else if (candidate.contains(":")) {
                // Handle "my_account: real_sender"
                val before = candidate.substringBefore(":").trim()
                val after = candidate.substringAfter(":").trim()
                if (after.isNotEmpty()) {
                    val beforeClean = before.removePrefix("@").lowercase()
                    val afterClean = after.removePrefix("@").lowercase()
                    candidate = when {
                        beforeClean in loweredHandles && afterClean !in loweredHandles -> after
                        afterClean in loweredHandles && beforeClean !in loweredHandles -> before
                        else -> after
                    }
                }
            }

            // Strip any remaining matching own handle tokens
            var cleaned = candidate
            for (handle in ownHandles) {
                if (handle.isBlank()) continue
                cleaned = cleaned
                    .replace(Regex("@?${Regex.escape(handle)}", RegexOption.IGNORE_CASE), "")
                    .trim()
            }
            cleaned = cleaned.trim(':', '-', ' ', '[', ']')

            return if (cleaned.isNotBlank()) cleaned else "Client"
        }
    }
}
