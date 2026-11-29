// holds the home screen's data and logic so mainactivity only has to display it
package com.example.cs360weighttrackingaubrianawright.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cs360weighttrackingaubrianawright.data.PhoneDataSource
import com.example.cs360weighttrackingaubrianawright.data.WeightDataSource
import com.example.cs360weighttrackingaubrianawright.data.WeightEntry
import com.example.cs360weighttrackingaubrianawright.domain.GoalChecker
import com.example.cs360weighttrackingaubrianawright.domain.InputValidator
import com.example.cs360weighttrackingaubrianawright.domain.ProgressAnalyzer
import com.example.cs360weighttrackingaubrianawright.domain.ProgressInsights
import com.example.cs360weighttrackingaubrianawright.domain.WeightResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

// which part of the history the user wants to see
enum class HistoryRange(val days: Long?) {
    WEEK(7),
    MONTH(30),
    ALL(null)
}

// everything the home screen needs to draw itself
data class WeightUiState(
    val history: List<WeightEntry> = emptyList(),  // only the entries in the chosen range, newest first
    val goalWeight: Double = 0.0,
    val range: HistoryRange = HistoryRange.ALL,
    val insights: ProgressInsights = ProgressInsights(),
    val isLoading: Boolean = false
)

// one time things the screen should do, like show a message. these don't repeat when the phone rotates
sealed class WeightEvent {
    data class ShowMessage(val message: String) : WeightEvent()
    object GoalSaved : WeightEvent()
    object WeightAdded : WeightEvent()
    data class GoalReached(val currentWeight: Double, val goalWeight: Double, val phoneNumber: String = "") : WeightEvent()
}

/*
 * the view model keeps the home screen's data and logic. it survives the phone
 * rotating and has no screen code in it, so it can be unit tested.
 *
 * enhancement two data structures:
 *  - sortedentries: a list sorted from oldest to newest. it gets sorted one time after
 *    loading (o(n log n)) so the average, trend, and binary search can count on the order.
 *  - entriesbydate: a hashmap where the key is the date. checking if today already has
 *    an entry is o(1) instead of looping through the whole list.
 *
 * phones is where this user's sms number is saved (enhancement three).
 * today lets the tests pick the date instead of using the real calendar.
 */
class WeightViewModel(
    private val repository: WeightDataSource,
    private val userId: Int,
    private val phones: PhoneDataSource? = null,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeightUiState())
    val uiState: StateFlow<WeightUiState> = _uiState.asStateFlow()

    private val _events = Channel<WeightEvent>(Channel.BUFFERED)
    val events: Flow<WeightEvent> = _events.receiveAsFlow()

    private var sortedEntries: List<WeightEntry> = emptyList()
    private val entriesByDate = HashMap<LocalDate, WeightEntry>()

    init {
        loadData()
    }

    // load the history and the goal (this runs off the main thread)
    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val entries = repository.getEntries(userId)
            val goal = repository.getGoalWeight(userId)
            rebuildIndex(entries)
            _uiState.update { it.copy(goalWeight = goal, isLoading = false) }
            refreshDerivedState()
        }
    }

    fun setRange(range: HistoryRange) {
        _uiState.update { it.copy(range = range) }
        refreshDerivedState()
    }

    fun setGoal(input: String) {
        when (val result = InputValidator.validateWeight(input, "goal weight")) {
            is WeightResult.Invalid -> sendEvent(WeightEvent.ShowMessage(result.message))
            is WeightResult.Valid -> viewModelScope.launch {
                if (repository.setGoalWeight(userId, result.weight)) {
                    _uiState.update { it.copy(goalWeight = result.weight) }
                    refreshDerivedState()
                    _events.send(WeightEvent.ShowMessage("Your goal weight is set to ${result.weight} lbs"))
                    _events.send(WeightEvent.GoalSaved)
                } else {
                    _events.send(WeightEvent.ShowMessage("Failed to set goal weight"))
                }
            }
        }
    }

    fun addWeight(input: String) {
        when (val result = InputValidator.validateWeight(input, "daily weight")) {
            is WeightResult.Invalid -> sendEvent(WeightEvent.ShowMessage(result.message))
            is WeightResult.Valid -> viewModelScope.launch { saveWeight(result.weight) }
        }
    }

    private suspend fun saveWeight(weight: Double) {
        val date = today()
        val goal = _uiState.value.goalWeight

        // remember where things were before this entry, for the goal check below
        val startWeight = sortedEntries.firstOrNull()?.weight ?: weight
        val previousDay = sortedEntries.lastOrNull { it.date.isBefore(date) }

        // hashmap lookup, a quick o(1) check for an entry already logged today
        val existing = entriesByDate[date]
        val saved = if (existing != null) {
            repository.updateWeight(userId, existing.id, weight)
        } else {
            repository.addWeight(userId, weight, date)
        }
        if (!saved) {
            _events.send(WeightEvent.ShowMessage("Failed to save weight entry"))
            return
        }

        rebuildIndex(repository.getEntries(userId))
        refreshDerivedState()

        val message = if (existing != null) {
            "Today's weight has been updated to $weight lbs"
        } else {
            "Your weight entry has been added, great job!"
        }
        _events.send(WeightEvent.ShowMessage(message))
        _events.send(WeightEvent.WeightAdded)

        // only celebrate when the user first passes their goal, so they don't
        // get a new text every day after they've already reached it
        val reachedNow = GoalChecker.isGoalReached(weight, goal, startWeight)
        val reachedBefore = previousDay != null &&
            GoalChecker.isGoalReached(previousDay.weight, goal, startWeight)
        if (reachedNow && !reachedBefore) {
            val phone = phones?.getPhoneNumber(userId).orEmpty()
            _events.send(WeightEvent.GoalReached(weight, goal, phone))
        }
    }

    /*
     * enhancement three: moves a phone number saved by the old version of the app into
     * this user's account, but only if they don't already have one saved.
     */
    fun claimLegacyPhoneNumber(phoneNumber: String) {
        val phoneSource = phones ?: return
        viewModelScope.launch {
            if (phoneSource.getPhoneNumber(userId).isNullOrBlank()) {
                phoneSource.setPhoneNumber(userId, phoneNumber)
            }
        }
    }

    fun deleteEntry(entry: WeightEntry) {
        viewModelScope.launch {
            if (repository.deleteWeight(userId, entry.id)) {
                rebuildIndex(sortedEntries.filterNot { it.id == entry.id })
                refreshDerivedState()
                _events.send(WeightEvent.ShowMessage("Weight entry removed"))
            } else {
                _events.send(WeightEvent.ShowMessage("Failed to remove entry"))
            }
        }
    }

    // sorts the entries by date (oldest first) and rebuilds the date hashmap.
    // entries on the same day are ordered by id, so the newest one ends up in the map.
    private fun rebuildIndex(entries: List<WeightEntry>) {
        sortedEntries = entries.sortedWith(compareBy<WeightEntry>({ it.date }, { it.id }))
        entriesByDate.clear()
        for (entry in sortedEntries) entriesByDate[entry.date] = entry
    }

    // recalculates the filtered history and the progress card from sortedentries
    private fun refreshDerivedState() {
        val state = _uiState.value
        val end = today()
        val visible = when (val days = state.range.days) {
            null -> sortedEntries
            else -> ProgressAnalyzer.entriesInRange(sortedEntries, end.minusDays(days - 1), end)
        }
        val insights = ProgressAnalyzer.buildInsights(sortedEntries, state.goalWeight, end)

        // the screen shows the newest entry at the top
        _uiState.update { it.copy(history = visible.asReversed().toList(), insights = insights) }
    }

    private fun sendEvent(event: WeightEvent) {
        viewModelScope.launch { _events.send(event) }
    }
}
