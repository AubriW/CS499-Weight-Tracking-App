package com.example.cs360weighttrackingaubrianawright.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidatorTest {

    // ---------- weight ----------

    @Test
    fun validWeight_isAccepted() {
        assertEquals(WeightResult.Valid(180.5), InputValidator.validateWeight("180.5"))
    }

    @Test
    fun weightWithSpaces_isTrimmedAndAccepted() {
        assertEquals(WeightResult.Valid(150.0), InputValidator.validateWeight("  150  "))
    }

    @Test
    fun emptyWeight_usesFieldNameInMessage() {
        val result = InputValidator.validateWeight("", "goal weight")
        assertEquals(WeightResult.Invalid("Please enter your goal weight"), result)
    }

    @Test
    fun nullWeight_isRejected() {
        assertTrue(InputValidator.validateWeight(null) is WeightResult.Invalid)
    }

    @Test
    fun textInsteadOfNumber_isRejected() {
        assertEquals(WeightResult.Invalid("Please enter a valid number"), InputValidator.validateWeight("abc"))
    }

    @Test
    fun nanAndInfinity_areRejected() {
        assertTrue(InputValidator.validateWeight("NaN") is WeightResult.Invalid)
        assertTrue(InputValidator.validateWeight("Infinity") is WeightResult.Invalid)
    }

    @Test
    fun zeroAndNegativeWeights_areRejected() {
        assertEquals(WeightResult.Invalid("Please enter a valid weight"), InputValidator.validateWeight("0"))
        assertEquals(WeightResult.Invalid("Please enter a valid weight"), InputValidator.validateWeight("-5"))
    }

    @Test
    fun unrealisticWeight_isRejected() {
        assertTrue(InputValidator.validateWeight("99999") is WeightResult.Invalid)
    }

    @Test
    fun maxWeight_isAccepted() {
        assertTrue(InputValidator.validateWeight("1500") is WeightResult.Valid)
    }

    // ---------- username / password ----------

    @Test
    fun shortUsername_rejectedOnlyForNewAccounts() {
        assertTrue(InputValidator.validateUsername("ab", isNewAccount = true) is TextResult.Invalid)
        assertTrue(InputValidator.validateUsername("ab", isNewAccount = false) is TextResult.Valid)
    }

    @Test
    fun shortPassword_rejectedForNewAccounts() {
        assertTrue(InputValidator.validatePassword("abc1234", isNewAccount = true) is TextResult.Invalid)
        assertTrue(InputValidator.validatePassword("abcd1234", isNewAccount = true) is TextResult.Valid)
        // existing accounts can still log in with an older, shorter password
        assertTrue(InputValidator.validatePassword("abcd", isNewAccount = false) is TextResult.Valid)
    }

    @Test
    fun blankPassword_isRejected() {
        assertTrue(InputValidator.validatePassword("   ", isNewAccount = false) is TextResult.Invalid)
    }

    @Test
    fun passwordSpaces_areKept() {
        assertEquals(TextResult.Valid(" pass word "), InputValidator.validatePassword(" pass word ", false))
    }

    // ---------- phone ----------

    @Test
    fun formattedPhone_isAccepted() {
        assertTrue(InputValidator.validatePhone("(210) 555-0123") is TextResult.Valid)
        assertTrue(InputValidator.validatePhone("+1 210 555 0123") is TextResult.Valid)
    }

    @Test
    fun badPhones_areRejected() {
        assertTrue(InputValidator.validatePhone("") is TextResult.Invalid)
        assertTrue(InputValidator.validatePhone("12345") is TextResult.Invalid)
        assertTrue(InputValidator.validatePhone("210-555-HELP") is TextResult.Invalid)
    }
}
