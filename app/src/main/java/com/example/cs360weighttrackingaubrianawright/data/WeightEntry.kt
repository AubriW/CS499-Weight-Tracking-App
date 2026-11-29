// model class for a single weight entry in the user's history
package com.example.cs360weighttrackingaubrianawright.data

import java.time.LocalDate

/**
 * one row of the weight history.
 *
 * enhancement two: the date is now a localdate instead of a "mm/dd/yyyy" string.
 * sorting strings sorts them alphabetically, so "12/01/2025" came after
 * "01/15/2026". localdate compares by the actual calendar date.
 */
data class WeightEntry(
    val id: Int,           // primary key from the weights table
    val weight: Double,    // weight in pounds
    val date: LocalDate    // day the weight was logged
)
