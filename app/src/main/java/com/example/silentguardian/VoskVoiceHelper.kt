package com.example.silentguardian

import android.content.Context
import android.util.Log
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

class VoskVoiceHelper(
    private val context: Context,
    private val onTrigger: () -> Unit
) {

    private var speechService: SpeechService? = null
    private var lastTriggerTime = 0L

    private val TAG = "VOSK"
    private val cooldownMs = 60_000L

    fun startListening() {
        try {
            val modelDir = File(context.filesDir, "model")

            if (!modelDir.exists()) {
                copyAssetFolder("model", modelDir)
            }

            val model = Model(modelDir.absolutePath)
            startRecognizer(model)

        } catch (e: Exception) {
            Log.e(TAG, "Model load failed", e)
        }
    }

    private fun startRecognizer(model: Model) {
        try {
            val recognizer = Recognizer(model, 16000.0f)
            speechService = SpeechService(recognizer, 16000.0f)

            speechService?.startListening(object : RecognitionListener {

                override fun onPartialResult(hypothesis: String?) {
                    // ignore partial results
                }

                override fun onResult(hypothesis: String?) {
                    checkFinalText(hypothesis)
                }

                override fun onFinalResult(hypothesis: String?) {
                    checkFinalText(hypothesis)
                }

                override fun onError(exception: Exception?) {
                    Log.e(TAG, "Recognition error", exception)
                }

                override fun onTimeout() {
                    Log.d(TAG, "Recognition timeout")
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

            Log.d(TAG, "Detected text: $text")

            if (!text.contains("help me")) {
                Log.d(TAG, "Ignored: help me not found")
                return
            }

            val now = System.currentTimeMillis()

            if (now - lastTriggerTime < cooldownMs) {
                Log.d(TAG, "Voice blocked by cooldown")
                return
            }

            lastTriggerTime = now

            Log.d(TAG, "HELP ME detected. Triggering emergency now.")
            onTrigger.invoke()

        } catch (e: Exception) {
            Log.e(TAG, "Text parse error", e)
        }
    }

    private fun copyAssetFolder(assetPath: String, outDir: File) {
        outDir.mkdirs()

        val assets = context.assets.list(assetPath) ?: return

        for (asset in assets) {
            val childAssetPath = "$assetPath/$asset"
            val childOutFile = File(outDir, asset)

            val children = context.assets.list(childAssetPath)

            if (children != null && children.isNotEmpty()) {
                copyAssetFolder(childAssetPath, childOutFile)
            } else {
                context.assets.open(childAssetPath).use { input ->
                    childOutFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }
    }

    fun stopListening() {
        try {
            speechService?.stop()
            speechService = null
        } catch (e: Exception) {
            Log.e(TAG, "Stop listening error", e)
        }
    }
}