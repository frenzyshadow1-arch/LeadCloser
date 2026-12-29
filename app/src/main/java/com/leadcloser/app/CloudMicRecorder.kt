package com.leadcloser.app

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object CloudMicRecorder {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    fun isRecording(): Boolean = recorder != null

    fun start(context: Context): Result<File> = runCatching {
        stopSilently()
        val outFile = File(context.cacheDir, "mic_${UUID.randomUUID().toString().take(8)}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(16_000)
            setOutputFile(outFile.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        currentFile = outFile
        outFile
    }

    fun stopAndGetFile(): File? {
        val file = currentFile
        val mr = recorder
        recorder = null
        currentFile = null
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        return file?.takeIf { it.exists() && it.length() > 500L }
    }

    fun stopSilently() {
        val mr = recorder
        val file = currentFile
        recorder = null
        currentFile = null
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        runCatching { file?.delete() }
    }

    suspend fun transcribe(
        context: Context,
        audioFile: File,
        settings: AppSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val candidates = mutableListOf<Triple<String, String, String>>()
            val seen = mutableSetOf<String>()

            fun addCandidate(baseUrl: String, apiKey: String, label: String) {
                val cleanBase = baseUrl.trim().trimEnd('/')
                    .removeSuffix("/chat/completions")
                    .removeSuffix("/models")
                    .removeSuffix("/audio/transcriptions")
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

            if (candidates.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No API URL/Key configured for Cloud Mic"))
            }

            var lastError = "Transcription failed"
            for ((base, key, label) in candidates) {
                val res = runCatching {
                    val model = if (base.contains("groq.com", ignoreCase = true)) {
                        "whisper-large-v3-turbo"
                    } else {
                        "whisper-1"
                    }
                    postMultipartTranscription("$base/audio/transcriptions", key, model, audioFile)
                }
                if (res.isSuccess) {
                    val text = res.getOrNull().orEmpty().trim()
                    if (text.isNotEmpty()) return@withContext Result.success(text)
                } else {
                    lastError = "$label: ${res.exceptionOrNull()?.message.orEmpty()}"
                }
            }
            Result.failure(IllegalStateException(lastError))
        } finally {
            runCatching { audioFile.delete() }
        }
    }

    private fun postMultipartTranscription(
        endpoint: String,
        apiKey: String,
        model: String,
        audioFile: File
    ): String {
        val boundary = "----LeadCloser${UUID.randomUUID().toString().replace("-", "")}"
        val crlf = "\r\n"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("User-Agent", "LeadCloser-Android/1.0")
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            DataOutputStream(conn.outputStream).use { dos ->
                // model field
                dos.writeBytes("--$boundary$crlf")
                dos.writeBytes("Content-Disposition: form-data; name=\"model\"$crlf$crlf")
                dos.writeBytes("$model$crlf")

                // file field
                dos.writeBytes("--$boundary$crlf")
                dos.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"${audioFile.name}\"$crlf")
                dos.writeBytes("Content-Type: audio/mp4$crlf$crlf")
                audioFile.inputStream().use { input -> input.copyTo(dos) }
                dos.writeBytes("$crlf--$boundary--$crlf")
                dos.flush()
            }

            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: ${body.take(120)}")
            }
            val json = JSONObject(body)
            json.optString("text").trim()
        } finally {
            conn?.disconnect()
        }
    }
}
