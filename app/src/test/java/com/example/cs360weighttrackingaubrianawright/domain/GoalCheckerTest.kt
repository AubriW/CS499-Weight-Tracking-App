package com.example.cs360weighttrackingaubrianawright.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalCheckerTest {

    @Test
    fun exactGoal_isReached() {
        assertTrue(GoalChecker.isGoalReached(150.0, 150.0))
    }

    @Test
    fun withinTolerance_isReached() {
        assertTrue(GoalChecker.isGoalReached(150.5, 150.0))
        assertTrue(GoalChecker.isGoalReached(149.5, 150.0))
    }

    @Test
    fun outsideTolerance_isNotReached() {
        assertFalse(GoalChecker.isGoalReached(151.0, 150.0))
    }

    @Test
    fun noGoalSet_isNeverReached() {
        assertFalse(GoalChecker.isGoalReached(0.0, 0.0))
        assertFalse(GoalChecker.isGoalReached(150.0, 0.0))
    }
}
