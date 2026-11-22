// Keeps track of who is logged in and their notification phone number
package com.example.cs360weighttrackingaubrianawright.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Wraps SharedPreferences so the preference file names and keys live in one place.
 * In the original version these string keys were repeated across several Activities,
 * which made typos easy (and one screen used a different file name than another).
 */
class SessionManager(context: Context) {

    companion object {
        private const val SESSION_PREFS = "user_session"
        private const val SETTINGS_PREFS = "WeightTracker" // kept so existing phone numbers still load

        private const val KEY_LOGGED_IN = "logged_in"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_PHONE = "notification_phone"

        private const val NO_USER = -1
    }

    private val session: SharedPreferences =
        context.applicationContext.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
    private val settings: SharedPreferences =
        context.applicationContext.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)

    val isLoggedIn: Boolean
        get() = session.getBoolean(KEY_LOGGED_IN, false) && userId != NO_USER

    val userId: Int
        get() = session.getInt(KEY_USER_ID, NO_USER)

    val username: String
        get() = session.getString(KEY_USERNAME, "") ?: ""

    var phoneNumber: String
        get() = settings.getString(KEY_PHONE, "") ?: ""
        set(value) = settings.edit().putString(KEY_PHONE, value).apply()

    fun startSession(userId: Int, username: String) {
        session.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username)
            .apply()
    }

    // New: the original app had no way to log out
    fun endSession() {
        session.edit().clear().apply()
    }
}
