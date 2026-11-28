package com.example.campusreserve.data

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import com.example.campusreserve.model.ThemePreference

/**
 * Persists user session state ("Remember Me"), theme selection, and notification preferences.
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var rememberMe: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_ME, false)
        set(value) = prefs.edit().putBoolean(KEY_REMEMBER_ME, value).apply()

    var rememberedUserId: String
        get() = prefs.getString(KEY_REMEMBERED_USER_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_REMEMBERED_USER_ID, value).apply()

    var currentUserId: String?
        get() = prefs.getString(KEY_CURRENT_USER_ID, null)
        set(value) = prefs.edit().putString(KEY_CURRENT_USER_ID, value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()

    var themePreference: ThemePreference
        get() = ThemePreference.fromString(prefs.getString(KEY_THEME, ThemePreference.DARK.name))
        set(value) {
            prefs.edit().putString(KEY_THEME, value.name).apply()
            applyTheme(value)
        }

    fun startSession(userId: String, remember: Boolean) {
        currentUserId = userId
        rememberMe = remember
        rememberedUserId = if (remember) userId else ""
    }

    fun clearSession() {
        currentUserId = null
    }

    fun hasActiveSession(): Boolean = !currentUserId.isNullOrBlank() && rememberMe

    fun applySavedTheme() {
        applyTheme(themePreference)
    }

    private fun applyTheme(preference: ThemePreference) {
        val mode = when (preference) {
            ThemePreference.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            ThemePreference.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemePreference.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    companion object {
        private const val PREFS_NAME = "campus_reserve_prefs"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_REMEMBERED_USER_ID = "remembered_user_id"
        private const val KEY_CURRENT_USER_ID = "current_user_id"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_THEME = "theme_preference"
    }
}
