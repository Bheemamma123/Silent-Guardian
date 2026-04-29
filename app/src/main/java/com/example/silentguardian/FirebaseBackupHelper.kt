package com.example.silentguardian

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import java.io.File

class FirebaseBackupHelper(private val context: Context) {

    private val TAG = "FirebaseBackup"
    private val storage = FirebaseStorage.getInstance().reference

    fun uploadFile(file: File, type: String) {
        try {
            if (!file.exists() || file.length() == 0L) {
                Log.e(TAG, "File not found or empty: ${file.absolutePath}")
                return
            }

            val fileUri = Uri.fromFile(file)

            val fileRef = storage.child(
                "SilentGuardian/$type/${System.currentTimeMillis()}_${file.name}"
            )

            fileRef.putFile(fileUri)
                .addOnSuccessListener {
                    Log.d(TAG, "$type uploaded successfully: ${file.name}")

                    fileRef.downloadUrl.addOnSuccessListener { uri ->
                        Log.d(TAG, "Download URL: $uri")
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "$type upload failed", e)
                }
                .addOnProgressListener { task ->
                    val progress =
                        (100.0 * task.bytesTransferred / task.totalByteCount)
                    Log.d(TAG, "$type upload progress: $progress%")
                }

        } catch (e: Exception) {
            Log.e(TAG, "Upload error", e)
        }
    }
}