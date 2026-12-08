package com.example.community

import android.content.Context
import java.util.UUID

/**
 * Provides a persistent local guest identifier and optional display name
 * so anyone can read, publish, and comment on the Live Public Daily Pages
 * without being forced to log in with a Google account.
 */
object DeviceIdentityStore {

    private const val PREFS_NAME = "vasnubawans_device_identity"
    private const val KEY_GUEST_ID = "guest_author_id"
    private const val KEY_DISPLAY_NAME = "guest_display_name"

    fun getOrCreateGuestId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_GUEST_ID, null)
        if (!existing.isNullOrBlank() && existing.startsWith("guest_") && existing.length >= 14) {
            return existing
        }
        val generated = "guest_" + UUID.randomUUID().toString().replace("-", "").take(20)
        prefs.edit().putString(KEY_GUEST_ID, generated).apply()
        return generated
    }

    fun getSavedGuestName(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DISPLAY_NAME, "").orEmpty()
    }

    fun saveGuestName(context: Context, name: String) {
        val clean = name.trim().take(80)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DISPLAY_NAME, clean).apply()
    }
}
