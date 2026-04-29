package com.example.silentguardian

import android.Manifest
import android.app.*
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.SensorManager
import android.location.Location
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

class EmergencyService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var prefs: PrefsHelper

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private var recorder: MediaRecorder? = null

    private lateinit var sensorManager: SensorManager
    private lateinit var shakeDetector: ShakeDetector
    private lateinit var voskHelper: VoskVoiceHelper

    private val TAG = "SilentGuardian"
    private val CHANNEL = "sg_channel"
    private val NOTIFICATION_ID = 1001

    private val mutex = Mutex()
    private var isRunning = false
    private var lastTrigger = 0L

    // Emergency can trigger only once in 60 seconds
    private val cooldown = 60_000L

    override fun onCreate() {
        super.onCreate()

        prefs = PrefsHelper(this)
        createChannel()

        startForeground(
            NOTIFICATION_ID,
            buildNotification("Listening for triple shake or 'help me'")
        )

        // Triple shake trigger
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        shakeDetector = ShakeDetector(sensorManager) {
            scope.launch {
                startEmergency("SHAKE")
            }
        }

        scope.launch {
            delay(3000)
            shakeDetector.start()
            Log.d(TAG, "Triple shake detector started")
        }

        // Vosk AI voice trigger
        voskHelper = VoskVoiceHelper(applicationContext) {
            scope.launch {
                startEmergency("VOICE_HELP_ME")
            }
        }

        voskHelper.startListening()
        Log.d(TAG, "Vosk voice detection started")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        if (intent?.action == "STOP") {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(
            NOTIFICATION_ID,
            buildNotification("Listening for triple shake or 'help me'")
        )

        return START_STICKY
    }

    private suspend fun startEmergency(triggerSource: String) {
        mutex.withLock {
            val now = System.currentTimeMillis()

            if (isRunning) {
                Log.d(TAG, "Blocked: emergency already running")
                return
            }

            if (now - lastTrigger < cooldown) {
                Log.d(TAG, "Blocked: cooldown active")
                return
            }

            isRunning = true
            lastTrigger = now

            Log.d(TAG, "Emergency allowed by: $triggerSource")
        }

        try {
            Log.d(TAG, "EMERGENCY STARTED")

            startRecording()

            val location = getLocation()
            sendSms(location)

            delay(10_000)

            stopRecording()

            Log.d(TAG, "EMERGENCY COMPLETED")

        } catch (e: Exception) {
            Log.e(TAG, "Emergency error", e)
        } finally {
            mutex.withLock {
                isRunning = false
            }
        }
    }

    private suspend fun getLocation(): String {
        return try {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return "Location unavailable"
            }

            val location = suspendCancellableCoroutine<Location?> { cont ->
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    null
                ).addOnSuccessListener {
                    cont.resume(it, null)
                }.addOnFailureListener {
                    cont.resume(null, null)
                }
            }

            if (location != null) {
                "https://maps.google.com/?q=${location.latitude},${location.longitude}"
            } else {
                "Location unavailable"
            }

        } catch (e: Exception) {
            Log.e(TAG, "Location error", e)
            "Location unavailable"
        }
    }

    private fun sendSms(location: String) {
        try {
            val sms = SmsManager.getDefault()
            val message = "HELP ME! Location: $location"

            prefs.getContacts()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .forEach { number ->
                    sms.sendTextMessage(number, null, message, null, null)
                }

            Log.d(TAG, "SMS sent once")

        } catch (e: Exception) {
            Log.e(TAG, "SMS error", e)
        }
    }

    private fun startRecording() {
        try {
            if (recorder != null) {
                Log.d(TAG, "Recorder already running")
                return
            }

            val fileName = "SG_${System.currentTimeMillis()}.3gp"

            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/3gpp")
                put(
                    MediaStore.Audio.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_MUSIC + "/SilentGuardian"
                )
            }

            val uri = contentResolver.insert(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                values
            )

            if (uri == null) {
                Log.e(TAG, "Audio URI creation failed")
                return
            }

            val fileDescriptor = contentResolver.openFileDescriptor(uri, "w")?.fileDescriptor

            if (fileDescriptor == null) {
                Log.e(TAG, "Audio file descriptor failed")
                return
            }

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
                setOutputFile(fileDescriptor)
                prepare()
                start()
            }

            Log.d(TAG, "Audio recording started: Music/SilentGuardian/$fileName")

        } catch (e: Exception) {
            Log.e(TAG, "Audio start error", e)
            recorder = null
        }
    }

    private fun stopRecording() {
        try {
            recorder?.stop()
            recorder?.release()
            Log.d(TAG, "Audio saved in Music/SilentGuardian")
        } catch (e: Exception) {
            Log.e(TAG, "Audio stop error", e)
        } finally {
            recorder = null
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("Silent Guardian")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL,
                "Silent Guardian",
                NotificationManager.IMPORTANCE_HIGH
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        scope.cancel()

        if (::shakeDetector.isInitialized) {
            shakeDetector.stop()
        }

        if (::voskHelper.isInitialized) {
            voskHelper.stopListening()
        }

        stopRecording()

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}