package com.leadcloser.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Compact SharedPreferences ring buffer storing the last 20 timestamped error/API events
 * with API keys masked (••••abcd).
 */
object DebugLogStore {
    private const val PREFS_NAME = "leadcloser_prefs"
    private const val KEY_LOGS = "debug_api_logs_json"
    private const val MAX_ENTRIES = 20

    private val _logsFlow = MutableStateFlow<List<String>>(emptyList())
    val logsFlow: StateFlow<List<String>> = _logsFlow.asStateFlow()

    private val secretRegex = Regex("""(Bearer\s+|hf_|sk-|gsk_|AIza|ghp_)[A-Za-z0-9_\-]{6,}""")

    fun maskSecrets(raw: String): String =
        secretRegex.replace(raw) { m ->
            val v = m.value
            val suffix = v.takeLast(4)
            if (v.startsWith("Bearer ", ignoreCase = true)) "Bearer ••••$suffix"
            else "••••$suffix"
        }

    fun maskKey(key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return ""
        return if (k.length <= 4) "••••" else "••••${k.takeLast(4)}"
    }

    fun refresh(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOGS, "[]") ?: "[]"
        val list = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
        _logsFlow.value = list
        return list
    }

    fun append(context: Context, tag: String, message: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val entry = "[$ts] $tag: ${maskSecrets(message).take(140)}"
        val current = refresh(context).toMutableList()
        current.add(0, entry)
        val trimmed = current.take(MAX_ENTRIES)
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOGS, arr.toString())
            .apply()
        _logsFlow.value = trimmed
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOGS, "[]")
            .apply()
        _logsFlow.value = emptyList()
    }
}
