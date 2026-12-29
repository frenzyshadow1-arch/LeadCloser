package com.leadcloser.app

import java.util.Locale

/**
 * Shared client-only auto-reply guard checked by NotificationListener (and AccessibilityService).
 * - Strictly ignores group chats.
 * - Strictly ignores personal contacts in the editable blocklist.
 * - Activates ONLY if the sender is already a saved Lead OR message contains business intent keywords.
 */
object ClientReplyFilter {

    val DEFAULT_KEYWORDS: List<String> = listOf(
        "price", "pp", "rate", "cost", "demo", "website", "web", "site",
        "order", "book", "available", "thumbnail", "design", "catalog",
        "kitne ka", "kitna", "banao", "banana", "banwana", "charges", "details", "info"
    )

    fun parseCsv(raw: String): List<String> =
        raw.split(",", "\n")
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }

    fun effectiveKeywords(settings: AppSettings): List<String> {
        val custom = parseCsv(settings.clientKeywords)
        return custom.ifEmpty { DEFAULT_KEYWORDS }
    }

    fun shouldProcess(
        sender: String,
        message: String,
        isGroupChat: Boolean,
        settings: AppSettings,
        savedLeads: List<LeadItem>
    ): Boolean {
        val senderLower = sender.trim().lowercase(Locale.US)
        val msgLower = message.trim().lowercase(Locale.US)
        if (senderLower.isEmpty() || msgLower.isEmpty()) return false

        if (isGroupChat) {
            val whitelist = parseCsv(settings.groupWhitelist)
            if (whitelist.isEmpty() || whitelist.none { senderLower.contains(it) }) {
                return false
            }
        }

        // Personal contact blocklist (family/friends always skipped)
        val blocklist = parseCsv(settings.personalBlocklist)
        if (blocklist.any { senderLower.contains(it) }) return false

        // Allow immediately if sender is already a saved Lead
        if (savedLeads.any { it.sender.trim().equals(sender.trim(), ignoreCase = true) }) {
            return true
        }

        // Otherwise activate ONLY if message has real client inquiry keywords
        val keywords = effectiveKeywords(settings)
        return keywords.any { kw -> msgLower.contains(kw) }
    }
}
