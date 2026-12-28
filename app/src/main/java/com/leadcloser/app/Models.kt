package com.leadcloser.app

enum class LeadStatus(val label: String) {
    NEW("New"),
    REPLIED("Replied"),
    FOLLOW_UP("Follow-up"),
    CLOSED("Closed");

    companion object {
        fun fromName(value: String?): LeadStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: NEW
    }
}

data class AppSettings(
    val apiBaseUrl: String = "",
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL,
    val demoUrl: String = DEFAULT_DEMO_URL
) {
    companion object {
        const val DEFAULT_MODEL = "qwen/qwen4-35b-a3b-uncensored"
        const val DEFAULT_DEMO_URL = "https://meeras-boutique-demo.netlify.app/"
    }
}

data class LeadItem(
    val id: String,
    val packageName: String,
    val platform: String,
    val sender: String,
    val message: String,
    val summary: String,
    val replies: List<String>,
    val status: LeadStatus = LeadStatus.NEW,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AiClassificationResult(
    val isClientLead: Boolean,
    val summary: String,
    val replies: List<String>,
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
