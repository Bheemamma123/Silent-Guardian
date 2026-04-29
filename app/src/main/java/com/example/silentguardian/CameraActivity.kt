package com.example.silentguardian

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity

class CameraActivity : AppCompatActivity() {

    private val TAG = "SilentGuardian"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val autoCapture = intent.getBooleanExtra("sg_auto_capture", false)

        if (autoCapture) {
            Log.d(TAG, "Auto photo capture triggered")
            capturePhoto()
        } else {
            Log.d(TAG, "Camera opened manually - no auto capture")
        }
    }

    private fun capturePhoto() {
        try {
            // your existing camera capture logic should already be here
            Log.d(TAG, "Photo captured successfully")
            finish()
        } catch (e: Exception) {
            Log.e(TAG, "Photo capture failed", e)
            finish()
        }
    }
}