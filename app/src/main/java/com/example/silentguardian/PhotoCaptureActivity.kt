package com.example.silentguardian

import android.os.Bundle
import android.os.Handler
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class PhotoCaptureActivity : AppCompatActivity() {

    private lateinit var imageCapture: ImageCapture
    private lateinit var uploader: AppwriteUploader

    private val scope = CoroutineScope(Dispatchers.IO)
    private val TAG = "SilentGuardianPhoto"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        uploader = AppwriteUploader(this)
        startCamera()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            try {
                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )

                captureThreePhotos()

            } catch (e: Exception) {
                Log.e(TAG, "Camera start failed", e)
                finish()
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun captureThreePhotos() {
        Handler(mainLooper).postDelayed({ capturePhoto(1) }, 500)
        Handler(mainLooper).postDelayed({ capturePhoto(2) }, 2000)
        Handler(mainLooper).postDelayed({ capturePhoto(3) }, 3500)

        Handler(mainLooper).postDelayed({
            finish()
        }, 6000)
    }

    private fun capturePhoto(count: Int) {
        val folder = File(getExternalFilesDir(null), "SilentGuardian")
        if (!folder.exists()) folder.mkdirs()

        val photoFile = File(
            folder,
            "SG_Photo_${System.currentTimeMillis()}_$count.jpg"
        )

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "Photo $count saved: ${photoFile.absolutePath}")

                    scope.launch {
                        val url = uploader.uploadFile(photoFile)
                        Log.d("APPWRITE", "Uploaded photo $count URL: $url")
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Photo $count failed", exception)
                }
            }
        )
    }
}