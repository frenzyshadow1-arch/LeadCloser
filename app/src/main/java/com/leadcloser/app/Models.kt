package com.leadcloser.app

enum class LeadStatus(val label: String) {
    NEW("New"),
    REPLIED("Replied"),
    FOLLOW_UP("Follow-up"),
    CLOSED("Closed");

    companion object {
        fun fromName(value: String?): LeadStatus =
            entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true)
            } ?: NEW
    }
}

data class AppSettings(
    val apiBaseUrl: String = "",
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL,
    val demoUrl: String = DEFAULT_DEMO_URL,
    val ownHandles: String = "",
    val pricingInfo: String = "",
    val pauseOnLowQuota: Boolean = true
) {
    fun parsedOwnHandles(): List<String> =
        ownHandles.split(",", "\n")
            .map { it.trim().removePrefix("@").trim() }
            .filter { it.isNotEmpty() }

    companion object {
        const val DEFAULT_MODEL = "qwen/qwen4-35b-a3b-uncensored"
        const val DEFAULT_DEMO_URL = "https://meeras-boutique-demo.netlify.app/"
    }
}

data class QuotaStats(
    val totalQuota: Long = DEFAULT_TOTAL_QUOTA,
    val usedTokens: Long = 0L,
    val todayUsedTokens: Long = 0L,
    val lastUsageDate: String = "",
    val totalRequests: Int = 0
) {
    val remainingTokens: Long
        get() = (totalQuota - usedTokens).coerceAtLeast(0L)

    val usedFraction: Float
        get() = if (totalQuota <= 0L) 1f else (usedTokens.toFloat() / totalQuota.toFloat()).coerceIn(0f, 1f)

    val isLowQuota: Boolean
        get() = totalQuota > 0L && (remainingTokens.toDouble() / totalQuota.toDouble()) < 0.05

    companion object {
        const val DEFAULT_TOTAL_QUOTA = 5_000_000L

        fun formatCompact(tokens: Long): String {
            return when {
                tokens >= 1_000_000L -> String.format(java.util.Locale.US, "%.2fM", tokens / 1_000_000.0)
                tokens >= 1_000L -> String.format(java.util.Locale.US, "%.1fK", tokens / 1_000.0)
                else -> tokens.toString()
            }
        }
    }
}

data class LeadItem(
    val id: String,
    val packageName: String,
    val platform: String,
    val sender: String,
    val message: String,
    val messageHistory: List<String> = emptyList(),
    val summary: String,
    val replies: List<String>,
    val status: LeadStatus = LeadStatus.NEW,
    val timestampMs: Long = System.currentTimeMillis()
)

data class TokenUsage(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0
)

data class AiClassificationResult(
    val isClientLead: Boolean,
    val summary: String,
    val replies: List<String>,
    val usage: TokenUsage = TokenUsage(),
    val error: String? = null
)

data class ChatMessage(
    val id: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val totalTokens: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AiChatResult(
    val content: String,
    val usage: TokenUsage = TokenUsage(),
    val error: String? = null
)

object SupportedPlatforms {
    const val INSTAGRAM = "com.instagram.android"
    const val TELEGRAM = "org.telegram.messenger"
    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    val ALLOWED_PACKAGES: Set<String> = setOf(
        INSTAGRAM,
        TELEGRAM,
        WHATSAPP,
        WHATSAPP_BUSINESS
    )

    fun labelFor(packageName: String): String = when (packageName) {
        INSTAGRAM -> "Instagram"
        TELEGRAM -> "Telegram"
        WHATSAPP -> "WhatsApp"
        WHATSAPP_BUSINESS -> "WhatsApp Business"
        else -> "Other"
    }
}
