package com.example.cs360weighttrackingaubrianawright.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalCheckerTest {

    @Test
    fun exactGoal_isReached() {
        assertTrue(GoalChecker.isGoalReached(150.0, 150.0, startWeight = 170.0))
    }

    @Test
    fun withinTolerance_isReached() {
        assertTrue(GoalChecker.isGoalReached(150.5, 150.0, startWeight = 170.0))
    }

    @Test
    fun losing_overshootingGoal_isReached() {
        // the original check missed this: 151 -> 149 with a goal of 150
        assertTrue(GoalChecker.isGoalReached(149.0, 150.0, startWeight = 170.0))
    }

    @Test
    fun losing_aboveGoal_isNotReached() {
        assertFalse(GoalChecker.isGoalReached(155.0, 150.0, startWeight = 170.0))
    }

    @Test
    fun gaining_overshootingGoal_isReached() {
        assertTrue(GoalChecker.isGoalReached(162.0, 160.0, startWeight = 140.0))
    }

    @Test
    fun gaining_belowGoal_isNotReached() {
        assertFalse(GoalChecker.isGoalReached(150.0, 160.0, startWeight = 140.0))
    }

    @Test
    fun noGoalSet_isNeverReached() {
        assertFalse(GoalChecker.isGoalReached(150.0, 0.0, startWeight = 150.0))
    }

    @Test
    fun direction_isDetectedFromStartWeight() {
        assertEquals(GoalChecker.Direction.LOSING, GoalChecker.direction(180.0, 150.0))
        assertEquals(GoalChecker.Direction.GAINING, GoalChecker.direction(130.0, 150.0))
        assertEquals(GoalChecker.Direction.MAINTAINING, GoalChecker.direction(150.2, 150.0))
    }
}
