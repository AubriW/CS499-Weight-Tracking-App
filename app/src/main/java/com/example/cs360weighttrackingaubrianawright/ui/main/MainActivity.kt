// home screen: shows the weight history and passes user actions to the viewmodel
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
import com.example.cs360weighttrackingaubrianawright.data.UserRepository
import com.example.cs360weighttrackingaubrianawright.data.SessionManager
import com.example.cs360weighttrackingaubrianawright.data.WeightRepository
import com.example.cs360weighttrackingaubrianawright.data.db.AppDatabase
import com.example.cs360weighttrackingaubrianawright.databinding.ActivityMainBinding
import com.example.cs360weighttrackingaubrianawright.domain.DateFormats
import com.example.cs360weighttrackingaubrianawright.domain.ProgressInsights
import com.example.cs360weighttrackingaubrianawright.notifications.NotificationHelper
import com.example.cs360weighttrackingaubrianawright.notifications.NotificationHelper.SmsResult
import com.example.cs360weighttrackingaubrianawright.ui.login.LoginActivity
import com.example.cs360weighttrackingaubrianawright.ui.sms.SMSPermissionActivity
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * this is the "view" part of mvvm. the original mainactivity was almost 300 lines
 * and did everything. now it doesn't check input, talk to the database, or decide
 * if the goal was reached. it just sends what the user types to the view model
 * and shows whatever the view model sends back.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var session: SessionManager
    private val adapter = WeightAdapter { entry -> viewModel.deleteEntry(entry) }

    // this tells android how to create the view model and what data it needs
    private val viewModel: WeightViewModel by viewModels {
        viewModelFactory {
            initializer {
                val db = AppDatabase.getInstance(applicationContext)
                WeightViewModel(
                    repository = WeightRepository(db.weightDao(), db.userDao()),
                    userId = session.userId,
                    phones = UserRepository(db.userDao())
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionManager(this)

        // if no one is logged in, go back to the login screen
        if (!session.isLoggedIn) {
            goToLogin()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setUpHistoryList()
        setUpButtons()
        observeViewModel()

        // enhancement three: move a phone number from the old version into this user's account
        session.takeLegacyPhoneNumber()?.let { viewModel.claimLegacyPhoneNumber(it) }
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
        // enhancement two: filter the history to the last 7 days, 30 days, or everything
        binding.rangeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val range = when (checkedId) {
                R.id.range7Button -> HistoryRange.WEEK
                R.id.range30Button -> HistoryRange.MONTH
                else -> HistoryRange.ALL
            }
            viewModel.setRange(range)
        }
    }

    // listen for updates from the view model, but only while the screen is showing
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
        binding.emptyHistoryText.setText(
            if (state.range == HistoryRange.ALL) R.string.no_entries_yet else R.string.no_entries_in_range
        )
        binding.emptyHistoryText.visibility =
            if (state.history.isEmpty() && !state.isLoading) android.view.View.VISIBLE else android.view.View.GONE
        renderInsights(state.insights, state.goalWeight)
        val checkedButton = when (state.range) {
            HistoryRange.WEEK -> R.id.range7Button
            HistoryRange.MONTH -> R.id.range30Button
            HistoryRange.ALL -> R.id.rangeAllButton
        }
        if (binding.rangeToggleGroup.checkedButtonId != checkedButton) {
            binding.rangeToggleGroup.check(checkedButton)
        }
        binding.goalWeightField.hint = if (state.goalWeight > 0) {
            getString(R.string.current_goal_hint, state.goalWeight)
        } else {
            getString(R.string.enter_goal_hint)
        }
    }

    // enhancement two: show the results of the progress insights algorithms
    private fun renderInsights(insights: ProgressInsights, goalWeight: Double) {
        binding.averageText.text = insights.movingAverage
            ?.let { getString(R.string.average_text, it) }
            ?: getString(R.string.average_empty)

        val weekly = insights.weeklyChange
        binding.trendText.text = when {
            weekly == null -> getString(R.string.trend_empty)
            abs(weekly) < 0.1 -> getString(R.string.trend_steady)
            weekly < 0 -> getString(R.string.trend_down, abs(weekly))
            else -> getString(R.string.trend_up, weekly)
        }

        binding.goalEstimateText.text = when {
            goalWeight <= 0 -> getString(R.string.goal_estimate_no_goal)
            insights.goalReached -> getString(R.string.goal_estimate_reached)
            insights.estimatedGoalDate != null ->
                getString(R.string.goal_estimate_date, DateFormats.toLongDisplay(insights.estimatedGoalDate))
            else -> getString(R.string.goal_estimate_unknown)
        }
    }

    private fun handleEvent(event: WeightEvent) {
        when (event) {
            is WeightEvent.ShowMessage -> toast(event.message)
            WeightEvent.GoalSaved -> binding.goalWeightField.text.clear()
            WeightEvent.WeightAdded -> binding.dailyWeightField.text.clear()
            is WeightEvent.GoalReached -> celebrateGoal(event.currentWeight, event.goalWeight, event.phoneNumber)
        }
    }

    private fun celebrateGoal(currentWeight: Double, goalWeight: Double, phoneNumber: String) {
        Toast.makeText(
            this,
            getString(R.string.goal_reached_message, session.username),
            Toast.LENGTH_LONG
        ).show()

        val result = NotificationHelper.sendGoalNotification(
            context = this,
            phoneNumber = phoneNumber,
            username = session.username,
            currentWeight = currentWeight,
            goalWeight = goalWeight
        )
        when (result) {
            SmsResult.SENT -> toast(getString(R.string.sms_sent))
            SmsResult.FAILED -> toast(getString(R.string.sms_failed))
            // no phone number or no permission means the user chose not to use sms
            SmsResult.NO_PHONE_NUMBER, SmsResult.NO_PERMISSION -> Unit
        }
    }

    // refresh when coming back from another screen
    override fun onResume() {
        super.onResume()
        if (session.isLoggedIn) viewModel.loadData()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        // clear the history of screens so the back button can't go back in after logging out
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
