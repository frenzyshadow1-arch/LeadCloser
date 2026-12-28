package com.leadcloser.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object LeadStore {
    private const val PREFS_NAME = "lead_closer_prefs"
    private const val KEY_LEADS = "leads_json"
    private const val KEY_DEDUPE = "dedupe_json"
    private const val KEY_API_BASE_URL = "api_base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_DEMO_URL = "demo_url"
    private const val DEDUPE_WINDOW_MS = 60_000L
    private const val MAX_LEADS = 200

    private val lock = Any()
    private val _leadsFlow = MutableStateFlow<List<LeadItem>>(emptyList())
    val leadsFlow: StateFlow<List<LeadItem>> = _leadsFlow.asStateFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(context: Context): AppSettings {
        val p = prefs(context)
        return AppSettings(
            apiBaseUrl = p.getString(KEY_API_BASE_URL, "")?.trim().orEmpty(),
            apiKey = p.getString(KEY_API_KEY, "")?.trim().orEmpty(),
            model = p.getString(KEY_MODEL, AppSettings.DEFAULT_MODEL)?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: AppSettings.DEFAULT_MODEL,
            demoUrl = p.getString(KEY_DEMO_URL, AppSettings.DEFAULT_DEMO_URL)?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: AppSettings.DEFAULT_DEMO_URL
        )
    }

    fun saveSettings(context: Context, settings: AppSettings) {
        prefs(context).edit()
            .putString(KEY_API_BASE_URL, settings.apiBaseUrl.trim())
            .putString(KEY_API_KEY, settings.apiKey.trim())
            .putString(KEY_MODEL, settings.model.trim().ifEmpty { AppSettings.DEFAULT_MODEL })
            .putString(KEY_DEMO_URL, settings.demoUrl.trim().ifEmpty { AppSettings.DEFAULT_DEMO_URL })
            .apply()
    }

    fun refreshLeads(context: Context): List<LeadItem> {
        val loaded = synchronized(lock) { readLeadsLocked(context) }
        _leadsFlow.value = loaded
        return loaded
    }

    fun addLead(context: Context, lead: LeadItem) {
        val updated = synchronized(lock) {
            val current = readLeadsLocked(context).toMutableList()
            current.add(0, lead)
            val trimmed = if (current.size > MAX_LEADS) current.take(MAX_LEADS) else current
            writeLeadsLocked(context, trimmed)
            trimmed
        }
        _leadsFlow.value = updated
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
        val updated = synchronized(lock) {
            val current = readLeadsLocked(context).filterNot { it.id == leadId }
            writeLeadsLocked(context, current)
            current
        }
        _leadsFlow.value = updated
    }

    /**
     * Returns true if the exact (packageName, sender, text) tuple was already seen within 60 seconds.
     * Otherwise records it and returns false.
     */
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
            list.add(
                LeadItem(
                    id = obj.optString("id"),
                    packageName = obj.optString("packageName"),
                    platform = obj.optString("platform"),
                    sender = obj.optString("sender"),
                    message = obj.optString("message"),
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
            val obj = JSONObject()
                .put("id", lead.id)
                .put("packageName", lead.packageName)
                .put("platform", lead.platform)
                .put("sender", lead.sender)
                .put("message", lead.message)
                .put("summary", lead.summary)
                .put("replies", repliesArr)
                .put("status", lead.status.name)
                .put("timestampMs", lead.timestampMs)
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_LEADS, arr.toString()).apply()
    }
}
