package com.example.silentguardian

import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import java.io.File

class AudioRecordActivity : ComponentActivity() {

    private var recorder: MediaRecorder? = null
    private lateinit var audioFile: File

    private val TAG = "AudioRecordActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val folder = File(getExternalFilesDir(null), "SilentGuardian")
        if (!folder.exists()) {
            folder.mkdirs()
        }

        audioFile = File(
            folder,
            "SG_Audio_${System.currentTimeMillis()}.3gp"
        )

        startRecording()
    }

    private fun startRecording() {
        try {
            recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }

            Log.d(TAG, "Audio recording started: ${audioFile.absolutePath}")

        } catch (e: Exception) {
            Log.e(TAG, "Audio recording failed", e)
        }
    }

    private fun stopRecording() {
        try {
            recorder?.apply {
                stop()
                release()
            }

            Log.d(TAG, "Audio saved: ${audioFile.absolutePath}")

        } catch (e: Exception) {
            Log.e(TAG, "Audio stop failed", e)
        } finally {
            recorder = null
        }
    }

    override fun onDestroy() {
        stopRecording()
        super.onDestroy()
    }
}