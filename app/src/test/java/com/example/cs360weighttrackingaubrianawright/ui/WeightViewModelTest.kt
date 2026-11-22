package com.example.cs360weighttrackingaubrianawright.ui

import com.example.cs360weighttrackingaubrianawright.data.WeightEntry
import com.example.cs360weighttrackingaubrianawright.ui.main.WeightEvent
import com.example.cs360weighttrackingaubrianawright.ui.main.WeightViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeightViewModelTest {

    private lateinit var repo: FakeWeightRepository

    @Before
    fun setUp() {
        // viewModelScope uses Dispatchers.Main, which doesn't exist in plain unit tests
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = FakeWeightRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_loadsHistoryAndGoal() = runTest {
        repo.goal = 160.0
        repo.entries.add(WeightEntry(1, 170.0, "11/20/2026"))

        val vm = WeightViewModel(repo, userId = 1)

        assertEquals(1, vm.uiState.value.history.size)
        assertEquals(160.0, vm.uiState.value.goalWeight, 0.0)
    }

    @Test
    fun addWeight_valid_updatesHistory() = runTest {
        val vm = WeightViewModel(repo, userId = 1)

        vm.addWeight("175")

        assertEquals(175.0, vm.uiState.value.history.first().weight, 0.0)
    }

    @Test
    fun addWeight_invalid_showsMessageAndSavesNothing() = runTest {
        val vm = WeightViewModel(repo, userId = 1)

        vm.addWeight("abc")

        assertEquals(WeightEvent.ShowMessage("Please enter a valid number"), vm.events.first())
        assertTrue(repo.entries.isEmpty())
    }

    @Test
    fun addWeight_atGoal_sendsGoalReachedEvent() = runTest {
        repo.goal = 150.0
        val vm = WeightViewModel(repo, userId = 1)

        vm.addWeight("150.2")

        // ShowMessage, WeightAdded, then GoalReached
        val events = vm.events.take(3).toList()
        assertEquals(WeightEvent.GoalReached(150.2, 150.0), events.last())
    }

    @Test
    fun setGoal_valid_updatesState() = runTest {
        val vm = WeightViewModel(repo, userId = 1)

        vm.setGoal("145")

        assertEquals(145.0, vm.uiState.value.goalWeight, 0.0)
        assertEquals(145.0, repo.goal, 0.0)
    }

    @Test
    fun setGoal_databaseFailure_showsError() = runTest {
        repo.failWrites = true
        val vm = WeightViewModel(repo, userId = 1)

        vm.setGoal("145")

        assertEquals(WeightEvent.ShowMessage("Failed to set goal weight"), vm.events.first())
        assertEquals(0.0, vm.uiState.value.goalWeight, 0.0)
    }

    @Test
    fun deleteEntry_removesItFromHistory() = runTest {
        repo.entries.add(WeightEntry(1, 170.0, "11/20/2026"))
        val vm = WeightViewModel(repo, userId = 1)

        vm.deleteEntry(vm.uiState.value.history.first())

        assertTrue(vm.uiState.value.history.isEmpty())
    }
}
