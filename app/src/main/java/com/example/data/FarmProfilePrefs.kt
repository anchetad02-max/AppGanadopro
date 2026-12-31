package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class FarmProfile(
    val farmName: String = "",
    val ownerName: String = "",
    val preferredGoogleEmail: String = "",
    val selectedDeviceCalendarId: Long = -1L,
    val autoSyncDeviceCalendar: Boolean = true,
    val profileConfigured: Boolean = false
)

fun buildHeaderDisplayTitle(farmName: String, fallbackAppName: String): String =
    farmName.trim().ifBlank { fallbackAppName }

fun buildHeaderSubtitle(ownerName: String, tabLabel: String): String {
    val cleanOwner = ownerName.trim()
    return if (cleanOwner.isNotBlank()) {
        "$cleanOwner • $tabLabel"
    } else {
        tabLabel
    }
}

object FarmProfilePrefs {
    private const val PREFS_NAME = "ganado_prefs"
    private const val KEY_FARM_NAME = "farm_name"
    private const val KEY_OWNER_NAME = "owner_name"
    private const val KEY_PREFERRED_GOOGLE_EMAIL = "preferred_google_email"
    private const val KEY_SELECTED_DEVICE_CALENDAR_ID = "selected_device_calendar_id"
    private const val KEY_AUTO_SYNC_DEVICE_CALENDAR = "auto_sync_device_calendar"
    private const val KEY_PROFILE_CONFIGURED = "farm_profile_configured"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(context: Context): FarmProfile {
        val p = prefs(context)
        return FarmProfile(
            farmName = p.getString(KEY_FARM_NAME, "").orEmpty(),
            ownerName = p.getString(KEY_OWNER_NAME, "").orEmpty(),
            preferredGoogleEmail = p.getString(KEY_PREFERRED_GOOGLE_EMAIL, "").orEmpty(),
            selectedDeviceCalendarId = p.getLong(KEY_SELECTED_DEVICE_CALENDAR_ID, -1L),
            autoSyncDeviceCalendar = p.getBoolean(KEY_AUTO_SYNC_DEVICE_CALENDAR, true),
            profileConfigured = p.getBoolean(KEY_PROFILE_CONFIGURED, false)
        )
    }

    fun saveFarmAndOwner(
        context: Context,
        farmName: String,
        ownerName: String,
        markConfigured: Boolean = true
    ): FarmProfile {
        val cleanFarm = farmName.trim()
        val cleanOwner = ownerName.trim()
        prefs(context).edit()
            .putString(KEY_FARM_NAME, cleanFarm)
            .putString(KEY_OWNER_NAME, cleanOwner)
            .apply {
                if (markConfigured) {
                    putBoolean(KEY_PROFILE_CONFIGURED, true)
                }
            }
            .apply()
        return read(context)
    }

    fun savePreferredGoogleEmail(context: Context, email: String): FarmProfile {
        val cleanEmail = email.trim()
        val currentEmail = prefs(context).getString(KEY_PREFERRED_GOOGLE_EMAIL, "").orEmpty()
        val editor = prefs(context).edit()
            .putString(KEY_PREFERRED_GOOGLE_EMAIL, cleanEmail)
        if (!currentEmail.equals(cleanEmail, ignoreCase = true)) {
            editor.putLong(KEY_SELECTED_DEVICE_CALENDAR_ID, -1L)
        }
        editor.apply()
        return read(context)
    }

    fun saveSelectedDeviceCalendarId(context: Context, calendarId: Long): FarmProfile {
        prefs(context).edit()
            .putLong(KEY_SELECTED_DEVICE_CALENDAR_ID, calendarId)
            .apply()
        return read(context)
    }

    fun saveAutoSyncDeviceCalendar(context: Context, enabled: Boolean): FarmProfile {
        prefs(context).edit()
            .putBoolean(KEY_AUTO_SYNC_DEVICE_CALENDAR, enabled)
            .apply()
        return read(context)
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
