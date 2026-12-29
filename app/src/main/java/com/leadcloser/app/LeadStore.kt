package com.leadcloser.app

import android.app.PendingIntent
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object LeadStore {
    private const val PREFS_NAME = "lead_closer_prefs"
    private const val KEY_LEADS = "leads_json"
    private const val KEY_DEDUPE = "dedupe_json"
    private const val KEY_CHAT = "chat_history_json"
    private const val KEY_CHAT_SESSIONS = "chat_sessions_meta_json"
    private const val KEY_ACTIVE_SESSION = "active_chat_session_id"
    private const val KEY_SESSION_PREFIX = "chat_session_msgs_"
    private const val KEY_PROFILES = "provider_profiles_json"
    private const val KEY_MODELS = "synced_models_json"
    private const val KEY_REMOTE_QUOTA = "remote_quota_json"
    private const val KEY_PROFILE_QUOTAS = "profile_quotas_json"
    private const val KEY_MEDIA = "media_library_json"
    private const val KEY_DEMOS = "saved_demos_json"

    private const val KEY_API_BASE_URL = "api_base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_DEMO_URL = "demo_url"
    private const val KEY_OWN_HANDLES = "own_handles"
    private const val KEY_PRICING_INFO = "pricing_info"
    private const val KEY_PAUSE_LOW_QUOTA = "pause_low_quota"
    private const val KEY_DETECTED_PROVIDER = "detected_provider"
    private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
    private const val KEY_FREE_MODELS_ONLY = "free_models_only"
    private const val KEY_THINK_MODE = "think_mode"
    private const val KEY_REPLY_DELAY_SECONDS = "reply_delay_seconds"
    private const val KEY_AUTO_QUEUE_REPLY = "auto_queue_delayed_reply"
    private const val KEY_IMAGE_PROVIDER = "image_provider"
    private const val KEY_HF_TOKEN = "hf_token"
    private const val KEY_CF_ACCOUNT_ID = "cf_account_id"
    private const val KEY_CF_API_TOKEN = "cf_api_token"
    private const val KEY_CUSTOM_IMAGE_MODEL = "custom_image_model"
    private const val KEY_TTS_BASE_URL = "tts_base_url"
    private const val KEY_TTS_API_KEY = "tts_api_key"
    private const val KEY_TTS_MODEL = "tts_model"
    private const val KEY_TTS_VOICE = "tts_voice"
    private const val KEY_THINK_LEVEL = "think_level"
    private const val KEY_CHAT_MODE = "chat_mode"
    private const val KEY_USE_CLOUD_MIC = "use_cloud_mic"
    private const val KEY_USE_CLOUD_TTS = "use_cloud_tts"
    private const val KEY_USE_OFFLINE_TTS_FALLBACK = "use_offline_tts_fallback"
    private const val KEY_TTS_LANGUAGE = "tts_language"
    private const val KEY_TTS_SPEED = "tts_speed"
    private const val KEY_SEARCH_PROVIDER_URL = "search_provider_url"
    private const val KEY_SEARCH_API_KEY = "search_api_key"
    private const val KEY_PERSONAL_BLOCKLIST = "personal_blocklist"
    private const val KEY_CLIENT_KEYWORDS = "client_keywords"
    private const val KEY_GROUP_WHITELIST = "group_whitelist"
    private const val KEY_CONNECTORS = "plugin_connectors_json"
    private const val KEY_CONFIRM_BEFORE_SEND = "confirm_before_send"

    private const val KEY_TOTAL_QUOTA = "quota_total"
    private const val KEY_USED_TOKENS = "quota_used"
    private const val KEY_TODAY_USED_TOKENS = "quota_today_used"
    private const val KEY_LAST_USAGE_DATE = "quota_last_date"
    private const val KEY_TOTAL_REQUESTS = "quota_total_requests"

    private const val DEDUPE_WINDOW_MS = 60_000L
    private const val MAX_LEADS = 200
    private const val MAX_MESSAGE_HISTORY = 6
    private const val MAX_CHAT_MESSAGES = 60

    private val lock = Any()
    private val pendingIntents = ConcurrentHashMap<String, PendingIntent>()

    private val _leadsFlow = MutableStateFlow<List<LeadItem>>(emptyList())
    val leadsFlow: StateFlow<List<LeadItem>> = _leadsFlow.asStateFlow()

    private val _quotaFlow = MutableStateFlow(QuotaStats())
    val quotaFlow: StateFlow<QuotaStats> = _quotaFlow.asStateFlow()

    private val _remoteQuotaFlow = MutableStateFlow<RemoteQuotaSnapshot?>(null)
    val remoteQuotaFlow: StateFlow<RemoteQuotaSnapshot?> = _remoteQuotaFlow.asStateFlow()

    private val _profileQuotasFlow = MutableStateFlow<Map<String, ProfileQuotaStats>>(emptyMap())
    val profileQuotasFlow: StateFlow<Map<String, ProfileQuotaStats>> = _profileQuotasFlow.asStateFlow()

    private val _chatFlow = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _sessionsFlow = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessionsFlow: StateFlow<List<ChatSession>> = _sessionsFlow.asStateFlow()
    private val _activeSessionIdFlow = MutableStateFlow("default")
    val activeSessionIdFlow: StateFlow<String> = _activeSessionIdFlow.asStateFlow()
    val chatFlow: StateFlow<List<ChatMessage>> = _chatFlow.asStateFlow()

    private val _profilesFlow = MutableStateFlow<List<ProviderProfile>>(emptyList())
    private val _connectorsFlow = MutableStateFlow<List<PluginConnector>>(emptyList())
    val connectorsFlow: StateFlow<List<PluginConnector>> = _connectorsFlow.asStateFlow()
    val profilesFlow: StateFlow<List<ProviderProfile>> = _profilesFlow.asStateFlow()

    private val _modelsFlow = MutableStateFlow<List<ModelInfo>>(emptyList())
    val modelsFlow: StateFlow<List<ModelInfo>> = _modelsFlow.asStateFlow()

    private val _mediaFlow = MutableStateFlow<List<MediaAsset>>(emptyList())
    val mediaFlow: StateFlow<List<MediaAsset>> = _mediaFlow.asStateFlow()

    private val _demosFlow = MutableStateFlow<List<DemoAsset>>(emptyList())
    val demosFlow: StateFlow<List<DemoAsset>> = _demosFlow.asStateFlow()

    private val _settingsFlow = MutableStateFlow(AppSettings())
    val settingsFlow: StateFlow<AppSettings> = _settingsFlow.asStateFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- PendingIntent in-memory cache ---
    fun putPendingIntent(leadId: String, intent: PendingIntent?) {
        if (intent != null) pendingIntents[leadId] = intent
    }

    fun getPendingIntent(leadId: String): PendingIntent? = pendingIntents[leadId]

    fun removePendingIntent(leadId: String) {
        pendingIntents.remove(leadId)
    }

    // --- Settings ---
    fun loadSettings(context: Context): AppSettings {
        val p = prefs(context)
        val baseUrl = p.getString(KEY_API_BASE_URL, "")?.trim().orEmpty()
        val apiKey = p.getString(KEY_API_KEY, "")?.trim().orEmpty()
        val storedProvider = p.getString(KEY_DETECTED_PROVIDER, "")?.trim().orEmpty()
        val detected = storedProvider.ifEmpty {
            if (baseUrl.isNotEmpty() || apiKey.isNotEmpty()) {
                ProviderDetector.detectCompany(baseUrl, apiKey)
            } else {
                ""
            }
        }
        val settings = AppSettings(
            apiBaseUrl = baseUrl,
            apiKey = apiKey,
            model = p.getString(KEY_MODEL, AppSettings.AUTO_MODEL_ID)?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: AppSettings.AUTO_MODEL_ID,
            demoUrl = p.getString(KEY_DEMO_URL, AppSettings.DEFAULT_DEMO_URL)?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: AppSettings.DEFAULT_DEMO_URL,
            ownHandles = p.getString(KEY_OWN_HANDLES, "")?.trim().orEmpty(),
            pricingInfo = p.getString(KEY_PRICING_INFO, "")?.trim().orEmpty(),
            pauseOnLowQuota = p.getBoolean(KEY_PAUSE_LOW_QUOTA, true),
            detectedProvider = detected,
            activeProfileId = p.getString(KEY_ACTIVE_PROFILE_ID, "")?.trim().orEmpty(),
            freeModelsOnly = p.getBoolean(KEY_FREE_MODELS_ONLY, false),
            thinkMode = p.getBoolean(KEY_THINK_MODE, false),
            replyDelaySeconds = p.getInt(KEY_REPLY_DELAY_SECONDS, 0),
            autoQueueDelayedReply = p.getBoolean(KEY_AUTO_QUEUE_REPLY, false),
            imageProvider = p.getString(KEY_IMAGE_PROVIDER, AppSettings.IMAGE_PROVIDER_HF)?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: AppSettings.IMAGE_PROVIDER_HF,
            hfToken = p.getString(KEY_HF_TOKEN, "")?.trim().orEmpty(),
            cloudflareAccountId = p.getString(KEY_CF_ACCOUNT_ID, "")?.trim().orEmpty(),
            cloudflareApiToken = p.getString(KEY_CF_API_TOKEN, "")?.trim().orEmpty(),
            customImageModel = p.getString(KEY_CUSTOM_IMAGE_MODEL, "")?.trim().orEmpty(),
            ttsBaseUrl = p.getString(KEY_TTS_BASE_URL, "")?.trim().orEmpty(),
            ttsApiKey = p.getString(KEY_TTS_API_KEY, "")?.trim().orEmpty(),
            ttsModel = p.getString(KEY_TTS_MODEL, "tts-1")?.trim().takeUnless { it.isNullOrEmpty() } ?: "tts-1",
            ttsVoice = p.getString(KEY_TTS_VOICE, "alloy")?.trim().takeUnless { it.isNullOrEmpty() } ?: "alloy",
            thinkLevel = ThinkLevel.fromName(p.getString(KEY_THINK_LEVEL, if (p.getBoolean(KEY_THINK_MODE, false)) ThinkLevel.LOW.name else ThinkLevel.OFF.name)),
            useCloudMic = p.getBoolean(KEY_USE_CLOUD_MIC, false),
            useCloudTts = p.getBoolean(KEY_USE_CLOUD_TTS, true),
            useOfflineTtsFallback = p.getBoolean(KEY_USE_OFFLINE_TTS_FALLBACK, false),
            ttsLanguage = p.getString(KEY_TTS_LANGUAGE, "hi-IN")?.trim().takeUnless { it.isNullOrEmpty() } ?: "hi-IN",
            ttsSpeed = p.getFloat(KEY_TTS_SPEED, 1.0f).coerceIn(0.85f, 1.2f),
            searchProviderUrl = p.getString(KEY_SEARCH_PROVIDER_URL, "")?.trim().orEmpty(),
            searchApiKey = p.getString(KEY_SEARCH_API_KEY, "")?.trim().orEmpty()
        )
        _settingsFlow.value = settings
        return settings
    }

    fun saveSettings(context: Context, settings: AppSettings): AppSettings {
        val provider = settings.detectedProvider.ifBlank {
            if (settings.apiBaseUrl.isNotBlank() || settings.apiKey.isNotBlank()) {
                ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey)
            } else {
                ""
            }
        }
        val normalized = settings.copy(
            apiBaseUrl = settings.apiBaseUrl.trim(),
            apiKey = settings.apiKey.trim(),
            model = settings.model.trim().ifEmpty { AppSettings.AUTO_MODEL_ID },
            demoUrl = settings.demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL },
            ownHandles = settings.ownHandles.trim(),
            pricingInfo = settings.pricingInfo.trim(),
            detectedProvider = provider,
            replyDelaySeconds = settings.replyDelaySeconds.coerceIn(0, 120),
            imageProvider = settings.imageProvider.trim().ifEmpty { AppSettings.IMAGE_PROVIDER_HF },
            hfToken = settings.hfToken.trim(),
            cloudflareAccountId = settings.cloudflareAccountId.trim(),
            cloudflareApiToken = settings.cloudflareApiToken.trim(),
            customImageModel = settings.customImageModel.trim(),
            ttsBaseUrl = settings.ttsBaseUrl.trim(),
            ttsApiKey = settings.ttsApiKey.trim(),
            ttsModel = settings.ttsModel.trim().ifEmpty { "tts-1" },
            ttsVoice = settings.ttsVoice.trim().ifEmpty { "alloy" },
            thinkMode = settings.thinkLevel != ThinkLevel.OFF,
            ttsLanguage = settings.ttsLanguage.trim().ifEmpty { "hi-IN" },
            ttsSpeed = settings.ttsSpeed.coerceIn(0.85f, 1.2f),
            searchProviderUrl = settings.searchProviderUrl.trim(),
            searchApiKey = settings.searchApiKey.trim()
        )
        prefs(context).edit()
            .putString(KEY_API_BASE_URL, normalized.apiBaseUrl)
            .putString(KEY_API_KEY, normalized.apiKey)
            .putString(KEY_MODEL, normalized.model)
            .putString(KEY_DEMO_URL, normalized.demoUrl)
            .putString(KEY_OWN_HANDLES, normalized.ownHandles)
            .putString(KEY_PRICING_INFO, normalized.pricingInfo)
            .putBoolean(KEY_PAUSE_LOW_QUOTA, normalized.pauseOnLowQuota)
            .putString(KEY_DETECTED_PROVIDER, normalized.detectedProvider)
            .putString(KEY_ACTIVE_PROFILE_ID, normalized.activeProfileId)
            .putBoolean(KEY_FREE_MODELS_ONLY, normalized.freeModelsOnly)
            .putBoolean(KEY_THINK_MODE, normalized.thinkMode)
            .putString(KEY_THINK_LEVEL, normalized.thinkLevel.name)
            .putInt(KEY_REPLY_DELAY_SECONDS, normalized.replyDelaySeconds)
            .putBoolean(KEY_AUTO_QUEUE_REPLY, normalized.autoQueueDelayedReply)
            .putString(KEY_IMAGE_PROVIDER, normalized.imageProvider)
            .putString(KEY_HF_TOKEN, normalized.hfToken)
            .putString(KEY_CF_ACCOUNT_ID, normalized.cloudflareAccountId)
            .putString(KEY_CF_API_TOKEN, normalized.cloudflareApiToken)
            .putString(KEY_CUSTOM_IMAGE_MODEL, normalized.customImageModel)
            .putString(KEY_TTS_BASE_URL, normalized.ttsBaseUrl)
            .putString(KEY_TTS_API_KEY, normalized.ttsApiKey)
            .putString(KEY_TTS_MODEL, normalized.ttsModel)
            .putString(KEY_TTS_VOICE, normalized.ttsVoice)
            .putBoolean(KEY_USE_CLOUD_MIC, normalized.useCloudMic)
            .putBoolean(KEY_USE_CLOUD_TTS, normalized.useCloudTts)
            .putString(KEY_TTS_LANGUAGE, normalized.ttsLanguage)
            .putFloat(KEY_TTS_SPEED, normalized.ttsSpeed)
            .putString(KEY_SEARCH_PROVIDER_URL, normalized.searchProviderUrl)
            .putString(KEY_SEARCH_API_KEY, normalized.searchApiKey)
            .apply()
        _settingsFlow.value = normalized
        return normalized
    }

    // --- Per-Key / Per-Profile Quota Tracker ---
    fun refreshProfileQuotas(context: Context): Map<String, ProfileQuotaStats> {
        val loaded = synchronized(lock) { readProfileQuotasLocked(context) }
        _profileQuotasFlow.value = loaded
        return loaded
    }

    fun recordProfileUsage(
        context: Context,
        profileKey: String,
        tokens: Int,
        remoteQuota: RemoteQuotaSnapshot? = null
    ) {
        val key = profileKey.ifBlank { "default" }
        val safeTokens = tokens.coerceAtLeast(0).toLong()
        val updated = synchronized(lock) {
            val map = readProfileQuotasLocked(context).toMutableMap()
            val today = todayDateKey()
            val cur = map[key] ?: ProfileQuotaStats(profileKey = key, lastUsageDate = today)
            val newToday = if (cur.lastUsageDate == today) cur.todayUsedTokens + safeTokens else safeTokens
            map[key] = cur.copy(
                usedTokens = cur.usedTokens + safeTokens,
                todayUsedTokens = newToday,
                lastUsageDate = today,
                totalRequests = cur.totalRequests + (if (safeTokens > 0 || remoteQuota != null) 1 else 0),
                remainingTokens = remoteQuota?.remainingTokens ?: cur.remainingTokens,
                limitTokens = remoteQuota?.limitTokens ?: cur.limitTokens,
                remainingRequests = remoteQuota?.remainingRequests ?: cur.remainingRequests,
                limitRequests = remoteQuota?.limitRequests ?: cur.limitRequests,
                balanceLabel = remoteQuota?.balanceLabel?.takeIf { it.isNotBlank() } ?: cur.balanceLabel,
                updatedAtMs = System.currentTimeMillis()
            )
            writeProfileQuotasLocked(context, map)
            map
        }
        _profileQuotasFlow.value = updated
    }

    fun resetProfileQuota(context: Context, profileKey: String) {
        val key = profileKey.ifBlank { "default" }
        val updated = synchronized(lock) {
            val map = readProfileQuotasLocked(context).toMutableMap()
            map[key] = ProfileQuotaStats(profileKey = key, lastUsageDate = todayDateKey())
            writeProfileQuotasLocked(context, map)
            map
        }
        _profileQuotasFlow.value = updated
    }

    private fun readProfileQuotasLocked(context: Context): Map<String, ProfileQuotaStats> {
        val raw = prefs(context).getString(KEY_PROFILE_QUOTAS, "{}") ?: "{}"
        val root = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        val today = todayDateKey()
        val map = mutableMapOf<String, ProfileQuotaStats>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val obj = root.optJSONObject(k) ?: continue
            val lastDate = obj.optString("lastUsageDate", "")
            val todayUsed = if (lastDate == today) obj.optLong("todayUsedTokens", 0L) else 0L
            map[k] = ProfileQuotaStats(
                profileKey = k,
                usedTokens = obj.optLong("usedTokens", 0L),
                todayUsedTokens = todayUsed,
                lastUsageDate = today,
                totalRequests = obj.optInt("totalRequests", 0),
                remainingTokens = if (obj.has("remainingTokens")) obj.optLong("remainingTokens") else null,
                limitTokens = if (obj.has("limitTokens")) obj.optLong("limitTokens") else null,
                remainingRequests = if (obj.has("remainingRequests")) obj.optLong("remainingRequests") else null,
                limitRequests = if (obj.has("limitRequests")) obj.optLong("limitRequests") else null,
                balanceLabel = obj.optString("balanceLabel", ""),
                updatedAtMs = obj.optLong("updatedAtMs", 0L)
            )
        }
        return map
    }

    private fun writeProfileQuotasLocked(context: Context, map: Map<String, ProfileQuotaStats>) {
        val root = JSONObject()
        map.forEach { (k, s) ->
            val obj = JSONObject()
                .put("usedTokens", s.usedTokens)
                .put("todayUsedTokens", s.todayUsedTokens)
                .put("lastUsageDate", s.lastUsageDate)
                .put("totalRequests", s.totalRequests)
                .put("balanceLabel", s.balanceLabel)
                .put("updatedAtMs", s.updatedAtMs)
            s.remainingTokens?.let { obj.put("remainingTokens", it) }
            s.limitTokens?.let { obj.put("limitTokens", it) }
            s.remainingRequests?.let { obj.put("remainingRequests", it) }
            s.limitRequests?.let { obj.put("limitRequests", it) }
            root.put(k, obj)
        }
        prefs(context).edit().putString(KEY_PROFILE_QUOTAS, root.toString()).apply()
    }

    // --- Saved HTML Demos ---
    fun refreshDemos(context: Context): List<DemoAsset> {
        val loaded = synchronized(lock) { readDemosLocked(context) }
        _demosFlow.value = loaded
        return loaded
    }

    fun saveDemo(context: Context, demo: DemoAsset) {
        val updated = synchronized(lock) {
            val current = readDemosLocked(context).toMutableList()
            current.removeAll { it.id == demo.id }
            current.add(0, demo)
            val trimmed = current.take(40)
            writeDemosLocked(context, trimmed)
            trimmed
        }
        _demosFlow.value = updated
    }

    fun deleteDemo(context: Context, demoId: String) {
        val updated = synchronized(lock) {
            val next = readDemosLocked(context).filterNot { it.id == demoId }
            writeDemosLocked(context, next)
            next
        }
        _demosFlow.value = updated
    }

    private fun readDemosLocked(context: Context): List<DemoAsset> {
        val raw = prefs(context).getString(KEY_DEMOS, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val list = ArrayList<DemoAsset>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val html = obj.optString("html")
            if (html.isBlank()) continue
            list.add(
                DemoAsset(
                    id = obj.optString("id"),
                    title = obj.optString("title", "Demo Site"),
                    html = html,
                    score = obj.optInt("score", 0),
                    createdAt = obj.optLong("createdAt", 0L)
                )
            )
        }
        return list.sortedByDescending { it.createdAt }
    }

    private fun writeDemosLocked(context: Context, demos: List<DemoAsset>) {
        val arr = JSONArray()
        demos.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("title", d.title)
                    .put("html", d.html)
                    .put("score", d.score)
                    .put("createdAt", d.createdAt)
            )
        }
        prefs(context).edit().putString(KEY_DEMOS, arr.toString()).apply()
    }

    // --- Media Library ---
    fun refreshMedia(context: Context): List<MediaAsset> {
        val loaded = synchronized(lock) { readMediaLocked(context) }
        _mediaFlow.value = loaded
        return loaded
    }

    fun addMedia(context: Context, asset: MediaAsset) {
        val updated = synchronized(lock) {
            val current = readMediaLocked(context).toMutableList()
            current.add(0, asset)
            writeMediaLocked(context, current)
            current
        }
        _mediaFlow.value = updated
    }

    fun deleteMedia(context: Context, assetId: String) {
        val updated = synchronized(lock) {
            val current = readMediaLocked(context)
            val target = current.firstOrNull { it.id == assetId }
            if (target != null && target.filePath.isNotBlank()) {
                runCatching { File(target.filePath).delete() }
            }
            val next = current.filterNot { it.id == assetId }
            writeMediaLocked(context, next)
            next
        }
        _mediaFlow.value = updated
    }

    private fun readMediaLocked(context: Context): List<MediaAsset> {
        val raw = prefs(context).getString(KEY_MEDIA, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val list = ArrayList<MediaAsset>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val path = obj.optString("filePath")
            if (path.isBlank() || !File(path).exists()) continue
            list.add(
                MediaAsset(
                    id = obj.optString("id"),
                    prompt = obj.optString("prompt"),
                    category = obj.optString("category", "AI Generated"),
                    style = obj.optString("style", "Boutique Product"),
                    aspect = obj.optString("aspect", "3:4"),
                    filePath = path,
                    createdAt = obj.optLong("createdAt", 0L)
                )
            )
        }
        return list.sortedByDescending { it.createdAt }
    }

    private fun writeMediaLocked(context: Context, assets: List<MediaAsset>) {
        val arr = JSONArray()
        assets.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("prompt", a.prompt)
                    .put("category", a.category)
                    .put("style", a.style)
                    .put("aspect", a.aspect)
                    .put("filePath", a.filePath)
                    .put("createdAt", a.createdAt)
            )
        }
        prefs(context).edit().putString(KEY_MEDIA, arr.toString()).apply()
    }

    // --- Business Profile Export/Import (strictly NO API keys) ---
    fun exportBusinessProfileJson(context: Context): String {
        val s = loadSettings(context)
        return JSONObject()
            .put("demoUrl", s.demoUrl)
            .put("ownHandles", s.ownHandles)
            .put("pricingInfo", s.pricingInfo)
            .toString(2)
    }

    fun importBusinessProfileJson(context: Context, rawJson: String): Result<AppSettings> = runCatching {
        val obj = JSONObject(rawJson.trim())
        val current = loadSettings(context)
        val demoUrl = obj.optString("demoUrl", current.demoUrl).trim()
            .ifEmpty { AppSettings.DEFAULT_DEMO_URL }
        val ownHandles = obj.optString("ownHandles", current.ownHandles).trim()
        val pricingInfo = obj.optString("pricingInfo", current.pricingInfo).trim()
        saveSettings(
            context,
            current.copy(
                demoUrl = demoUrl,
                ownHandles = ownHandles,
                pricingInfo = pricingInfo
            )
        )
    }

    // --- Provider Profiles ---
    fun refreshProfiles(context: Context): List<ProviderProfile> {
        val loaded = synchronized(lock) { readProfilesLocked(context) }
        _profilesFlow.value = loaded
        return loaded
    }

    fun upsertProfile(context: Context, profile: ProviderProfile): ProviderProfile {
        val saved: ProviderProfile
        val updated = synchronized(lock) {
            val current = readProfilesLocked(context).toMutableList()
            val id = profile.id.ifBlank { UUID.randomUUID().toString() }
            val detected = profile.detectedCompany.ifBlank {
                ProviderDetector.detectCompany(profile.baseUrl, profile.apiKey)
            }
            saved = profile.copy(
                id = id,
                name = profile.name.trim().ifEmpty { detected },
                baseUrl = profile.baseUrl.trim(),
                apiKey = profile.apiKey.trim(),
                detectedCompany = detected
            )
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = saved else current.add(0, saved)
            writeProfilesLocked(context, current)
            current
        }
        _profilesFlow.value = updated
        return saved
    }

    fun deleteProfile(context: Context, profileId: String) {
        val updated = synchronized(lock) {
            val current = readProfilesLocked(context).filterNot { it.id == profileId }
            writeProfilesLocked(context, current)
            current
        }
        _profilesFlow.value = updated
        val s = loadSettings(context)
        if (s.activeProfileId == profileId) {
            saveSettings(context, s.copy(activeProfileId = ""))
        }
    }

    private fun readProfilesLocked(context: Context): List<ProviderProfile> {
        val raw = prefs(context).getString(KEY_PROFILES, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val list = ArrayList<ProviderProfile>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                ProviderProfile(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    baseUrl = obj.optString("baseUrl"),
                    apiKey = obj.optString("apiKey"),
                    detectedCompany = obj.optString("detectedCompany", "Custom")
                )
            )
        }
        return list
    }

    private fun writeProfilesLocked(context: Context, profiles: List<ProviderProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("baseUrl", p.baseUrl)
                    .put("apiKey", p.apiKey)
                    .put("detectedCompany", p.detectedCompany)
            )
        }
        prefs(context).edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    // --- Synced Models (verified WORKING first) ---
    fun refreshModels(context: Context): List<ModelInfo> {
        val loaded = synchronized(lock) { readModelsLocked(context) }
        _modelsFlow.value = loaded
        return loaded
    }

    fun saveModels(context: Context, models: List<ModelInfo>) {
        val sorted = sortModels(models)
        synchronized(lock) {
            writeModelsLocked(context, sorted)
        }
        _modelsFlow.value = sorted
    }

    fun mergeModelsForProfile(context: Context, profileKey: String, incoming: List<ModelInfo>) {
        val sorted = synchronized(lock) {
            val existing = readModelsLocked(context)
            val prevStatusById = existing
                .filter { it.profileKey == profileKey }
                .associate { it.id to it.accessStatus }
            val otherProfileModels = existing.filter { it.profileKey != profileKey && it.profileKey.isNotBlank() }
            val updatedForProfile = incoming.map { m ->
                m.copy(
                    profileKey = profileKey,
                    accessStatus = prevStatusById[m.id] ?: m.accessStatus
                )
            }
            val merged = sortModels(updatedForProfile + otherProfileModels)
            writeModelsLocked(context, merged)
            merged
        }
        _modelsFlow.value = sorted
    }

    fun updateModelAccessStatus(
        context: Context,
        modelId: String,
        profileKey: String,
        status: ModelAccessStatus
    ) {
        val updated = synchronized(lock) {
            val current = readModelsLocked(context).map { m ->
                if (m.id == modelId && (m.profileKey == profileKey || m.profileKey.isBlank())) {
                    m.copy(accessStatus = status, profileKey = profileKey)
                } else m
            }
            val sorted = sortModels(current)
            writeModelsLocked(context, sorted)
            sorted
        }
        _modelsFlow.value = updated
    }

    private fun sortModels(models: List<ModelInfo>): List<ModelInfo> =
        models.sortedWith(
            compareByDescending<ModelInfo> { it.accessStatus == ModelAccessStatus.WORKING }
                .thenByDescending { it.isFree }
                .thenBy { it.id.lowercase(Locale.US) }
        )

    private fun readModelsLocked(context: Context): List<ModelInfo> {
        val raw = prefs(context).getString(KEY_MODELS, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val list = ArrayList<ModelInfo>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            if (id.isEmpty()) continue
            list.add(
                ModelInfo(
                    id = id,
                    owner = obj.optString("owner"),
                    isFree = obj.optBoolean("isFree", false),
                    accessStatus = ModelAccessStatus.fromName(obj.optString("accessStatus")),
                    profileKey = obj.optString("profileKey", ""),
                    contextLength = obj.optInt("contextLength", 128_000),
                    maxOutputTokens = obj.optInt("maxOutputTokens", 4_096)
                )
            )
        }
        return sortModels(list)
    }

    private fun writeModelsLocked(context: Context, models: List<ModelInfo>) {
        val arr = JSONArray()
        models.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("owner", m.owner)
                    .put("isFree", m.isFree)
                    .put("accessStatus", m.accessStatus.name)
                    .put("profileKey", m.profileKey)
                    .put("contextLength", m.contextLength)
                    .put("maxOutputTokens", m.maxOutputTokens)
            )
        }
        prefs(context).edit().putString(KEY_MODELS, arr.toString()).apply()
    }

    // --- Remote Auto-Detected Quota ---
    fun refreshRemoteQuota(context: Context): RemoteQuotaSnapshot? {
        val loaded = synchronized(lock) { readRemoteQuotaLocked(context) }
        _remoteQuotaFlow.value = loaded
        return loaded
    }

    fun saveRemoteQuota(context: Context, snapshot: RemoteQuotaSnapshot?) {
        if (snapshot == null || !snapshot.isAutoDetected) return
        synchronized(lock) {
            val obj = JSONObject()
                .put("isAutoDetected", snapshot.isAutoDetected)
                .put("source", snapshot.source)
                .put("balanceLabel", snapshot.balanceLabel)
                .put("updatedAtMs", snapshot.updatedAtMs)
            snapshot.remainingTokens?.let { obj.put("remainingTokens", it) }
            snapshot.limitTokens?.let { obj.put("limitTokens", it) }
            snapshot.remainingRequests?.let { obj.put("remainingRequests", it) }
            snapshot.limitRequests?.let { obj.put("limitRequests", it) }
            prefs(context).edit().putString(KEY_REMOTE_QUOTA, obj.toString()).apply()
        }
        _remoteQuotaFlow.value = snapshot
    }

    fun clearRemoteQuota(context: Context) {
        synchronized(lock) {
            prefs(context).edit().remove(KEY_REMOTE_QUOTA).apply()
        }
        _remoteQuotaFlow.value = null
    }

    private fun readRemoteQuotaLocked(context: Context): RemoteQuotaSnapshot? {
        val raw = prefs(context).getString(KEY_REMOTE_QUOTA, null) ?: return null
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (!obj.optBoolean("isAutoDetected", false)) return null
        return RemoteQuotaSnapshot(
            isAutoDetected = true,
            source = obj.optString("source"),
            remainingTokens = if (obj.has("remainingTokens")) obj.optLong("remainingTokens") else null,
            limitTokens = if (obj.has("limitTokens")) obj.optLong("limitTokens") else null,
            remainingRequests = if (obj.has("remainingRequests")) obj.optLong("remainingRequests") else null,
            limitRequests = if (obj.has("limitRequests")) obj.optLong("limitRequests") else null,
            balanceLabel = obj.optString("balanceLabel"),
            updatedAtMs = obj.optLong("updatedAtMs", 0L)
        )
    }

    // --- Local Quota Manager ---
    fun refreshQuota(context: Context): QuotaStats {
        val stats = synchronized(lock) { readQuotaLocked(context) }
        _quotaFlow.value = stats
        return stats
    }

    fun recordTokenUsage(context: Context, tokens: Int): QuotaStats {
        val safeTokens = tokens.coerceAtLeast(0).toLong()
        val updated = synchronized(lock) {
            val current = readQuotaLocked(context)
            val today = todayDateKey()
            val newToday = if (current.lastUsageDate == today) current.todayUsedTokens + safeTokens else safeTokens
            val next = current.copy(
                usedTokens = current.usedTokens + safeTokens,
                todayUsedTokens = newToday,
                lastUsageDate = today,
                totalRequests = current.totalRequests + 1
            )
            writeQuotaLocked(context, next)
            next
        }
        _quotaFlow.value = updated
        return updated
    }

    fun updateTotalQuota(context: Context, newTotal: Long): QuotaStats {
        val safeTotal = newTotal.coerceAtLeast(1_000L)
        val updated = synchronized(lock) {
            val current = readQuotaLocked(context)
            val next = current.copy(totalQuota = safeTotal)
            writeQuotaLocked(context, next)
            next
        }
        _quotaFlow.value = updated
        return updated
    }

    fun resetQuotaUsage(context: Context): QuotaStats {
        val updated = synchronized(lock) {
            val current = readQuotaLocked(context)
            val next = current.copy(
                usedTokens = 0L,
                todayUsedTokens = 0L,
                lastUsageDate = todayDateKey(),
                totalRequests = 0
            )
            writeQuotaLocked(context, next)
            next
        }
        _quotaFlow.value = updated
        return updated
    }

    private fun readQuotaLocked(context: Context): QuotaStats {
        val p = prefs(context)
        val today = todayDateKey()
        val lastDate = p.getString(KEY_LAST_USAGE_DATE, "") ?: ""
        val todayUsed = if (lastDate == today) p.getLong(KEY_TODAY_USED_TOKENS, 0L) else 0L
        return QuotaStats(
            totalQuota = p.getLong(KEY_TOTAL_QUOTA, QuotaStats.DEFAULT_TOTAL_QUOTA),
            usedTokens = p.getLong(KEY_USED_TOKENS, 0L),
            todayUsedTokens = todayUsed,
            lastUsageDate = today,
            totalRequests = p.getInt(KEY_TOTAL_REQUESTS, 0)
        )
    }

    private fun writeQuotaLocked(context: Context, stats: QuotaStats) {
        prefs(context).edit()
            .putLong(KEY_TOTAL_QUOTA, stats.totalQuota)
            .putLong(KEY_USED_TOKENS, stats.usedTokens)
            .putLong(KEY_TODAY_USED_TOKENS, stats.todayUsedTokens)
            .putString(KEY_LAST_USAGE_DATE, stats.lastUsageDate)
            .putInt(KEY_TOTAL_REQUESTS, stats.totalRequests)
            .apply()
    }

    // --- Leads ---
    fun refreshLeads(context: Context): List<LeadItem> {
        val loaded = synchronized(lock) { readLeadsLocked(context) }
        _leadsFlow.value = loaded
        return loaded
    }

    fun findLeadBySender(context: Context, platform: String, sender: String): LeadItem? {
        synchronized(lock) {
            return readLeadsLocked(context).firstOrNull {
                it.platform.equals(platform, ignoreCase = true) &&
                    it.sender.equals(sender.trim(), ignoreCase = true)
            }
        }
    }

    fun appendSentReplyToLead(context: Context, leadId: String, replyText: String) {
        val updated = synchronized(lock) {
            val current = readLeadsLocked(context).map { lead ->
                if (lead.id == leadId) {
                    val base = lead.messageHistory.ifEmpty {
                        listOfNotNull(lead.message.takeIf { it.isNotBlank() })
                    }
                    lead.copy(
                        status = LeadStatus.REPLIED,
                        messageHistory = (base + "You: ${replyText.trim()}").takeLast(MAX_MESSAGE_HISTORY),
                        timestampMs = System.currentTimeMillis()
                    )
                } else lead
            }
            writeLeadsLocked(context, current)
            current
        }
        _leadsFlow.value = updated
    }

    fun upsertLead(context: Context, incoming: LeadItem): LeadItem {
        val savedResult: LeadItem
        val updated = synchronized(lock) {
            val current = readLeadsLocked(context).toMutableList()
            val existingIdx = current.indexOfFirst {
                it.platform.equals(incoming.platform, ignoreCase = true) &&
                    it.sender.equals(incoming.sender.trim(), ignoreCase = true)
            }

            savedResult = if (existingIdx >= 0) {
                val existing = current.removeAt(existingIdx)
                val baseHistory = existing.messageHistory.ifEmpty {
                    listOfNotNull(existing.message.takeIf { it.isNotBlank() })
                }
                val mergedHistory = (baseHistory + incoming.message.trim())
                    .filter { it.isNotBlank() }
                    .takeLast(MAX_MESSAGE_HISTORY)
                existing.copy(
                    packageName = incoming.packageName,
                    message = incoming.message.trim(),
                    messageHistory = mergedHistory,
                    summary = incoming.summary.ifBlank { existing.summary },
                    replies = incoming.replies.ifEmpty { existing.replies },
                    timestampMs = incoming.timestampMs
                )
            } else {
                val history = incoming.messageHistory.ifEmpty {
                    listOfNotNull(incoming.message.trim().takeIf { it.isNotBlank() })
                }.takeLast(MAX_MESSAGE_HISTORY)
                incoming.copy(messageHistory = history)
            }

            current.add(0, savedResult)
            val trimmed = if (current.size > MAX_LEADS) current.take(MAX_LEADS) else current
            writeLeadsLocked(context, trimmed)
            trimmed
        }
        _leadsFlow.value = updated
        return savedResult
    }

    fun updateLeadStatus(context: Context, leadId: String, status: LeadStatus) {
        val updated = synchronized(lock) {
            val current = readLeadsLocked(context).map {
                if (it.id == leadId) it.copy(status = status) else it
            }
            writeLeadsLocked(context, current)
            current
        }
        _leadsFlow.value = updated
    }

    fun deleteLead(context: Context, leadId: String) {
        removePendingIntent(leadId)
        DirectReplyManager.removeActionForLead(leadId)
        val updated = synchronized(lock) {
            val current = readLeadsLocked(context).filterNot { it.id == leadId }
            writeLeadsLocked(context, current)
            current
        }
        _leadsFlow.value = updated
    }

    // --- Chat History ---
    fun refreshChat(context: Context): List<ChatMessage> {
        val loaded = synchronized(lock) { readChatLocked(context) }
        _chatFlow.value = loaded
        return loaded
    }

    fun appendChatMessage(context: Context, message: ChatMessage) {
        val updated = synchronized(lock) {
            val current = readChatLocked(context).toMutableList()
            current.add(message)
            val trimmed = if (current.size > MAX_CHAT_MESSAGES) current.takeLast(MAX_CHAT_MESSAGES) else current
            writeChatLocked(context, trimmed)
            trimmed
        }
        _chatFlow.value = updated
    }

    fun updateChatMessage(context: Context, messageId: String, persist: Boolean = true, transform: (ChatMessage) -> ChatMessage) {
        if (persist) {
            val updated = synchronized(lock) {
                val current = readChatLocked(context).map { msg ->
                    if (msg.id == messageId) transform(msg) else msg
                }
                writeChatLocked(context, current)
                current
            }
            _chatFlow.value = updated
        } else {
            _chatFlow.value = _chatFlow.value.map { msg ->
                if (msg.id == messageId) transform(msg) else msg
            }
        }
    }

    fun removeChatMessage(context: Context, messageId: String) {
        val updated = synchronized(lock) {
            val current = readChatLocked(context).filterNot { it.id == messageId }
            writeChatLocked(context, current)
            current
        }
        _chatFlow.value = updated
    }

    fun attachAudioToMessage(context: Context, messageId: String, audioPath: String) {
        val updated = synchronized(lock) {
            val current = readChatLocked(context).map { msg ->
                if (msg.id == messageId) msg.copy(audioPath = audioPath) else msg
            }
            writeChatLocked(context, current)
            current
        }
        _chatFlow.value = updated
    }

    fun clearChat(context: Context) {
        synchronized(lock) {
            prefs(context).edit().remove(KEY_CHAT).apply()
        }
        _chatFlow.value = emptyList()
    }

    // --- 60-second Deduplication ---
    fun isDuplicateAndMark(
        context: Context,
        packageName: String,
        sender: String,
        text: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val key = "${packageName.trim()}|${sender.trim()}|${text.trim()}"
        synchronized(lock) {
            val p = prefs(context)
            val raw = p.getString(KEY_DEDUPE, "{}") ?: "{}"
            val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())

            val validKeys = JSONObject()
            val keysIter = obj.keys()
            while (keysIter.hasNext()) {
                val k = keysIter.next()
                val ts = obj.optLong(k, 0L)
                if (nowMs - ts < DEDUPE_WINDOW_MS) {
                    validKeys.put(k, ts)
                }
            }

            if (validKeys.has(key)) {
                p.edit().putString(KEY_DEDUPE, validKeys.toString()).apply()
                return true
            }

            validKeys.put(key, nowMs)
            p.edit().putString(KEY_DEDUPE, validKeys.toString()).apply()
            return false
        }
    }

    private fun readLeadsLocked(context: Context): List<LeadItem> {
        val raw = prefs(context).getString(KEY_LEADS, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val list = ArrayList<LeadItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val repliesArr = obj.optJSONArray("replies") ?: JSONArray()
            val replies = ArrayList<String>(repliesArr.length())
            for (r in 0 until repliesArr.length()) {
                val reply = repliesArr.optString(r, "").trim()
                if (reply.isNotEmpty()) replies.add(reply)
            }
            val historyArr = obj.optJSONArray("messageHistory") ?: JSONArray()
            val history = ArrayList<String>(historyArr.length())
            for (h in 0 until historyArr.length()) {
                val msg = historyArr.optString(h, "").trim()
                if (msg.isNotEmpty()) history.add(msg)
            }
            val latestMessage = obj.optString("message")
            val finalHistory = if (history.isEmpty() && latestMessage.isNotBlank()) listOf(latestMessage) else history

            list.add(
                LeadItem(
                    id = obj.optString("id"),
                    packageName = obj.optString("packageName"),
                    platform = obj.optString("platform"),
                    sender = obj.optString("sender"),
                    message = latestMessage,
                    messageHistory = finalHistory,
                    summary = obj.optString("summary"),
                    replies = replies,
                    status = LeadStatus.fromName(obj.optString("status")),
                    timestampMs = obj.optLong("timestampMs", 0L)
                )
            )
        }
        return list.sortedByDescending { it.timestampMs }
    }

    private fun writeLeadsLocked(context: Context, leads: List<LeadItem>) {
        val arr = JSONArray()
        for (lead in leads) {
            val repliesArr = JSONArray()
            lead.replies.forEach { repliesArr.put(it) }
            val historyArr = JSONArray()
            lead.messageHistory.takeLast(MAX_MESSAGE_HISTORY).forEach { historyArr.put(it) }
            val obj = JSONObject()
                .put("id", lead.id)
                .put("packageName", lead.packageName)
                .put("platform", lead.platform)
                .put("sender", lead.sender)
                .put("message", lead.message)
                .put("messageHistory", historyArr)
                .put("summary", lead.summary)
                .put("replies", repliesArr)
                .put("status", lead.status.name)
                .put("timestampMs", lead.timestampMs)
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_LEADS, arr.toString()).apply()
    }

    private fun readChatLocked(context: Context): List<ChatMessage> {
        val raw = prefs(context).getString(KEY_CHAT, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val list = ArrayList<ChatMessage>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val actionsArr = obj.optJSONArray("appliedActions") ?: JSONArray()
            val actions = ArrayList<String>(actionsArr.length())
            for (j in 0 until actionsArr.length()) {
                val a = actionsArr.optString(j).trim()
                if (a.isNotEmpty()) actions.add(a)
            }
            val sourcesArr = obj.optJSONArray("sources") ?: JSONArray()
            val sources = ArrayList<WebSearchSource>(sourcesArr.length())
            for (s in 0 until sourcesArr.length()) {
                val sObj = sourcesArr.optJSONObject(s) ?: continue
                val url = sObj.optString("url").trim()
                if (url.isNotEmpty()) {
                    sources.add(
                        WebSearchSource(
                            title = sObj.optString("title", url),
                            url = url,
                            snippet = sObj.optString("snippet", "")
                        )
                    )
                }
            }
            list.add(
                ChatMessage(
                    id = obj.optString("id"),
                    role = obj.optString("role", "user"),
                    content = obj.optString("content"),
                    totalTokens = obj.optInt("totalTokens", 0),
                    appliedActions = actions,
                    imagePath = obj.optString("imagePath", ""),
                    imageAssetId = obj.optString("imageAssetId", ""),
                    audioPath = obj.optString("audioPath", ""),
                    usedModel = obj.optString("usedModel", ""),
                    usedProvider = obj.optString("usedProvider", ""),
                    modeTag = obj.optString("modeTag", ""),
                    errorText = obj.optString("errorText", ""),
                    failedPrompt = obj.optString("failedPrompt", ""),
                    sources = sources,
                    warningTag = obj.optString("warningTag", ""),
                    isStreaming = false,
                    timestampMs = obj.optLong("timestampMs", 0L)
                )
            )
        }
        return list
    }

    private fun writeChatLocked(context: Context, messages: List<ChatMessage>) {
        val arr = JSONArray()
        for (msg in messages) {
            val actionsArr = JSONArray()
            msg.appliedActions.forEach { actionsArr.put(it) }
            val sourcesArr = JSONArray()
            msg.sources.forEach { s ->
                sourcesArr.put(
                    JSONObject()
                        .put("title", s.title)
                        .put("url", s.url)
                        .put("snippet", s.snippet)
                )
            }
            val obj = JSONObject()
                .put("id", msg.id)
                .put("role", msg.role)
                .put("content", msg.content)
                .put("totalTokens", msg.totalTokens)
                .put("appliedActions", actionsArr)
                .put("imagePath", msg.imagePath)
                .put("imageAssetId", msg.imageAssetId)
                .put("audioPath", msg.audioPath)
                .put("usedModel", msg.usedModel)
                .put("usedProvider", msg.usedProvider)
                .put("modeTag", msg.modeTag)
                .put("errorText", msg.errorText)
                .put("failedPrompt", msg.failedPrompt)
                .put("sources", sourcesArr)
                .put("warningTag", msg.warningTag)
                .put("timestampMs", msg.timestampMs)
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_CHAT, arr.toString()).apply()
    }

    fun exportFullBackupJson(context: Context, includeApiKeys: Boolean = false): String {
        val s = loadSettings(context)
        val root = JSONObject()
        val business = JSONObject()
            .put("demoUrl", s.demoUrl)
            .put("ownHandles", s.ownHandles)
            .put("pricingInfo", s.pricingInfo)
            .put("personalBlocklist", s.personalBlocklist)
            .put("clientKeywords", s.clientKeywords)
            .put("confirmBeforeSend", s.confirmBeforeSend)
        root.put("business", business)

        val profilesArr = JSONArray()
        refreshProfiles(context).forEach { p ->
            profilesArr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("baseUrl", p.baseUrl)
                    .put("apiKey", if (includeApiKeys) p.apiKey else "")
                    .put("detectedCompany", p.detectedCompany)
            )
        }
        root.put("profiles", profilesArr)

        val leadsRaw = prefs(context).getString(KEY_LEADS, "[]") ?: "[]"
        root.put("leads", runCatching { JSONArray(leadsRaw) }.getOrDefault(JSONArray()))

        val demosRaw = prefs(context).getString(KEY_DEMOS, "[]") ?: "[]"
        root.put("demos", runCatching { JSONArray(demosRaw) }.getOrDefault(JSONArray()))

        return root.toString(2)
    }

    fun importFullBackupJson(context: Context, rawJson: String): Result<String> = runCatching {
        val root = JSONObject(rawJson)
        var imported = 0
        root.optJSONObject("business")?.let { b ->
            val current = loadSettings(context)
            saveSettings(
                context,
                current.copy(
                    demoUrl = b.optString("demoUrl", current.demoUrl),
                    ownHandles = b.optString("ownHandles", current.ownHandles),
                    pricingInfo = b.optString("pricingInfo", current.pricingInfo),
                    personalBlocklist = b.optString("personalBlocklist", current.personalBlocklist),
                    clientKeywords = b.optString("clientKeywords", current.clientKeywords),
                    confirmBeforeSend = b.optBoolean("confirmBeforeSend", current.confirmBeforeSend)
                )
            )
            imported++
        }
        root.optJSONArray("leads")?.let { arr ->
            prefs(context).edit().putString(KEY_LEADS, arr.toString()).apply()
            refreshLeads(context)
            imported += arr.length()
        }
        root.optJSONArray("demos")?.let { arr ->
            prefs(context).edit().putString(KEY_DEMOS, arr.toString()).apply()
            refreshDemos(context)
            imported += arr.length()
        }
        "Imported backup ($imported items)"
    }

    fun refreshSessions(context: Context): List<ChatSession> {
        val loaded = synchronized(lock) {
            val sp = prefs(context)
            val activeId = sp.getString(KEY_ACTIVE_SESSION, "default") ?: "default"
            _activeSessionIdFlow.value = activeId
            val raw = sp.getString(KEY_CHAT_SESSIONS, "[]") ?: "[]"
            val list = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    ChatSession(
                        id = o.optString("id", "default"),
                        title = o.optString("title", "New Chat"),
                        updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
                        messageCount = o.optInt("messageCount", 0)
                    )
                }
            }.getOrDefault(emptyList()).toMutableList()
            if (list.isEmpty()) {
                val currentMsgs = readChatLocked(context)
                val firstTitle = currentMsgs.firstOrNull { it.role == "user" }?.content?.take(32)?.ifBlank { "Chat 1" } ?: "Chat 1"
                list.add(ChatSession(id = "default", title = firstTitle, messageCount = currentMsgs.size))
                writeSessionsLocked(context, list)
            }
            list.sortedByDescending { it.updatedAtMs }
        }
        _sessionsFlow.value = loaded
        return loaded
    }

    private fun writeSessionsLocked(context: Context, sessions: List<ChatSession>) {
        val arr = JSONArray()
        sessions.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("title", s.title)
                    .put("updatedAtMs", s.updatedAtMs)
                    .put("messageCount", s.messageCount)
            )
        }
        prefs(context).edit().putString(KEY_CHAT_SESSIONS, arr.toString()).apply()
    }

    private fun saveCurrentMessagesToSessionLocked(context: Context) {
        val sp = prefs(context)
        val activeId = sp.getString(KEY_ACTIVE_SESSION, "default") ?: "default"
        val currentJson = sp.getString(KEY_CHAT, "[]") ?: "[]"
        sp.edit().putString("$KEY_SESSION_PREFIX$activeId", currentJson).apply()
        val msgs = readChatLocked(context)
        val firstUser = msgs.firstOrNull { it.role == "user" }?.content?.trim()?.take(32)
        val sessions = refreshSessions(context).toMutableList()
        val idx = sessions.indexOfFirst { it.id == activeId }
        val updated = ChatSession(
            id = activeId,
            title = if (!firstUser.isNullOrBlank()) firstUser else sessions.getOrNull(idx)?.title ?: "New Chat",
            updatedAtMs = System.currentTimeMillis(),
            messageCount = msgs.size
        )
        if (idx >= 0) sessions[idx] = updated else sessions.add(0, updated)
        writeSessionsLocked(context, sessions)
        _sessionsFlow.value = sessions.sortedByDescending { it.updatedAtMs }
    }

    fun createNewChatSession(context: Context): String {
        val newId = "s_${System.currentTimeMillis()}"
        synchronized(lock) {
            saveCurrentMessagesToSessionLocked(context)
            val sp = prefs(context)
            sp.edit()
                .putString(KEY_ACTIVE_SESSION, newId)
                .putString(KEY_CHAT, "[]")
                .putString("$KEY_SESSION_PREFIX$newId", "[]")
                .apply()
            val sessions = refreshSessions(context).toMutableList()
            sessions.add(0, ChatSession(id = newId, title = "New Chat", updatedAtMs = System.currentTimeMillis(), messageCount = 0))
            writeSessionsLocked(context, sessions)
            _activeSessionIdFlow.value = newId
            _sessionsFlow.value = sessions
            _chatFlow.value = emptyList()
        }
        return newId
    }

    fun switchChatSession(context: Context, sessionId: String) {
        synchronized(lock) {
            saveCurrentMessagesToSessionLocked(context)
            val sp = prefs(context)
            val savedJson = sp.getString("$KEY_SESSION_PREFIX$sessionId", "[]") ?: "[]"
            sp.edit()
                .putString(KEY_ACTIVE_SESSION, sessionId)
                .putString(KEY_CHAT, savedJson)
                .apply()
            _activeSessionIdFlow.value = sessionId
            _chatFlow.value = readChatLocked(context)
        }
        refreshSessions(context)
    }

    fun deleteChatSession(context: Context, sessionId: String) {
        synchronized(lock) {
            val sp = prefs(context)
            val sessions = refreshSessions(context).filterNot { it.id == sessionId }.toMutableList()
            sp.edit().remove("$KEY_SESSION_PREFIX$sessionId").apply()
            if (sessions.isEmpty()) {
                val freshId = "s_${System.currentTimeMillis()}"
                sessions.add(ChatSession(id = freshId, title = "New Chat", messageCount = 0))
                sp.edit().putString(KEY_ACTIVE_SESSION, freshId).putString(KEY_CHAT, "[]").apply()
                _activeSessionIdFlow.value = freshId
                _chatFlow.value = emptyList()
            } else if (sp.getString(KEY_ACTIVE_SESSION, "default") == sessionId) {
                val next = sessions.first()
                val nextJson = sp.getString("$KEY_SESSION_PREFIX${next.id}", "[]") ?: "[]"
                sp.edit().putString(KEY_ACTIVE_SESSION, next.id).putString(KEY_CHAT, nextJson).apply()
                _activeSessionIdFlow.value = next.id
                _chatFlow.value = readChatLocked(context)
            }
            writeSessionsLocked(context, sessions)
            _sessionsFlow.value = sessions
        }
    }

    fun refreshConnectors(context: Context): List<PluginConnector> {
        val loaded = synchronized(lock) {
            val raw = prefs(context).getString(KEY_CONNECTORS, "[]") ?: "[]"
            runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    PluginConnector(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        kind = o.optString("kind", "github"),
                        endpointUrl = o.optString("endpointUrl"),
                        repoOrResource = o.optString("repoOrResource"),
                        token = o.optString("token"),
                        enabled = o.optBoolean("enabled", true)
                    )
                }
            }.getOrDefault(emptyList())
        }
        _connectorsFlow.value = loaded
        return loaded
    }

    fun upsertConnector(context: Context, connector: PluginConnector) {
        synchronized(lock) {
            val list = refreshConnectors(context).toMutableList()
            val id = connector.id.ifBlank { "c_${System.currentTimeMillis()}" }
            val saved = connector.copy(id = id)
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = saved else list.add(0, saved)
            val arr = JSONArray()
            list.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("name", c.name)
                        .put("kind", c.kind)
                        .put("endpointUrl", c.endpointUrl)
                        .put("repoOrResource", c.repoOrResource)
                        .put("token", c.token)
                        .put("enabled", c.enabled)
                )
            }
            prefs(context).edit().putString(KEY_CONNECTORS, arr.toString()).apply()
            _connectorsFlow.value = list
        }
    }

    fun deleteConnector(context: Context, id: String) {
        synchronized(lock) {
            val list = refreshConnectors(context).filterNot { it.id == id }
            val arr = JSONArray()
            list.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("name", c.name)
                        .put("kind", c.kind)
                        .put("endpointUrl", c.endpointUrl)
                        .put("repoOrResource", c.repoOrResource)
                        .put("token", c.token)
                        .put("enabled", c.enabled)
                )
            }
            prefs(context).edit().putString(KEY_CONNECTORS, arr.toString()).apply()
            _connectorsFlow.value = list
        }
    }
}
