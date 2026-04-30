package com.example.silentguardian

import android.content.Context
import android.util.Log
import io.appwrite.Client
import io.appwrite.ID
import io.appwrite.models.InputFile
import io.appwrite.services.Storage
import java.io.File

class AppwriteUploader(context: Context) {

    private val TAG = "APPWRITE"

    private val endpoint = "https://fra.cloud.appwrite.io/v1"
    private val projectId = "69f25fe1001bed498138"
    private val bucketId = "evidence"

    private val client = Client(context)
        .setEndpoint(endpoint)
        .setProject(projectId)

    private val storage = Storage(client)

    suspend fun uploadFile(file: File): String? {
        return try {
            val result = storage.createFile(
                bucketId = bucketId,
                fileId = ID.unique(),
                file = InputFile.fromFile(file),
                permissions = listOf("read(\"any\")")
            )

            val url =
                "$endpoint/storage/buckets/$bucketId/files/${result.id}/view?project=$projectId"

            Log.d(TAG, "Upload success: $url")
            url

        } catch (e: Exception) {
            Log.e(TAG, "Upload failed", e)
            null
        }
    }
}