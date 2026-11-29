package com.example.cs360weighttrackingaubrianawright.ui

import com.example.cs360weighttrackingaubrianawright.ui.main.HistoryRange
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class WeightViewModelTest {

    private lateinit var repo: FakeWeightRepository
    private val today = LocalDate.of(2026, 11, 29)

    private val phones = FakePhoneRepository()

    private fun viewModel() = WeightViewModel(repo, userId = 1, phones = phones, today = { today })

    @Before
    fun setUp() {
        // viewmodelscope uses dispatchers.main, which doesn't exist in plain unit tests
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
        repo.seed(170.0, today.minusDays(1))

        val vm = viewModel()

        assertEquals(1, vm.uiState.value.history.size)
        assertEquals(160.0, vm.uiState.value.goalWeight, 0.0)
    }

    @Test
    fun history_isSortedByRealDate_newestFirst() = runTest {
        // added out of order, and across a year change (the old text sort got this wrong)
        repo.seed(170.0, LocalDate.of(2026, 1, 15))
        repo.seed(175.0, LocalDate.of(2025, 12, 1))
        repo.seed(165.0, LocalDate.of(2026, 11, 28))

        val vm = viewModel()

        val dates = vm.uiState.value.history.map { it.date }
        assertEquals(listOf(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 1, 15), LocalDate.of(2025, 12, 1)), dates)
    }

    @Test
    fun addWeight_valid_updatesHistory() = runTest {
        val vm = viewModel()

        vm.addWeight("175")

        assertEquals(175.0, vm.uiState.value.history.first().weight, 0.0)
        assertEquals(today, vm.uiState.value.history.first().date)
    }

    @Test
    fun addWeight_sameDayTwice_updatesInsteadOfDuplicating() = runTest {
        val vm = viewModel()

        vm.addWeight("175")
        vm.addWeight("174")

        assertEquals(1, repo.entries.size)
        assertEquals(174.0, repo.entries.single().weight, 0.0)
        assertEquals(1, vm.uiState.value.history.size)
    }

    @Test
    fun addWeight_invalid_showsMessageAndSavesNothing() = runTest {
        val vm = viewModel()

        vm.addWeight("abc")

        assertEquals(WeightEvent.ShowMessage("Please enter a valid number"), vm.events.first())
        assertTrue(repo.entries.isEmpty())
    }

    @Test
    fun addWeight_passingGoal_sendsGoalReached() = runTest {
        // losing weight: 151 yesterday, 149 today, goal 150 (the original app missed this)
        repo.goal = 150.0
        repo.seed(170.0, today.minusDays(10))
        repo.seed(151.0, today.minusDays(1))
        val vm = viewModel()

        vm.addWeight("149")

        val events = vm.events.take(3).toList()
        assertEquals(WeightEvent.GoalReached(149.0, 150.0), events.last())
    }

    @Test
    fun addWeight_alreadyPastGoal_doesNotNotifyAgain() = runTest {
        repo.goal = 150.0
        repo.seed(170.0, today.minusDays(10))
        repo.seed(149.0, today.minusDays(1))
        val vm = viewModel()

        vm.addWeight("148")

        val events = vm.events.take(2).toList()
        assertFalse(events.any { it is WeightEvent.GoalReached })
        assertTrue(vm.uiState.value.insights.goalReached)
    }

    @Test
    fun setRange_filtersHistoryWithBinarySearch() = runTest {
        repo.seed(180.0, today.minusDays(40))
        repo.seed(175.0, today.minusDays(20))
        repo.seed(172.0, today.minusDays(3))
        val vm = viewModel()

        vm.setRange(HistoryRange.WEEK)
        assertEquals(listOf(172.0), vm.uiState.value.history.map { it.weight })

        vm.setRange(HistoryRange.MONTH)
        assertEquals(listOf(172.0, 175.0), vm.uiState.value.history.map { it.weight })

        vm.setRange(HistoryRange.ALL)
        assertEquals(3, vm.uiState.value.history.size)
    }

    @Test
    fun insights_areCalculatedOnLoad() = runTest {
        repo.goal = 150.0
        repo.seed(160.0, today.minusDays(2))
        repo.seed(159.0, today.minusDays(1))
        repo.seed(158.0, today)

        val insights = viewModel().uiState.value.insights

        assertEquals(159.0, insights.movingAverage!!, 0.0001)
        assertEquals(-7.0, insights.weeklyChange!!, 0.0001)
        assertNotNull(insights.estimatedGoalDate)
    }

    @Test
    fun setGoal_valid_updatesState() = runTest {
        val vm = viewModel()

        vm.setGoal("145")

        assertEquals(145.0, vm.uiState.value.goalWeight, 0.0)
        assertEquals(145.0, repo.goal, 0.0)
    }

    @Test
    fun setGoal_databaseFailure_showsError() = runTest {
        repo.failWrites = true
        val vm = viewModel()

        vm.setGoal("145")

        assertEquals(WeightEvent.ShowMessage("Failed to set goal weight"), vm.events.first())
    }

    @Test
    fun goalReached_includesThisUsersPhoneNumber() = runTest {
        phones.phones[1] = "2105550123"
        repo.goal = 150.0
        repo.seed(170.0, today.minusDays(1))
        val vm = viewModel()

        vm.addWeight("150")

        val events = vm.events.take(3).toList()
        assertEquals(WeightEvent.GoalReached(150.0, 150.0, "2105550123"), events.last())
    }

    @Test
    fun claimLegacyPhone_onlyFillsAnEmptyNumber() = runTest {
        val vm = viewModel()

        vm.claimLegacyPhoneNumber("2105550123")
        assertEquals("2105550123", phones.phones[1])

        vm.claimLegacyPhoneNumber("9999999999")
        assertEquals("2105550123", phones.phones[1])
    }

    @Test
    fun deleteEntry_removesItFromHistory() = runTest {
        repo.seed(170.0, today.minusDays(1))
        val vm = viewModel()

        vm.deleteEntry(vm.uiState.value.history.first())

        assertTrue(vm.uiState.value.history.isEmpty())
    }
}
