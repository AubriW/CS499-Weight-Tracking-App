// sends the sms text when the user reaches their goal weight
package com.example.cs360weighttrackingaubrianawright.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat

object NotificationHelper {

    /** what happened when we tried to send the sms, so the screen can tell the user. */
    enum class SmsResult { SENT, NO_PHONE_NUMBER, NO_PERMISSION, FAILED }

    fun hasSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * sends the goal sms. the goal check itself now happens in goalchecker, so
     * this function only handles sending.
     */
    fun sendGoalNotification(
        context: Context,
        phoneNumber: String,
        username: String,
        currentWeight: Double,
        goalWeight: Double
    ): SmsResult {
        if (phoneNumber.isBlank()) return SmsResult.NO_PHONE_NUMBER
        if (!hasSmsPermission(context)) return SmsResult.NO_PERMISSION

        val message = "Congratulations $username! You reached your goal weight of " +
            "$goalWeight lbs! Current weight: $currentWeight lbs."

        // some devices (like tablets) have no sms service at all
        val sms = smsManager(context) ?: return SmsResult.FAILED

        return try {
            sms.sendTextMessage(phoneNumber, null, message, null, null)
            SmsResult.SENT
        } catch (e: Exception) {
            SmsResult.FAILED
        }
    }

    // smsmanager.getdefault() is outdated on android 12 and newer, so we use the newer way there
    private fun smsManager(context: Context): SmsManager? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
}
