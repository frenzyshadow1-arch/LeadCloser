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

data class MediaAsset(
    val id: String,
    val prompt: String,
    val category: String,
    val style: String,
    val aspect: String,
    val filePath: String,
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
    val isFree: Boolean = false
)

data class AppAction(
    val action: String,
    val value: String = "",
    val prompt: String = "",
    val style: String = "",
    val aspect: String = ""
)

data class RemoteQuotaSnapshot(
    val isAutoDetected: Boolean = false,
    val source: String = "",
    val remainingTokens: Long? = null,
    val limitTokens: Long? = null,
    val remainingRequests: Long? = null,
    val balanceLabel: String = "",
    val updatedAtMs: Long = 0L
)

data class AppSettings(
    val apiBaseUrl: String = "",
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL,
    val demoUrl: String = DEFAULT_DEMO_URL,
    val ownHandles: String = "",
    val pricingInfo: String = "",
    val pauseOnLowQuota: Boolean = true,
    val detectedProvider: String = "",
    val activeProfileId: String = "",
    val freeModelsOnly: Boolean = false,
    val thinkMode: Boolean = false,
    val replyDelaySeconds: Int = 0,
    val autoQueueDelayedReply: Boolean = false,
    val imageProvider: String = IMAGE_PROVIDER_HF,
    val hfToken: String = "",
    val cloudflareAccountId: String = "",
    val cloudflareApiToken: String = "",
    val customImageModel: String = ""
) {
    fun parsedOwnHandles(): List<String> =
        ownHandles.split(",", "\n")
            .map { it.trim().removePrefix("@").trim() }
            .filter { it.isNotEmpty() }

    fun hasDedicatedImageProviderConfigured(): Boolean = when (imageProvider) {
        IMAGE_PROVIDER_HF -> hfToken.isNotBlank()
        IMAGE_PROVIDER_CLOUDFLARE -> cloudflareAccountId.isNotBlank() && cloudflareApiToken.isNotBlank()
        IMAGE_PROVIDER_OPENAI -> apiBaseUrl.isNotBlank()
        else -> hfToken.isNotBlank() || (cloudflareAccountId.isNotBlank() && cloudflareApiToken.isNotBlank())
    }

    companion object {
        const val DEFAULT_MODEL = "qwen/qwen4-35b-a3b-uncensored"
        const val DEFAULT_DEMO_URL = "https://meeras-boutique-demo.netlify.app/"
        const val IMAGE_PROVIDER_HF = "hf"
        const val IMAGE_PROVIDER_CLOUDFLARE = "cloudflare"
        const val IMAGE_PROVIDER_OPENAI = "openai"
        val IMAGE_PROVIDERS = listOf(
            IMAGE_PROVIDER_HF to "Hugging Face",
            IMAGE_PROVIDER_CLOUDFLARE to "Cloudflare AI",
            IMAGE_PROVIDER_OPENAI to "OpenAI-Compatible"
        )
        val REPLY_DELAY_OPTIONS = listOf(0, 15, 30, 60, 120)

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
    val timestampMs: Long = System.currentTimeMillis()
)

data class AiChatResult(
    val content: String,
    val usage: TokenUsage = TokenUsage(),
    val actions: List<AppAction> = emptyList(),
    val remoteQuota: RemoteQuotaSnapshot? = null,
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
            url.contains("inferway") -> return "Inferway"
            url.contains("openrouter.ai") -> return "OpenRouter"
            url.contains("groq.com") -> return "Groq"
            url.contains("generativelanguage.googleapis.com") || url.contains("gemini") -> return "Gemini"
            url.contains("api.openai.com") -> return "OpenAI"
            url.contains("anthropic.com") -> return "Anthropic"
            url.contains("together.xyz") || url.contains("together.ai") -> return "Together"
            url.contains("fireworks.ai") -> return "Fireworks"
            url.contains("deepseek.com") -> return "DeepSeek"
            url.contains("mistral.ai") -> return "Mistral"
            url.contains("cerebras.ai") -> return "Cerebras"
            url.contains("nvidia.com") -> return "NVIDIA"
            url.contains("huggingface.co") -> return "HuggingFace"
            url.contains("ollama") || url.contains("localhost") || url.contains("127.0.0.1") -> return "Local"
        }

        when {
            key.startsWith("sk-or-") -> return "OpenRouter"
            key.startsWith("gsk_") -> return "Groq"
            key.startsWith("AIza") -> return "Gemini"
            key.startsWith("sk-ant-") -> return "Anthropic"
            key.startsWith("fw_") -> return "Fireworks"
            key.startsWith("nvapi-") -> return "NVIDIA"
            key.startsWith("hf_") -> return "HuggingFace"
            key.startsWith("sk-") && url.isEmpty() -> return "OpenAI"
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
