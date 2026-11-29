// screen for allowing sms permission and saving the notification phone number
package com.example.cs360weighttrackingaubrianawright.ui.sms

import android.Manifest
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.cs360weighttrackingaubrianawright.R
import com.example.cs360weighttrackingaubrianawright.data.SessionManager
import com.example.cs360weighttrackingaubrianawright.data.UserRepository
import com.example.cs360weighttrackingaubrianawright.data.db.AppDatabase
import com.example.cs360weighttrackingaubrianawright.databinding.ActivitySmsPermissionBinding
import com.example.cs360weighttrackingaubrianawright.domain.InputValidator
import com.example.cs360weighttrackingaubrianawright.domain.TextResult
import com.example.cs360weighttrackingaubrianawright.notifications.NotificationHelper
import kotlinx.coroutines.launch

class SMSPermissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySmsPermissionBinding
    private lateinit var session: SessionManager

    // enhancement three: the phone number is saved to the logged in user's account in the database
    private val users by lazy { UserRepository(AppDatabase.getInstance(applicationContext).userDao()) }

    // newer way to ask for permission (the old onrequestpermissionsresult() way is outdated)
    private val requestSmsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val message = if (granted) R.string.sms_permission_granted else R.string.sms_permission_denied
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            updatePermissionStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySmsPermissionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = SessionManager(this)

        // one click listener that checks the current state, instead of swapping listeners
        binding.requestPermission.setOnClickListener {
            if (NotificationHelper.hasSmsPermission(this)) {
                showPhoneNumberDialog()
            } else {
                requestSmsPermission.launch(Manifest.permission.SEND_SMS)
            }
        }
        // go back to the home screen that is already open underneath
        binding.buttonSkip.setOnClickListener { finish() }

        updatePermissionStatus()
    }

    private fun updatePermissionStatus() {
        if (NotificationHelper.hasSmsPermission(this)) {
            binding.statusPermission.setText(R.string.sms_status_granted)
            binding.statusPermission.setTextColor(ContextCompat.getColor(this, R.color.success_green))
            binding.requestPermission.setText(R.string.setup_phone_number)
        } else {
            binding.statusPermission.setText(R.string.sms_status_not_granted)
            binding.statusPermission.setTextColor(ContextCompat.getColor(this, R.color.text_gray))
            binding.requestPermission.setText(R.string.allow_notifications)
        }
    }

    // load this user's saved number first, then show the dialog with it filled in
    private fun showPhoneNumberDialog() {
        lifecycleScope.launch {
            val saved = users.getPhoneNumber(session.userId).orEmpty()
            showPhoneNumberDialog(saved)
        }
    }

    private fun showPhoneNumberDialog(savedNumber: String) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_PHONE
            setText(savedNumber)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.phone_dialog_title)
            .setMessage(R.string.phone_dialog_message)
            .setView(input)
            .setPositiveButton(R.string.save, null) // listener set below so invalid input keeps the dialog open
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                when (val result = InputValidator.validatePhone(input.text.toString())) {
                    is TextResult.Invalid -> input.error = result.message
                    is TextResult.Valid -> lifecycleScope.launch {
                        if (users.setPhoneNumber(session.userId, result.value)) {
                            Toast.makeText(this@SMSPermissionActivity, R.string.phone_saved, Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                        } else {
                            input.error = getString(R.string.phone_save_failed)
                        }
                    }
                }
            }
        }
        dialog.show()
    }
}
