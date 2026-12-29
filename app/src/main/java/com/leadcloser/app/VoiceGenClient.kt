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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

data class VoiceResult(
    val filePath: String,
    val source: String
)

object VoiceGenClient {
    private const val VOICE_DIR_NAME = "voice_notes"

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
            .replace(Regex("[*#`_]"), "")
            .take(1_200)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Text is empty"))
        }

        // Require Cloud OpenAI-compatible /audio/speech using the active Chat provider key.
        // Do NOT silently fall back to robotic phone TTS!
        val cloudBase = settings.apiBaseUrl.trim()
            .trimEnd('/')
            .removeSuffix("/chat/completions")
            .removeSuffix("/models")
            .removeSuffix("/audio/speech")
            .trimEnd('/')
        val cloudKey = settings.apiKey.trim()

        if (cloudBase.isEmpty() || cloudKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("No active Cloud API URL/Key configured for Voice.")
            )
        }

        val cloudResult = runCatching {
            callCloudTts(
                context = context,
                endpoint = "$cloudBase/audio/speech",
                apiKey = cloudKey,
                model = settings.ttsModel.ifBlank { "tts-1" },
                voice = settings.ttsVoice.ifBlank { "alloy" },
                text = cleanText
            )
        }
        return@withContext cloudResult
    }

    private fun callCloudTts(
        context: Context,
        endpoint: String,
        apiKey: String,
        model: String,
        voice: String,
        text: String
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
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("User-Agent", "LeadCloser-Android/1.0")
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
                val errBody = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty().take(140)
                throw IllegalStateException("Cloud TTS HTTP $code: ${errBody.ifBlank { "not supported by this provider" }}")
            }
            val cType = connection.contentType.orEmpty().lowercase(Locale.US)
            if (cType.contains("json")) {
                val errBody = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.take(140)
                throw IllegalStateException("Cloud TTS returned JSON: $errBody")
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
        return VoiceResult(filePath = outFile.absolutePath, source = "Cloud TTS")
    }

    private suspend fun synthesizeWithAndroidTts(
        context: Context,
        text: String
    ): Result<VoiceResult> = suspendCancellableCoroutine { cont ->
        val outFile = File(voiceDir(context), "voice_${UUID.randomUUID().toString().take(8)}.wav")
        var ttsRef: TextToSpeech? = null
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)

        fun done(result: Result<VoiceResult>) {
            if (finished.compareAndSet(false, true)) {
                runCatching { ttsRef?.shutdown() }
                if (cont.isActive) cont.resume(result)
            }
        }

        ttsRef = TextToSpeech(context) { status ->
            if (status != TextToSpeech.SUCCESS) {
                done(Result.failure(IllegalStateException("Android TTS init failed")))
                return@TextToSpeech
            }
            val tts = ttsRef ?: run {
                done(Result.failure(IllegalStateException("TTS unavailable")))
                return@TextToSpeech
            }
            val hiRes = tts.setLanguage(Locale("hi", "IN"))
            if (hiRes == TextToSpeech.LANG_MISSING_DATA || hiRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale("en", "IN"))
            }

            val utteranceId = UUID.randomUUID().toString()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (outFile.exists() && outFile.length() > 0L) {
                        done(Result.success(VoiceResult(outFile.absolutePath, "Device TTS")))
                    } else {
                        done(Result.failure(IllegalStateException("TTS output file empty")))
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    done(Result.failure(IllegalStateException("TTS synthesis failed")))
                }
            })

            val synthStatus = tts.synthesizeToFile(text, null, outFile, utteranceId)
            if (synthStatus != TextToSpeech.SUCCESS) {
                done(Result.failure(IllegalStateException("TTS synthesizeToFile failed")))
            }
        }

        cont.invokeOnCancellation {
            runCatching { ttsRef?.shutdown() }
        }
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
        val mime = if (file.extension.equals("mp3", ignoreCase = true)) "audio/mpeg" else "audio/wav"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share voice note").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
