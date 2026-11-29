// checks if the user has reached their goal weight
package com.example.cs360weighttrackingaubrianawright.domain

import kotlin.math.abs

/*
 * enhancement two: the goal check now knows which direction the user is going.
 *
 * the old check only counted a weight if it was within half a pound of the goal.
 * so if someone trying to lose weight went from 151 straight to 149 with a goal
 * of 150, they passed their goal but never got a notification. now the app uses
 * their starting weight to figure out if they're losing or gaining, and any
 * weight at or past the goal counts.
 */
object GoalChecker {

    // weights this close to the goal always count, in either direction
    const val GOAL_TOLERANCE_LBS = 0.5

    enum class Direction { LOSING, GAINING, MAINTAINING }

    // figures out which way the user is trying to go based on where they started
    fun direction(startWeight: Double, goalWeight: Double): Direction = when {
        startWeight - goalWeight > GOAL_TOLERANCE_LBS -> Direction.LOSING
        goalWeight - startWeight > GOAL_TOLERANCE_LBS -> Direction.GAINING
        else -> Direction.MAINTAINING
    }

    // startweight is the user's first logged weight. if they don't have any history yet, pass in the current weight.
    fun isGoalReached(currentWeight: Double, goalWeight: Double, startWeight: Double): Boolean {
        // a goal of 0 means the user hasn't set one yet
        if (goalWeight <= 0.0) return false
        if (abs(currentWeight - goalWeight) <= GOAL_TOLERANCE_LBS) return true

        return when (direction(startWeight, goalWeight)) {
            Direction.LOSING -> currentWeight <= goalWeight
            Direction.GAINING -> currentWeight >= goalWeight
            Direction.MAINTAINING -> false
        }
    }
}
