// Validation rules for everything the user types into the app
package com.example.cs360weighttrackingaubrianawright.domain

/** The result of checking a weight the user typed in. */
sealed class WeightResult {
    data class Valid(val weight: Double) : WeightResult()
    data class Invalid(val message: String) : WeightResult()
}

/** The result of checking a username, password, or phone number. */
sealed class TextResult {
    data class Valid(val value: String) : TextResult()
    data class Invalid(val message: String) : TextResult()
}

/**
 * All input validation in one place.
 *
 * In the original version, the same checks were copied into handleSetGoal() and
 * handleAddWeight() inside MainActivity. Pulling them out into this plain Kotlin
 * object removes the duplicate code and means the rules can be unit tested
 * without Android.
 */
object InputValidator {

    // Named constants instead of "magic numbers" in the code
    const val MIN_USERNAME_LENGTH = 3
    const val MIN_PASSWORD_LENGTH = 4
    const val MAX_REASONABLE_WEIGHT_LBS = 1500.0
    private const val MIN_PHONE_DIGITS = 10
    private const val MAX_PHONE_DIGITS = 15

    /**
     * Checks a weight typed by the user.
     * @param fieldName used in the error message, for example "goal weight".
     */
    fun validateWeight(input: String?, fieldName: String = "weight"): WeightResult {
        val text = input?.trim().orEmpty()
        if (text.isEmpty()) return WeightResult.Invalid("Please enter your $fieldName")

        // toDoubleOrNull() returns null instead of throwing like Double.parseDouble() did
        val weight = text.toDoubleOrNull()
            ?: return WeightResult.Invalid("Please enter a valid number")

        // "NaN" and "Infinity" parse as doubles, so they have to be rejected on purpose
        if (weight.isNaN() || weight.isInfinite()) {
            return WeightResult.Invalid("Please enter a valid number")
        }
        if (weight <= 0.0 || weight > MAX_REASONABLE_WEIGHT_LBS) {
            return WeightResult.Invalid("Please enter a valid weight")
        }
        return WeightResult.Valid(weight)
    }

    /** Checks the username field. Only length rules apply when creating an account. */
    fun validateUsername(input: String?, isNewAccount: Boolean): TextResult {
        val username = input?.trim().orEmpty()
        if (username.isEmpty()) return TextResult.Invalid("Please enter your username and password")
        if (isNewAccount && username.length < MIN_USERNAME_LENGTH) {
            return TextResult.Invalid("The username must be at least $MIN_USERNAME_LENGTH characters")
        }
        return TextResult.Valid(username)
    }

    /**
     * Checks the password field. Passwords are not trimmed, because spaces can be
     * part of a real password (the original version trimmed them).
     */
    fun validatePassword(input: String?, isNewAccount: Boolean): TextResult {
        val password = input.orEmpty()
        if (password.isBlank()) return TextResult.Invalid("Please enter your username and password")
        if (isNewAccount && password.length < MIN_PASSWORD_LENGTH) {
            return TextResult.Invalid("The password must be at least $MIN_PASSWORD_LENGTH characters")
        }
        return TextResult.Valid(password)
    }

    /**
     * Checks a phone number for SMS notifications. The original version accepted
     * anything that wasn't empty. Allows common formatting like (210) 555-0123.
     */
    fun validatePhone(input: String?): TextResult {
        val text = input?.trim().orEmpty()
        if (text.isEmpty()) return TextResult.Invalid("The phone number cannot be empty")

        val allowed = text.all { it.isDigit() || it in " ()-.+" }
        val digits = text.count { it.isDigit() }
        if (!allowed || digits < MIN_PHONE_DIGITS || digits > MAX_PHONE_DIGITS) {
            return TextResult.Invalid("Please enter a valid phone number")
        }
        return TextResult.Valid(text)
    }
}
