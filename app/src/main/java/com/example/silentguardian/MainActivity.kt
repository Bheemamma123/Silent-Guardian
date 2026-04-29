package com.example.silentguardian

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsHelper

    private val requestPerms =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val allGranted = results.all { it.value }
            if (allGranted) {
                startAllServices()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsHelper(this)

        val etContact = findViewById<EditText>(R.id.etContact)
        val btnAdd = findViewById<Button>(R.id.btnAddContact)
        val tvContacts = findViewById<TextView>(R.id.tvContacts)
        val switchListen = findViewById<Switch>(R.id.switchListen)
        val btnTest = findViewById<Button>(R.id.btnTest)

        updateContactsText(tvContacts)

        btnAdd.setOnClickListener {
            val number = etContact.text.toString().trim()

            if (number.isNotEmpty()) {
                prefs.addContact(number)
                etContact.text.clear()
                updateContactsText(tvContacts)
            }
        }

        switchListen.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                requestNeededPermissions()
            } else {
                stopAllServices()
            }
        }

        btnTest.setOnClickListener {
            requestNeededPermissions()
        }
    }

    private fun requestNeededPermissions() {

        val perms = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.SEND_SMS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val denied = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (denied.isNotEmpty()) {
            requestPerms.launch(denied.toTypedArray())
        } else {
            startAllServices()
        }
    }

    private fun startAllServices() {
        startEmergencyForegroundService()
        startEmergencyService()
    }

    private fun startEmergencyForegroundService() {
        val intent = Intent(this, EmergencyForegroundService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun startEmergencyService() {
        val intent = Intent(this, EmergencyService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopAllServices() {
        stopEmergencyService()
        stopEmergencyForegroundService()
    }

    private fun stopEmergencyService() {
        val intent = Intent(this, EmergencyService::class.java).apply {
            action = "STOP"
        }
        startService(intent)
    }

    private fun stopEmergencyForegroundService() {
        val intent = Intent(this, EmergencyForegroundService::class.java).apply {
            action = "STOP"
        }
        startService(intent)
    }

    private fun updateContactsText(tv: TextView) {
        val list = prefs.getContacts().joinToString(", ")
        tv.text = if (list.isEmpty()) "Contacts: None" else "Contacts: $list"
    }
}