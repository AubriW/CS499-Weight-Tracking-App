// Decides whether the user has reached their goal weight
package com.example.cs360weighttrackingaubrianawright.domain

import kotlin.math.abs

/**
 * In the original version this exact check was written twice: once in
 * MainActivity and again in NotificationHelper. If one copy changed and the
 * other didn't, the toast and the SMS could disagree. Now there is one source
 * of truth.
 *
 * The logic is the same as before (within 0.5 lbs). Making it direction-aware,
 * so overshooting the goal still counts, is planned for the algorithms enhancement.
 */
object GoalChecker {

    /** How close (in pounds) a weight has to be to count as reaching the goal. */
    const val GOAL_TOLERANCE_LBS = 0.5

    fun isGoalReached(currentWeight: Double, goalWeight: Double): Boolean {
        // A goal of 0 means the user hasn't set one yet
        if (goalWeight <= 0.0) return false
        return abs(currentWeight - goalWeight) <= GOAL_TOLERANCE_LBS
    }
}
