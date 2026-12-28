package com.leadcloser.app

import android.app.PendingIntent
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object LeadStore {
    private const val PREFS_NAME = "lead_closer_prefs"
    private const val KEY_LEADS = "leads_json"
    private const val KEY_DEDUPE = "dedupe_json"
    private const val KEY_CHAT = "chat_history_json"

    private const val KEY_API_BASE_URL = "api_base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_DEMO_URL = "demo_url"
    private const val KEY_OWN_HANDLES = "own_handles"
    private const val KEY_PRICING_INFO = "pricing_info"
    private const val KEY_PAUSE_LOW_QUOTA = "pause_low_quota"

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

    // In-memory only: NEVER serialize PendingIntent to JSON/SharedPreferences.
    private val pendingIntents = ConcurrentHashMap<String, PendingIntent>()

    private val _leadsFlow = MutableStateFlow<List<LeadItem>>(emptyList())
    val leadsFlow: StateFlow<List<LeadItem>> = _leadsFlow.asStateFlow()

    private val _quotaFlow = MutableStateFlow(QuotaStats())
    val quotaFlow: StateFlow<QuotaStats> = _quotaFlow.asStateFlow()

    private val _chatFlow = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatFlow: StateFlow<List<ChatMessage>> = _chatFlow.asStateFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- PendingIntent in-memory cache ---
    fun putPendingIntent(leadId: String, intent: PendingIntent?) {
        if (intent != null) {
            pendingIntents[leadId] = intent
        }
    }

    fun getPendingIntent(leadId: String): PendingIntent? = pendingIntents[leadId]

    fun removePendingIntent(leadId: String) {
        pendingIntents.remove(leadId)
    }

    // --- Settings ---
    fun loadSettings(context: Context): AppSettings {
        val p = prefs(context)
        return AppSettings(
            apiBaseUrl = p.getString(KEY_API_BASE_URL, "")?.trim().orEmpty(),
            apiKey = p.getString(KEY_API_KEY, "")?.trim().orEmpty(),
            model = p.getString(KEY_MODEL, AppSettings.DEFAULT_MODEL)?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: AppSettings.DEFAULT_MODEL,
            demoUrl = p.getString(KEY_DEMO_URL, AppSettings.DEFAULT_DEMO_URL)?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: AppSettings.DEFAULT_DEMO_URL,
            ownHandles = p.getString(KEY_OWN_HANDLES, "")?.trim().orEmpty(),
            pricingInfo = p.getString(KEY_PRICING_INFO, "")?.trim().orEmpty(),
            pauseOnLowQuota = p.getBoolean(KEY_PAUSE_LOW_QUOTA, true)
        )
    }

    fun saveSettings(context: Context, settings: AppSettings) {
        prefs(context).edit()
            .putString(KEY_API_BASE_URL, settings.apiBaseUrl.trim())
            .putString(KEY_API_KEY, settings.apiKey.trim())
            .putString(KEY_MODEL, settings.model.trim().ifEmpty { AppSettings.DEFAULT_MODEL })
            .putString(KEY_DEMO_URL, settings.demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL })
            .putString(KEY_OWN_HANDLES, settings.ownHandles.trim())
            .putString(KEY_PRICING_INFO, settings.pricingInfo.trim())
            .putBoolean(KEY_PAUSE_LOW_QUOTA, settings.pauseOnLowQuota)
            .apply()
    }

    // --- Quota Manager ---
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
            val newToday = if (current.lastUsageDate == today) {
                current.todayUsedTokens + safeTokens
            } else {
                safeTokens
            }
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

    // --- Leads (Grouped by platform + senderName with last 6 messages) ---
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

    /**
     * Inserts a new lead or updates the existing lead matching (platform + sender).
     * Appends the message to messageHistory (last 6), updates timestamp, moves to top,
     * and returns the saved LeadItem (so callers can bind PendingIntent to its id).
     */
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
            val trimmed = if (current.size > MAX_CHAT_MESSAGES) {
                current.takeLast(MAX_CHAT_MESSAGES)
            } else current
            writeChatLocked(context, trimmed)
            trimmed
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
            val finalHistory = if (history.isEmpty() && latestMessage.isNotBlank()) {
                listOf(latestMessage)
            } else history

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
            list.add(
                ChatMessage(
                    id = obj.optString("id"),
                    role = obj.optString("role", "user"),
                    content = obj.optString("content"),
                    totalTokens = obj.optInt("totalTokens", 0),
                    timestampMs = obj.optLong("timestampMs", 0L)
                )
            )
        }
        return list
    }

    private fun writeChatLocked(context: Context, messages: List<ChatMessage>) {
        val arr = JSONArray()
        for (msg in messages) {
            val obj = JSONObject()
                .put("id", msg.id)
                .put("role", msg.role)
                .put("content", msg.content)
                .put("totalTokens", msg.totalTokens)
                .put("timestampMs", msg.timestampMs)
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_CHAT, arr.toString()).apply()
    }
}
