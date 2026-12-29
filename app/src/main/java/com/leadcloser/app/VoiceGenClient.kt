package com.leadcloser.app

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID

data class VoiceResult(
    val filePath: String,
    val source: String
)

object VoiceGenClient {
    private const val VOICE_DIR_NAME = "voice_notes"
    private const val USER_AGENT = "LeadCloser-Android/1.0"

    private var mediaPlayer: MediaPlayer? = null
    private val _playingPath = MutableStateFlow<String?>(null)
    val playingPathFlow: StateFlow<String?> = _playingPath.asStateFlow()

    private fun voiceDir(context: Context): File {
        val dir = File(context.filesDir, VOICE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun generateVoiceNote(
        context: Context,
        text: String,
        settings: AppSettings
    ): Result<VoiceResult> = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
            .replace(Regex("https?://\\S+"), "link")
            .replace(Regex("[*#`_•]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1_200)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Text is empty"))
        }

        // 1. Try Cloud /audio/speech on the active key first, then other saved Provider Profiles
        val candidates = mutableListOf<Triple<String, String, String>>()
        val seen = mutableSetOf<String>()

        fun addCandidate(baseUrl: String, apiKey: String, label: String) {
            val cleanBase = baseUrl.trim().trimEnd('/')
                .removeSuffix("/chat/completions")
                .removeSuffix("/models")
                .removeSuffix("/audio/speech")
                .trimEnd('/')
            val cleanKey = apiKey.trim()
            if (cleanBase.isNotEmpty() && cleanKey.isNotEmpty() && seen.add("$cleanBase|$cleanKey")) {
                candidates.add(Triple(cleanBase, cleanKey, label.ifBlank { "Cloud" }))
            }
        }

        addCandidate(
            settings.apiBaseUrl,
            settings.apiKey,
            settings.detectedProvider.ifBlank { ProviderDetector.detectCompany(settings.apiBaseUrl, settings.apiKey) }
        )
        LeadStore.refreshProfiles(context).forEach { p ->
            addCandidate(p.baseUrl, p.apiKey, p.detectedCompany.ifBlank { p.name })
        }

        for ((base, key, label) in candidates) {
            val cloudResult = runCatching {
                callCloudTts(
                    context = context,
                    endpoint = "$base/audio/speech",
                    apiKey = key,
                    model = settings.ttsModel.ifBlank { "tts-1" },
                    voice = settings.ttsVoice.ifBlank { "alloy" },
                    text = cleanText,
                    sourceLabel = "$label Cloud TTS"
                )
            }
            if (cloudResult.isSuccess) {
                return@withContext cloudResult
            }
        }

        // 2. Free Cloud Hindi/Hinglish Neural-style TTS fallback (zero key required, way cleaner than offline phone TTS)
        val freeCloudResult = runCatching {
            callFreeCloudHindiTts(context, cleanText)
        }
        if (freeCloudResult.isSuccess) {
            return@withContext freeCloudResult
        }

        Result.failure(
            freeCloudResult.exceptionOrNull()
                ?: IllegalStateException("No Cloud TTS provider available and free cloud voice failed.")
        )
    }

    private fun callCloudTts(
        context: Context,
        endpoint: String,
        apiKey: String,
        model: String,
        voice: String,
        text: String,
        sourceLabel: String
    ): VoiceResult {
        val payload = JSONObject().apply {
            put("model", model)
            put("voice", voice)
            put("input", text)
            put("response_format", "mp3")
        }

        var connection: HttpURLConnection? = null
        val bytes = try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "audio/mpeg")
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Cloud TTS HTTP $code")
            }
            val cType = connection.contentType.orEmpty().lowercase(Locale.US)
            if (cType.contains("json")) {
                throw IllegalStateException("Cloud TTS returned JSON instead of audio")
            }
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection?.disconnect()
        }

        if (bytes.size < 256) {
            throw IllegalStateException("Audio response too small")
        }

        val outFile = File(voiceDir(context), "voice_${UUID.randomUUID().toString().take(8)}.mp3")
        FileOutputStream(outFile).use {
            it.write(bytes)
            it.flush()
        }
        return VoiceResult(filePath = outFile.absolutePath, source = sourceLabel)
    }

    private fun callFreeCloudHindiTts(context: Context, text: String): VoiceResult {
        val chunks = splitIntoChunks(text, maxLen = 175)
        val combined = ByteArrayOutputStream()

        for (chunk in chunks) {
            val encoded = URLEncoder.encode(chunk, "UTF-8")
            val url = "https://translate.googleapis.com/translate_tts?ie=UTF-8&client=tw-ob&tl=hi&q=$encoded"
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                    )
                    setRequestProperty("Accept", "audio/mpeg")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Free Cloud Voice HTTP $code")
                }
                conn.inputStream.use { input ->
                    val part = input.readBytes()
                    if (part.isNotEmpty()) combined.write(part)
                }
            } finally {
                conn?.disconnect()
            }
        }

        val audioBytes = combined.toByteArray()
        if (audioBytes.size < 256) {
            throw IllegalStateException("Free Cloud Voice returned empty audio")
        }

        val outFile = File(voiceDir(context), "voice_${UUID.randomUUID().toString().take(8)}.mp3")
        FileOutputStream(outFile).use {
            it.write(audioBytes)
            it.flush()
        }
        return VoiceResult(filePath = outFile.absolutePath, source = "Cloud Hindi Voice")
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val words = text.split(" ")
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word.take(maxLen))
            } else if (current.length + 1 + word.length <= maxLen) {
                current.append(" ").append(word)
            } else {
                chunks.add(current.toString())
                current.clear()
                current.append(word.take(maxLen))
            }
        }
        if (current.isNotEmpty()) chunks.add(current.toString())
        return chunks.take(7)
    }

    fun togglePlay(filePath: String, onError: (String) -> Unit = {}) {
        val current = _playingPath.value
        if (current == filePath && mediaPlayer?.isPlaying == true) {
            stopPlayback()
            return
        }
        stopPlayback()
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
