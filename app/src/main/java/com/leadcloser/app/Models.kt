package com.leadcloser.app

import java.util.Locale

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

enum class ThinkLevel(val label: String, val effortParam: String?, val maxTokens: Int) {
    OFF("Off", null, 900),
    LOW("Low", "low", 1400),
    MED("Med", "medium", 2600),
    HIGH("High", "high", 4096);

    fun next(): ThinkLevel {
        val vals = entries
        return vals[(ordinal + 1) % vals.size]
    }

    companion object {
        fun fromName(value: String?): ThinkLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: OFF
    }
}

enum class BannerType {
    INFO,
    WARNING,
    ERROR
}

data class BannerMessage(
    val text: String,
    val type: BannerType = BannerType.INFO,
    val details: String? = null
)

data class WebSearchSource(
    val title: String,
    val url: String,
    val snippet: String = ""
)

enum class ModelAccessStatus(val badge: String) {
    UNKNOWN(""),
    WORKING("Working"),
    CREDITS_REQUIRED("Credits"),
    NO_ACCESS("No Access"),
    RATE_LIMITED("Rate Limit"),
    ERROR("Error");

    companion object {
        fun fromName(value: String?): ModelAccessStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

data class ProviderPreset(
    val name: String,
    val baseUrl: String
)

data class MediaAsset(
    val id: String,
    val prompt: String,
    val category: String,
    val style: String,
    val aspect: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class DemoAsset(
    val id: String,
    val title: String,
    val html: String,
    val score: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class PendingDirectReply(
    val leadId: String,
    val text: String,
    val secondsRemaining: Int,
    val totalSeconds: Int
)

data class ProviderProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val detectedCompany: String = "Custom"
)

data class ModelInfo(
    val id: String,
    val owner: String = "",
    val isFree: Boolean = false,
    val accessStatus: ModelAccessStatus = ModelAccessStatus.UNKNOWN,
    val profileKey: String = "",
    val contextLength: Int = 128_000,
    val maxOutputTokens: Int = 4_096
)

enum class ChatMode(val label: String) {
    INSTANT("Instant"),
    THINK("Think"),
    DEEP_THINK("Deep Thinking"),
    RESEARCH("Research");

    companion object {
        fun fromName(value: String?): ChatMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: INSTANT
    }
}

data class PluginConnector(
    val id: String,
    val name: String,
    val kind: String = "github", // github | gdrive | webhook | custom
    val endpointUrl: String = "",
    val repoOrResource: String = "",
    val token: String = "",
    val enabled: Boolean = true
)

data class AppAction(
    val action: String,
    val value: String = "",
    val prompt: String = "",
    val style: String = "",
    val aspect: String = "",
    val sender: String = "",
    val delaySeconds: Int = -1
)

data class RemoteQuotaSnapshot(
    val isAutoDetected: Boolean = false,
    val source: String = "",
    val remainingTokens: Long? = null,
    val limitTokens: Long? = null,
    val remainingRequests: Long? = null,
    val limitRequests: Long? = null,
    val balanceLabel: String = "",
    val updatedAtMs: Long = 0L
)

data class ProfileQuotaStats(
    val profileKey: String,
    val usedTokens: Long = 0L,
    val todayUsedTokens: Long = 0L,
    val lastUsageDate: String = "",
    val totalRequests: Int = 0,
    val remainingTokens: Long? = null,
    val limitTokens: Long? = null,
    val remainingRequests: Long? = null,
    val limitRequests: Long? = null,
    val balanceLabel: String = "",
    val updatedAtMs: Long = 0L
) {
    fun hasRemoteLimit(): Boolean =
        remainingTokens != null || remainingRequests != null || balanceLabel.isNotBlank()

    fun smartPillLabel(fallbackTotalQuota: Long = QuotaStats.DEFAULT_TOTAL_QUOTA): String = when {
        balanceLabel.isNotBlank() -> balanceLabel
        remainingTokens != null -> "${QuotaStats.formatCompact(remainingTokens)} left"
        remainingRequests != null -> "${remainingRequests} req left"
        else -> "${QuotaStats.formatCompact(usedTokens)} used"
    }
}

data class AppSettings(
    val apiBaseUrl: String = "",
    val apiKey: String = "",
    val model: String = AUTO_MODEL_ID,
    val demoUrl: String = DEFAULT_DEMO_URL,
    val ownHandles: String = "",
    val pricingInfo: String = "",
    val pauseOnLowQuota: Boolean = true,
    val detectedProvider: String = "",
    val activeProfileId: String = "",
    val freeModelsOnly: Boolean = false,
    val thinkMode: Boolean = false,
    val thinkLevel: ThinkLevel = ThinkLevel.OFF,
    val chatMode: ChatMode = ChatMode.INSTANT,
    val replyDelaySeconds: Int = 0,
    val autoQueueDelayedReply: Boolean = false,
    val imageProvider: String = IMAGE_PROVIDER_HF,
    val hfToken: String = "",
    val cloudflareAccountId: String = "",
    val cloudflareApiToken: String = "",
    val customImageModel: String = "",
    val useCloudMic: Boolean = false,
    val useCloudTts: Boolean = true,
    val useOfflineTtsFallback: Boolean = false,
    val ttsLanguage: String = "hi-IN",
    val ttsSpeed: Float = 1.0f,
    val ttsBaseUrl: String = "",
    val ttsApiKey: String = "",
    val ttsModel: String = "tts-1",
    val ttsVoice: String = "alloy",
    val searchProviderUrl: String = "",
    val searchApiKey: String = "",
    val personalBlocklist: String = "",
    val clientKeywords: String = "",
    val groupWhitelist: String = "",
    val confirmBeforeSend: Boolean = true
) {
    fun parsedOwnHandles(): List<String> =
        ownHandles.split(",", "\n")
            .map { it.trim().removePrefix("@").trim() }
            .filter { it.isNotEmpty() }

    fun activeProfileKey(): String =
        activeProfileId.ifBlank {
            apiBaseUrl.trim().trimEnd('/').lowercase(Locale.US).ifBlank { "default" }
        }

    fun hasDedicatedImageProviderConfigured(): Boolean = when (imageProvider) {
        IMAGE_PROVIDER_HF -> hfToken.isNotBlank()
        IMAGE_PROVIDER_CLOUDFLARE -> cloudflareAccountId.isNotBlank() && cloudflareApiToken.isNotBlank()
        IMAGE_PROVIDER_OPENAI -> apiBaseUrl.isNotBlank()
        else -> hfToken.isNotBlank() || (cloudflareAccountId.isNotBlank() && cloudflareApiToken.isNotBlank())
    }

    companion object {
        const val AUTO_MODEL_ID = "auto"
        const val DEFAULT_MODEL = "qwen/qwen4-35b-a3b-uncensored"
        const val DEFAULT_DEMO_URL = "https://meeras-boutique-demo.netlify.app/"
        const val IMAGE_PROVIDER_HF = "hf"
        const val IMAGE_PROVIDER_CLOUDFLARE = "cloudflare"
        const val IMAGE_PROVIDER_OPENAI = "openai"

        val PROVIDER_PRESETS = listOf(
            ProviderPreset("Dahl", "https://inference.dahl.global/v1"),
            ProviderPreset("Inferway", "https://api.inferway.ai/v1"),
            ProviderPreset("Malibu", "https://api.malibu.tech/v1"),
            ProviderPreset("Groq", "https://api.groq.com/openai/v1"),
            ProviderPreset("Cerebras", "https://api.cerebras.ai/v1"),
            ProviderPreset("Gemini", "https://generativelanguage.googleapis.com/v1beta/openai"),
            ProviderPreset("Custom", "")
        )

        val IMAGE_PROVIDERS = listOf(
            IMAGE_PROVIDER_HF to "Hugging Face",
            IMAGE_PROVIDER_CLOUDFLARE to "Cloudflare AI",
            IMAGE_PROVIDER_OPENAI to "OpenAI-Compatible"
        )
        val REPLY_DELAY_OPTIONS = listOf(0, 10, 15, 30, 60, 120)
        val TTS_LANGUAGES = listOf("hi-IN" to "Hindi (hi-IN)", "en-IN" to "English (en-IN)")

        fun formatDelayLabel(seconds: Int): String = when (seconds) {
            0 -> "Instant (0s)"
            120 -> "2m"
            else -> "${seconds}s"
        }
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
                tokens >= 1_000_000L -> String.format(Locale.US, "%.2fM", tokens / 1_000_000.0)
                tokens >= 1_000L -> String.format(Locale.US, "%.1fK", tokens / 1_000.0)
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
    val remoteQuota: RemoteQuotaSnapshot? = null,
    val usedModel: String = "",
    val usedProvider: String = "",
    val error: String? = null
)

data class ChatMessage(
    val id: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val totalTokens: Int = 0,
    val appliedActions: List<String> = emptyList(),
    val imagePath: String = "",
    val imageAssetId: String = "",
    val audioPath: String = "",
    val usedModel: String = "",
    val usedProvider: String = "",
    val modeTag: String = "",
    val errorText: String = "",
    val failedPrompt: String = "",
    val sources: List<WebSearchSource> = emptyList(),
    val warningTag: String = "",
    val isStreaming: Boolean = false,
    val isCutOff: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ChatSession(
    val id: String,
    val title: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val messageCount: Int = 0
)

data class AiChatResult(
    val content: String,
    val usage: TokenUsage = TokenUsage(),
    val actions: List<AppAction> = emptyList(),
    val remoteQuota: RemoteQuotaSnapshot? = null,
    val usedModel: String = "",
    val usedProvider: String = "",
    val sources: List<WebSearchSource> = emptyList(),
    val warningTag: String = "",
    val finishReason: String = "",
    val error: String? = null
)

data class SyncResult(
    val detectedProvider: String,
    val models: List<ModelInfo>,
    val remoteQuota: RemoteQuotaSnapshot? = null,
    val error: String? = null
)

object ProviderDetector {
    fun detectCompany(
        baseUrl: String,
        apiKey: String = "",
        models: List<ModelInfo> = emptyList()
    ): String {
        val url = baseUrl.trim().lowercase(Locale.US)
        val key = apiKey.trim()

        when {
            url.contains("dahl.global") -> return "Dahl"
            url.contains("inferway") -> return "Inferway"
            url.contains("malibu.tech") -> return "Malibu"
            url.contains("groq.com") -> return "Groq"
            url.contains("cerebras.ai") -> return "Cerebras"
            url.contains("generativelanguage.googleapis.com") || url.contains("gemini") -> return "Gemini"
            url.contains("openrouter.ai") -> return "OpenRouter"
            url.contains("api.openai.com") -> return "OpenAI"
            url.contains("ollama") || url.contains("localhost") || url.contains("127.0.0.1") -> return "Local"
        }

        when {
            key.startsWith("gsk_") -> return "Groq"
            key.startsWith("AIza") -> return "Gemini"
            key.startsWith("sk-or-") -> return "OpenRouter"
        }

        val topOwner = models
            .map { it.owner.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        if (!topOwner.isNullOrBlank()) {
            return topOwner.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
            }.take(18)
        }

        if (url.isNotEmpty()) {
            val host = url
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
                .substringBefore(":")
                .removePrefix("api.")
                .removePrefix("inference.")
                .substringBefore(".")
            if (host.isNotBlank()) {
                return host.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
                }.take(18)
            }
        }

        return "Custom"
    }
}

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
