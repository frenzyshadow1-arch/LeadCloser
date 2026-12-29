package com.leadcloser.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class FollowUpReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val sender = intent.getStringExtra(EXTRA_SENDER)?.takeIf { it.isNotBlank() } ?: "Client"
        val summary = intent.getStringExtra(EXTRA_SUMMARY)?.takeIf { it.isNotBlank() }
            ?: "Time to follow up with $sender"
        val platform = intent.getStringExtra(EXTRA_PLATFORM)?.takeIf { it.isNotBlank() } ?: "Follow-up"

        NotificationHelper.showLeadAlert(
            context = context,
            sender = "Follow-up: $sender",
            summary = summary,
            platform = platform
        )
    }

    companion object {
        private const val EXTRA_SENDER = "extra_sender"
        private const val EXTRA_SUMMARY = "extra_summary"
        private const val EXTRA_PLATFORM = "extra_platform"
        private const val DELAY_24H_MS = 24L * 60L * 60L * 1_000L

        fun schedule24hReminder(context: Context, lead: LeadItem): Boolean =
            scheduleAt(context, lead, System.currentTimeMillis() + DELAY_24H_MS)

        fun scheduleAt(context: Context, lead: LeadItem, triggerAtMs: Long): Boolean {
            return runCatching {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intent = Intent(context, FollowUpReminderReceiver::class.java).apply {
                    putExtra(EXTRA_SENDER, lead.sender)
                    putExtra(EXTRA_SUMMARY, lead.summary)
                    putExtra(EXTRA_PLATFORM, lead.platform)
                }
                val requestCode = lead.id.hashCode()
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs.coerceAtLeast(System.currentTimeMillis() + 60_000L),
                    pendingIntent
                )
            }.isSuccess
        }
    }
}
