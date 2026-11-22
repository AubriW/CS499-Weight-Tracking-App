// Model class for a single weight entry in the user's history
package com.example.cs360weighttrackingaubrianawright.data

/**
 * One row of the weight history.
 * Using a data class gives us equals(), hashCode(), and copy() for free, which
 * the RecyclerView's DiffUtil uses to figure out which rows changed.
 */
data class WeightEntry(
    val id: Int,          // Primary key from the weights table
    val weight: Double,   // Weight in pounds
    val date: String      // Date the weight was logged
)
