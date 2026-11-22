// Holds the home screen's data and logic so MainActivity only has to display it
package com.example.cs360weighttrackingaubrianawright.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cs360weighttrackingaubrianawright.data.WeightDataSource
import com.example.cs360weighttrackingaubrianawright.data.WeightEntry
import com.example.cs360weighttrackingaubrianawright.domain.GoalChecker
import com.example.cs360weighttrackingaubrianawright.domain.InputValidator
import com.example.cs360weighttrackingaubrianawright.domain.WeightResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the home screen needs to draw itself. */
data class WeightUiState(
    val history: List<WeightEntry> = emptyList(),
    val goalWeight: Double = 0.0,
    val isLoading: Boolean = false
)

/** One-time things the screen should do, like show a message, that shouldn't repeat on rotation. */
sealed class WeightEvent {
    data class ShowMessage(val message: String) : WeightEvent()
    object GoalSaved : WeightEvent()
    object WeightAdded : WeightEvent()
    data class GoalReached(val currentWeight: Double, val goalWeight: Double) : WeightEvent()
}

/**
 * The ViewModel survives screen rotation, so the user's history isn't reloaded
 * from the database every time the phone turns sideways. It has no Android UI
 * code in it at all, which is what makes it possible to unit test.
 */
class WeightViewModel(
    private val repository: WeightDataSource,
    private val userId: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeightUiState())
    val uiState: StateFlow<WeightUiState> = _uiState.asStateFlow()

    private val _events = Channel<WeightEvent>(Channel.BUFFERED)
    val events: Flow<WeightEvent> = _events.receiveAsFlow()

    init {
        loadData()
    }

    // Load the history and the goal from the repository (off the main thread)
    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val history = repository.getEntries(userId)
            val goal = repository.getGoalWeight(userId)
            _uiState.update { it.copy(history = history, goalWeight = goal, isLoading = false) }
        }
    }

    fun setGoal(input: String) {
        when (val result = InputValidator.validateWeight(input, "goal weight")) {
            is WeightResult.Invalid -> sendEvent(WeightEvent.ShowMessage(result.message))
            is WeightResult.Valid -> viewModelScope.launch {
                if (repository.setGoalWeight(userId, result.weight)) {
                    _uiState.update { it.copy(goalWeight = result.weight) }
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
            is WeightResult.Valid -> viewModelScope.launch {
                if (!repository.addWeight(userId, result.weight)) {
                    _events.send(WeightEvent.ShowMessage("Failed to add weight entry"))
                    return@launch
                }
                val history = repository.getEntries(userId)
                _uiState.update { it.copy(history = history) }
                _events.send(WeightEvent.ShowMessage("Your weight entry has been added, great job!"))
                _events.send(WeightEvent.WeightAdded)

                val goal = _uiState.value.goalWeight
                if (GoalChecker.isGoalReached(result.weight, goal)) {
                    _events.send(WeightEvent.GoalReached(result.weight, goal))
                }
            }
        }
    }

    fun deleteEntry(entry: WeightEntry) {
        viewModelScope.launch {
            if (repository.deleteWeight(userId, entry.id)) {
                _uiState.update { state -> state.copy(history = state.history.filterNot { it.id == entry.id }) }
                _events.send(WeightEvent.ShowMessage("Weight entry removed"))
            } else {
                _events.send(WeightEvent.ShowMessage("Failed to remove entry"))
            }
        }
    }

    private fun sendEvent(event: WeightEvent) {
        viewModelScope.launch { _events.send(event) }
    }
}
