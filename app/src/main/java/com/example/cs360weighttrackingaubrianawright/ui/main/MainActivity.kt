// Home screen: shows the weight history and passes user actions to the ViewModel
package com.example.cs360weighttrackingaubrianawright.ui.main

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cs360weighttrackingaubrianawright.R
import com.example.cs360weighttrackingaubrianawright.data.DatabaseHelper
import com.example.cs360weighttrackingaubrianawright.data.SessionManager
import com.example.cs360weighttrackingaubrianawright.data.WeightRepository
import com.example.cs360weighttrackingaubrianawright.databinding.ActivityMainBinding
import com.example.cs360weighttrackingaubrianawright.notifications.NotificationHelper
import com.example.cs360weighttrackingaubrianawright.notifications.NotificationHelper.SmsResult
import com.example.cs360weighttrackingaubrianawright.ui.login.LoginActivity
import com.example.cs360weighttrackingaubrianawright.ui.sms.SMSPermissionActivity
import kotlinx.coroutines.launch

/**
 * The View in MVVM. Compared to the original 288-line MainActivity, this class no
 * longer validates input, talks to the database, or decides if the goal was reached.
 * It only: (1) sends what the user typed to the ViewModel, and (2) displays whatever
 * the ViewModel says.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var session: SessionManager
    private val adapter = WeightAdapter { entry -> viewModel.deleteEntry(entry) }

    // The factory tells Android how to build the ViewModel with its repository
    private val viewModel: WeightViewModel by viewModels {
        viewModelFactory {
            initializer {
                WeightViewModel(
                    repository = WeightRepository(DatabaseHelper(applicationContext)),
                    userId = session.userId
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionManager(this)

        // If no one is logged in, go back to the login screen
        if (!session.isLoggedIn) {
            goToLogin()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setUpHistoryList()
        setUpButtons()
        observeViewModel()
    }

    private fun setUpHistoryList() {
        binding.weightRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.weightRecyclerView.adapter = adapter
    }

    private fun setUpButtons() {
        binding.setGoalButton.setOnClickListener {
            viewModel.setGoal(binding.goalWeightField.text.toString())
        }
        binding.addWeightButton.setOnClickListener {
            viewModel.addWeight(binding.dailyWeightField.text.toString())
        }
        binding.smsButton.setOnClickListener {
            startActivity(Intent(this, SMSPermissionActivity::class.java))
        }
        binding.logoutButton.setOnClickListener {
            session.endSession()
            goToLogin()
        }
    }

    // Collect the ViewModel's state and events only while the screen is visible
    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { state -> render(state) } }
                launch { viewModel.events.collect { event -> handleEvent(event) } }
            }
        }
    }

    private fun render(state: WeightUiState) {
        adapter.submitList(state.history)
        binding.emptyHistoryText.visibility =
            if (state.history.isEmpty() && !state.isLoading) android.view.View.VISIBLE else android.view.View.GONE
        binding.goalWeightField.hint = if (state.goalWeight > 0) {
            getString(R.string.current_goal_hint, state.goalWeight)
        } else {
            getString(R.string.enter_goal_hint)
        }
    }

    private fun handleEvent(event: WeightEvent) {
        when (event) {
            is WeightEvent.ShowMessage -> toast(event.message)
            WeightEvent.GoalSaved -> binding.goalWeightField.text.clear()
            WeightEvent.WeightAdded -> binding.dailyWeightField.text.clear()
            is WeightEvent.GoalReached -> celebrateGoal(event.currentWeight, event.goalWeight)
        }
    }

    private fun celebrateGoal(currentWeight: Double, goalWeight: Double) {
        Toast.makeText(
            this,
            getString(R.string.goal_reached_message, session.username),
            Toast.LENGTH_LONG
        ).show()

        val result = NotificationHelper.sendGoalNotification(
            context = this,
            phoneNumber = session.phoneNumber,
            username = session.username,
            currentWeight = currentWeight,
            goalWeight = goalWeight
        )
        when (result) {
            SmsResult.SENT -> toast(getString(R.string.sms_sent))
            SmsResult.FAILED -> toast(getString(R.string.sms_failed))
            // No phone number or no permission means the user chose not to use SMS
            SmsResult.NO_PHONE_NUMBER, SmsResult.NO_PERMISSION -> Unit
        }
    }

    // Refresh when coming back from another screen
    override fun onResume() {
        super.onResume()
        if (session.isLoggedIn) viewModel.loadData()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        // Clear the back stack so the back button can't return to a logged-out home screen
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
