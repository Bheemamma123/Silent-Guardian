package com.example.silentguardian

import android.content.Context
import android.content.SharedPreferences

class PrefsHelper(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("silent_guardian_prefs", Context.MODE_PRIVATE)

    private val KEY_CONTACTS = "emergency_contacts"

    fun addContact(number: String) {
        val cleanNumber = number.trim()
        if (cleanNumber.isEmpty()) return

        val current = getContacts().toMutableList()

        if (!current.contains(cleanNumber)) {
            current.add(cleanNumber)
        }

        saveContacts(current)
    }

    fun getContacts(): List<String> {

        // ✅ Try reading as String first (new format)
        val storedString = prefs.getString(KEY_CONTACTS, null)
        if (!storedString.isNullOrEmpty()) {
            return storedString.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        }

        // ✅ If String is null, then check old StringSet format
        val oldSet = prefs.getStringSet(KEY_CONTACTS, null)
        if (oldSet != null) {

            val converted = oldSet.map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            // Convert old set into new string format
            saveContacts(converted)

            return converted
        }

        return emptyList()
    }

    fun removeContact(number: String) {
        val cleanNumber = number.trim()
        val current = getContacts().toMutableList()

        current.removeAll { it.trim() == cleanNumber }

        saveContacts(current)
    }

    fun clearContacts() {
        prefs.edit().remove(KEY_CONTACTS).apply()
    }

    private fun saveContacts(list: List<String>) {
        val unique = list.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        prefs.edit()
            .putString(KEY_CONTACTS, unique.joinToString(","))
            .apply()
    }
}