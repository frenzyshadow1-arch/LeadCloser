package com.leadcloser.app

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

data class VoiceResult(
    val filePath: String,
    val source: String
)

object VoiceGenClient {
    private const val VOICE_DIR_NAME = "voice_notes"
    private const val USER_AGENT = "LeadCloser-Android/1.0"

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var ttsInitContext: Context? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _playingPath = MutableStateFlow<String?>(null)
    val playingPathFlow: StateFlow<String?> = _playingPath.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageIdFlow: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private fun voiceDir(context: Context): File {
        val dir = File(context.filesDir, VOICE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Careful Devanagari-safe TTS sanitizer:
     * - Replaces fenced code/HTML blocks with "code included below".
     * - Replaces URLs with "link included".
     * - Replaces em/en dashes with ", " for natural pauses.
     * - Strips markdown formatting characters.
     * - PRESERVES ASCII, Hindi Devanagari characters + combining matras (U+0900..U+097F, U+093C, U+094D, danda U+0964/U+0965),
     *   numbers, and normal punctuation (, . ? ! : ; ' " ( ) - /).
     * - Removes ONLY emojis, pictographs, variation selectors (U+FE0E/U+FE0F), ZWJ (U+200D), and skin-tone modifiers.
     */
    fun sanitizeForTts(raw: String): String {
        var text = raw
            .replace(Regex("(?s)```.*?```"), " code included below ")
            .replace(Regex("(?is)<!doctype\\s+html.*?</html>"), " code included below ")
            .replace(Regex("(?is)<html.*?</html>"), " code included below ")
            .replace(Regex("https?://\\S+"), " link included ")
            .replace("—", ", ")
            .replace("–", ", ")
            .replace(Regex("(?m)^\\s*[-*•]+\\s+"), "")
            .replace("**", "")
            .replace("__", "")
            .replace("*", "")
            .replace("#", "")
            .replace("`", "")

        val sb = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            val keep = when {
                // Standard ASCII printable + whitespace
                cp in 0x0020..0x007E || cp == '\n'.code || cp == '\t'.code -> true
                // Complete Hindi / Devanagari block (letters, vowels, combining matras, nukta U+093C, virama U+094D, digits, danda U+0964/U+0965)
                cp in 0x0900..0x097F -> true
                // Devanagari extended / Vedic marks
                cp in 0xA8E0..0xA8FF -> true
                // Indian Rupee sign
                cp == 0x20B9 -> true
                // Explicitly drop variation selectors, ZWJ, ZWNJ
                cp == 0xFE0E || cp == 0xFE0F || cp == 0x200D || cp == 0x200C -> false
                // Drop skin-tone modifiers (U+1F3FB..U+1F3FF) and emoji/symbol blocks
                cp in 0x1F000..0x1FFFF -> false
                cp in 0x2600..0x27BF -> false
                cp in 0x2300..0x23FF -> false
                cp in 0x2B00..0x2BFF -> false
                cp in 0xE000..0xF8FF -> false
                // Keep general letters/digits/spacing/punctuation if any other script is used
                else -> {
                    val type = Character.getType(cp)
                    type == Character.UPPERCASE_LETTER.toInt() ||
                        type == Character.LOWERCASE_LETTER.toInt() ||
                        type == Character.OTHER_LETTER.toInt() ||
                        type == Character.DECIMAL_DIGIT_NUMBER.toInt() ||
                        type == Character.NON_SPACING_MARK.toInt() ||
                        type == Character.COMBINING_SPACING_MARK.toInt() ||
                        type == Character.SPACE_SEPARATOR.toInt() ||
                        type == Character.OTHER_PUNCTUATION.toInt() ||
                        type == Character.CONNECTOR_PUNCTUATION.toInt() ||
                        type == Character.DASH_PUNCTUATION.toInt()
                }
            }
            if (keep) {
                sb.appendCodePoint(cp)
            } else {
                sb.append(' ')
            }
            i += charCount
        }

        return sb.toString()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\s+([,.?!])"), "$1")
            .trim()
            .take(1_800)
    }

    /**
     * Speaks a message using Android native TextToSpeech (default, 0 tokens, Devanagari-safe).
     * Toggles cleanly to Stop if the same message is already speaking.
     */
    fun toggleSpeakMessage(
        context: Context,
        messageId: String,
        rawText: String,
        settings: AppSettings,
        onNotice: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (_speakingMessageId.value == messageId) {
            stopAll()
            return
        }

        stopAll()
        val sanitized = sanitizeForTts(rawText)
        if (sanitized.isBlank()) {
            onError("Nothing readable to speak")
            return
        }

        val appCtx = context.applicationContext
        _speakingMessageId.value = messageId

        fun startSpeaking(engine: TextToSpeech) {
            val preferredTag = settings.ttsLanguage.ifBlank { "hi-IN" }
            val preferredLocale = Locale.forLanguageTag(preferredTag)
            var langResult = engine.setLanguage(preferredLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                val fallbackLocale = Locale("en", "IN")
                langResult = engine.setLanguage(fallbackLocale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.getDefault())
                    onNotice("Using device default voice (Hindi voice data missing)")
                } else {
                    onNotice("Using en-IN voice ($preferredTag data missing)")
                }
            }

            engine.setSpeechRate(settings.ttsSpeed.coerceIn(0.85f, 1.2f))
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (_speakingMessageId.value == messageId) {
                        _speakingMessageId.value = null
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_speakingMessageId.value == messageId) {
                        _speakingMessageId.value = null
                    }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    if (_speakingMessageId.value == messageId) {
                        _speakingMessageId.value = null
                    }
                }
            })

            val status = engine.speak(sanitized, TextToSpeech.QUEUE_FLUSH, null, "msg_$messageId")
            if (status != TextToSpeech.SUCCESS) {
                _speakingMessageId.value = null
                onError("Voice playback failed")
            }
        }

        val existing = tts
        if (existing != null && ttsReady && ttsInitContext == appCtx) {
            startSpeaking(existing)
            return
        }

        runCatching { existing?.shutdown() }
        ttsReady = false
        ttsInitContext = appCtx
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                val engine = tts
                if (engine != null && _speakingMessageId.value == messageId) {
                    startSpeaking(engine)
                }
            } else {
                ttsReady = false
                if (_speakingMessageId.value == messageId) {
                    _speakingMessageId.value = null
                }
                onError("Device TTS unavailable")
            }
        }
    }

    fun stopAll() {
        _speakingMessageId.value = null
        runCatching { tts?.stop() }
        stopPlayback()
    }

    fun shutdown() {
        stopAll()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
        ttsInitContext = null
    }

    /**
     * Default Cloud Hindi Voice generator (cached per messageId in cacheDir/voice_notes/).
     * Android native TextToSpeech is used ONLY when settings.useOfflineTtsFallback is enabled.
     */
    suspend fun generateCloudVoiceFile(
        context: Context,
        text: String,
        settings: AppSettings,
        cacheKey: String = ""
    ): Result<VoiceResult> = withContext(Dispatchers.IO) {
        val cleanText = sanitizeForTts(text)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Text is empty"))
        }

        if (cacheKey.isNotBlank()) {
            val cached = File(context.cacheDir, "$VOICE_DIR_NAME/msg_${cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.mp3")
            if (cached.exists() && cached.length() >= 256L) {
                return@withContext Result.success(VoiceResult(filePath = cached.absolutePath, source = "Cloud Hindi Voice"))
            }
        }

        val candidates = mutableListOf<Pair<String, String>>()
        val seen = mutableSetOf<String>()
        fun addCandidate(baseUrl: String, apiKey: String) {
            val cleanBase = baseUrl.trim().trimEnd('/')
                .removeSuffix("/chat/completions")
                .removeSuffix("/models")
                .removeSuffix("/audio/speech")
                .trimEnd('/')
            val cleanKey = apiKey.trim()
            if (cleanBase.isNotEmpty() && cleanKey.isNotEmpty() && seen.add("$cleanBase|$cleanKey")) {
                candidates.add(cleanBase to cleanKey)
            }
        }

        addCandidate(settings.ttsBaseUrl.ifBlank { settings.apiBaseUrl }, settings.ttsApiKey.ifBlank { settings.apiKey })
        LeadStore.refreshProfiles(context).forEach { p ->
            addCandidate(p.baseUrl, p.apiKey)
        }

        if (candidates.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Cloud TTS URL/Key not configured"))
        }

        var lastError = "Cloud TTS failed"
        for ((cloudBase, cloudKey) in candidates) {
            val isGroq = cloudBase.contains("groq.com", ignoreCase = true)
            val modelName = if (isGroq && (settings.ttsModel.isBlank() || settings.ttsModel == "tts-1")) {
                "playai-tts"
            } else {
                settings.ttsModel.ifBlank { "tts-1" }
            }
            val voiceName = if (isGroq && (settings.ttsVoice.isBlank() || settings.ttsVoice == "alloy")) {
                "Fritz-PlayAI"
            } else {
                settings.ttsVoice.ifBlank { "alloy" }
            }
            val fmt = if (isGroq) "wav" else "mp3"

            val attempt = runCatching {
                val payload = JSONObject().apply {
                    put("model", modelName)
                    put("voice", voiceName)
                    put("input", cleanText)
                    put("response_format", fmt)
                }
                var connection: HttpURLConnection? = null
                val bytes = try {
                    connection = (URL("$cloudBase/audio/speech").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 12_000
                        readTimeout = 35_000
                        doOutput = true
                        setRequestProperty("User-Agent", USER_AGENT)
                        setRequestProperty("Authorization", "Bearer $cloudKey")
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Accept", if (isGroq) "audio/wav" else "audio/mpeg")
                    }
                    OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(payload.toString())
                        writer.flush()
                    }
                    val code = connection.responseCode
                    if (code !in 200..299) {
                        val errSnippet = runCatching {
                            connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                                .replace(Regex("\\s+"), " ").take(60)
                        }.getOrDefault("")
                        throw IllegalStateException(if (errSnippet.isNotBlank()) "HTTP $code: $errSnippet" else "HTTP $code")
                    }
                    val cType = connection.contentType.orEmpty().lowercase(Locale.US)
                    if (cType.contains("json")) {
                        throw IllegalStateException("Provider does not support audio output")
                    }
                    connection.inputStream.use { it.readBytes() }
                } finally {
                    connection?.disconnect()
                }

                if (bytes.size < 256) {
                    throw IllegalStateException("Empty audio response")
                }
                val ext = if (isGroq) "wav" else "mp3"
                val outFile = if (cacheKey.isNotBlank()) {
                    val cDir = File(context.cacheDir, VOICE_DIR_NAME).apply { if (!exists()) mkdirs() }
                    File(cDir, "msg_${cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.$ext")
                } else {
                    File(voiceDir(context), "voice_${UUID.randomUUID().toString().take(8)}.$ext")
                }
                FileOutputStream(outFile).use {
                    it.write(bytes)
                    it.flush()
                }
                VoiceResult(filePath = outFile.absolutePath, source = if (isGroq) "Groq Cloud Voice" else "Cloud Hindi Voice")
            }
            if (attempt.isSuccess) return@withContext attempt
            lastError = attempt.exceptionOrNull()?.message ?: lastError
        }
        Result.failure(IllegalStateException(lastError))
    }

    fun togglePlay(filePath: String, onError: (String) -> Unit = {}) {
        val current = _playingPath.value
        if (current == filePath && mediaPlayer?.isPlaying == true) {
            stopPlayback()
            return
        }
        stopAll()
        val file = File(filePath)
        if (!file.exists()) {
            onError("Voice file not found")
            return
        }
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopPlayback() }
                prepare()
                start()
            }
            mediaPlayer = player
            _playingPath.value = filePath
        }.onFailure {
            stopPlayback()
            onError("Playback failed: ${it.message}")
        }
    }

    fun stopPlayback() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _playingPath.value = null
    }

    fun shareAudio(context: Context, filePath: String): Result<Unit> = runCatching {
        val file = File(filePath)
        require(file.exists()) { "Audio file no longer exists" }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share voice note").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
