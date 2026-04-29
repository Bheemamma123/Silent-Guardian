package com.example.silentguardian

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat

object SmsSender {

    private const val TAG = "SilentGuardian"

    private var lastSmsTime = 0L
    private const val SMS_COOLDOWN_MS = 60_000L // 60 seconds

    fun sendSms(context: Context, phoneNumber: String, message: String) {
        val number = phoneNumber.trim()

        if (number.isEmpty()) {
            Log.e(TAG, "Phone number empty")
            return
        }

        val now = System.currentTimeMillis()

        if (now - lastSmsTime < SMS_COOLDOWN_MS) {
            Log.d(TAG, "SMS blocked: cooldown active")
            return
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "SEND_SMS permission not granted")
            openSmsApp(context, number, message)
            return
        }

        try {
            val smsManager =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SmsManager.getSmsManagerForSubscriptionId(
                        SmsManager.getDefaultSmsSubscriptionId()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }

            smsManager.sendTextMessage(number, null, message, null, null)

            lastSmsTime = now

            Log.d(TAG, "SMS SENT AUTOMATICALLY to $number")

        } catch (e: Exception) {
            Log.e(TAG, "Auto SMS failed, opening SMS app", e)
            openSmsApp(context, number, message)
        }
    }

    private fun openSmsApp(context: Context, phoneNumber: String, message: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$phoneNumber")
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    }
}