// keeps track of who is logged in
package com.example.cs360weighttrackingaubrianawright.data

import android.content.Context
import android.content.SharedPreferences

/**
 * keeps all the saved settings (sharedpreferences) in one place.
 * in the original version these string keys were repeated across several activities,
 * which made typos easy (and one screen used a different file name than another).
 */
class SessionManager(context: Context) {

    companion object {
        private const val SESSION_PREFS = "user_session"
        private const val SETTINGS_PREFS = "WeightTracker" // where the old version saved the phone number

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

    /*
     * enhancement three: phone numbers are now saved per user in the database.
     * this hands back a number saved by the older version of the app (if there is one)
     * and removes it from shared preferences, so it can be moved into the database.
     */
    fun takeLegacyPhoneNumber(): String? {
        val phone = settings.getString(KEY_PHONE, null)?.takeIf { it.isNotBlank() }
        settings.edit().remove(KEY_PHONE).apply()
        return phone
    }

    fun startSession(userId: Int, username: String) {
        session.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username)
            .apply()
    }

    // new: the original app had no way to log out
    fun endSession() {
        session.edit().clear().apply()
    }
}
