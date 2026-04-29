package com.example.silentguardian

import android.content.Context
import android.util.Log
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

class VoskVoiceHelper(
    private val context: Context,
    private val onTrigger: () -> Unit
) {

    private var speechService: SpeechService? = null
    private var lastTriggerTime = 0L
    private var helpMeConfirmCount = 0

    private val TAG = "VOSK"
    private val keyword = "help me"
    private val cooldownMs = 60_000L

    fun startListening() {
        StorageService.unpack(
            context,
            "model",
            "model",
            { model: Model ->
                startRecognizer(model)
            },
            { exception ->
                Log.e(TAG, "Model load failed", exception)
            }
        )
    }

    private fun startRecognizer(model: Model) {
        try {
            val recognizer = Recognizer(model, 16000.0f)

            speechService = SpeechService(recognizer, 16000.0f)

            speechService?.startListening(object : RecognitionListener {

                override fun onPartialResult(hypothesis: String?) {
                    // Ignore partial results to avoid noise triggers
                }

                override fun onResult(hypothesis: String?) {
                    checkFinalText(hypothesis)
                }

                override fun onFinalResult(hypothesis: String?) {
                    checkFinalText(hypothesis)
                }

                override fun onError(exception: Exception?) {
                    Log.e(TAG, "Recognition error", exception)
                    helpMeConfirmCount = 0
                }

                override fun onTimeout() {
                    Log.d(TAG, "Recognition timeout")
                    helpMeConfirmCount = 0
                }
            })

            Log.d(TAG, "Vosk listening started")

        } catch (e: Exception) {
            Log.e(TAG, "Recognizer error", e)
        }
    }

    private fun checkFinalText(result: String?) {
        try {
            if (result.isNullOrBlank()) return

            val json = JSONObject(result)
            val text = json.optString("text", "").lowercase().trim()

            Log.d(TAG, "Final text: $text")

            if (text == keyword) {
                helpMeConfirmCount++
                Log.d(TAG, "Help me confirmation count: $helpMeConfirmCount")
            } else {
                helpMeConfirmCount = 0
                return
            }

            if (helpMeConfirmCount < 2) {
                Log.d(TAG, "Waiting for second confirmation")
                return
            }

            val now = System.currentTimeMillis()

            if (now - lastTriggerTime < cooldownMs) {
                Log.d(TAG, "Voice blocked: cooldown")
                helpMeConfirmCount = 0
                return
            }

            lastTriggerTime = now
            helpMeConfirmCount = 0

            Log.d(TAG, "HELP ME detected exactly twice")
            onTrigger.invoke()

        } catch (e: Exception) {
            helpMeConfirmCount = 0
            Log.e(TAG, "Text parse error", e)
        }
    }

    fun stopListening() {
        speechService?.stop()
        speechService = null
        helpMeConfirmCount = 0
    }
}