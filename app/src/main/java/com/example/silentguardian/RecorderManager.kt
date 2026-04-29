package com.example.silentguardian

import android.media.MediaRecorder
import java.io.File
import java.io.IOException

class RecorderManager {

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    fun startRecording(baseDir: File): File? {
        try {
            currentFile = File(baseDir, "emergency_audio_${System.currentTimeMillis()}.m4a")
            recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(currentFile!!.absolutePath)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                prepare()
                start()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            currentFile = null
        }
        return currentFile
    }

    fun stopRecording() {
        try {
            recorder?.apply {
                stop()
                reset()
                release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        recorder = null
        currentFile = null
    }
}
