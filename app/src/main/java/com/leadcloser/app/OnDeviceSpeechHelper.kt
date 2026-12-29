package com.leadcloser.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Main-thread-safe wrapper around Android on-device SpeechRecognizer.
 * Supports hi-IN / en-IN Hinglish with live partial results and clean teardown.
 */
class OnDeviceSpeechHelper(
    private val context: Context,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onStateChanged: (Boolean) -> Unit,
    private val onError: (String, Boolean) -> Unit // (humanMessage, shouldTryIntentFallback)
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var isListening: Boolean = false

    fun createFallbackIntent(languageTag: String = "hi-IN"): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Hindi or English...")
        }

    fun startListening(languageTag: String = "hi-IN") {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onStateChanged(false)
                onError("On-device speech service unavailable — opening system mic", true)
                return@post
            }

            destroyInternal()

            val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
            if (sr == null) {
                onStateChanged(false)
                onError("Could not start speech recognizer", true)
                return@post
            }

            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    onStateChanged(true)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListening = false
                    onStateChanged(false)
                }

                override fun onError(error: Int) {
                    isListening = false
                    onStateChanged(false)
                    val (msg, fallback) = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — try speaking again" to false
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected" to false
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error" to false
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network error — check connection" to false
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed" to false
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Mic is busy — try again in a second" to false
                        SpeechRecognizer.ERROR_CLIENT -> "Speech cancelled" to false
                        else -> "Speech error — try again" to true
                    }
                    if (error != SpeechRecognizer.ERROR_CLIENT) {
                        onError(msg, fallback)
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    onStateChanged(false)
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (text.isNotEmpty()) {
                        onFinalText(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        onPartialText(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            recognizer = sr
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }

            runCatching {
                isListening = true
                onStateChanged(true)
                sr.startListening(intent)
            }.onFailure {
                isListening = false
                onStateChanged(false)
                onError("Unable to start mic", true)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            if (isListening) {
                runCatching { recognizer?.stopListening() }
            }
            isListening = false
            onStateChanged(false)
        }
    }

    fun cancelAndDestroy() {
        mainHandler.post {
            destroyInternal()
            onStateChanged(false)
        }
    }

    private fun destroyInternal() {
        isListening = false
        val sr = recognizer
        recognizer = null
        if (sr != null) {
            runCatching { sr.cancel() }
            runCatching { sr.destroy() }
        }
    }
}
