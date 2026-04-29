package com.example.silentguardian

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.Executors

class VideoActivity : AppCompatActivity() {

    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null

    private val TAG = "SilentGuardian"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val duration = intent.getLongExtra("sg_duration_ms", 5000L)

        startCamera(duration)
    }

    private fun startCamera(durationMs: Long) {

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({

            val cameraProvider = cameraProviderFuture.get()

            val recorder = Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HD))
                .build()

            videoCapture = VideoCapture.withOutput(recorder)

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    videoCapture
                )

                startRecording(durationMs)

            } catch (e: Exception) {
                Log.e(TAG, "Camera bind failed", e)
                finish()
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun startRecording(durationMs: Long) {

        val folder = File(getExternalFilesDir(null), "SilentGuardian")
        if (!folder.exists()) folder.mkdirs()

        val file = File(folder, "SG_Video_${System.currentTimeMillis()}.mp4")

        val outputOptions = FileOutputOptions.Builder(file).build()

        recording = videoCapture?.output
            ?.prepareRecording(this, outputOptions)
            ?.start(ContextCompat.getMainExecutor(this)) { event ->

                when (event) {
                    is VideoRecordEvent.Finalize -> {
                        Log.d(TAG, "Video saved: ${file.absolutePath}")
                        finish()
                    }
                }
            }

        // auto stop after duration
        android.os.Handler(mainLooper).postDelayed({
            recording?.stop()
        }, durationMs)
    }

    override fun onDestroy() {
        super.onDestroy()
        recording?.stop()
    }
}