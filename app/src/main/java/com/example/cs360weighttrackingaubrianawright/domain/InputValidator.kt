// validation rules for everything the user types into the app
package com.example.cs360weighttrackingaubrianawright.domain

/** the result of checking a weight the user typed in. */
sealed class WeightResult {
    data class Valid(val weight: Double) : WeightResult()
    data class Invalid(val message: String) : WeightResult()
}

/** the result of checking a username, password, or phone number. */
sealed class TextResult {
    data class Valid(val value: String) : TextResult()
    data class Invalid(val message: String) : TextResult()
}

/**
 * all input validation in one place.
 *
 * in the original version, the same checks were copied into handlesetgoal() and
 * handleaddweight() inside mainactivity. putting them here means there's only one
 * copy to keep up with, and the rules can be tested without android.
 */
object InputValidator {

    // named constants instead of "magic numbers" in the code
    const val MIN_USERNAME_LENGTH = 3
    // enhancement three: raised from 4 to 8 characters for new accounts
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_REASONABLE_WEIGHT_LBS = 1500.0
    private const val MIN_PHONE_DIGITS = 10
    private const val MAX_PHONE_DIGITS = 15

    /**
     * checks a weight typed by the user.
     * @param fieldname used in the error message, for example "goal weight".
     */
    fun validateWeight(input: String?, fieldName: String = "weight"): WeightResult {
        val text = input?.trim().orEmpty()
        if (text.isEmpty()) return WeightResult.Invalid("Please enter your $fieldName")

        // todoubleornull() gives back null instead of crashing like double.parsedouble() did
        val weight = text.toDoubleOrNull()
            ?: return WeightResult.Invalid("Please enter a valid number")

        // "nan" and "infinity" count as numbers in kotlin, so we have to block them on purpose
        if (weight.isNaN() || weight.isInfinite()) {
            return WeightResult.Invalid("Please enter a valid number")
        }
        if (weight <= 0.0 || weight > MAX_REASONABLE_WEIGHT_LBS) {
            return WeightResult.Invalid("Please enter a valid weight")
        }
        return WeightResult.Valid(weight)
    }

    /** checks the username field. only length rules apply when creating an account. */
    fun validateUsername(input: String?, isNewAccount: Boolean): TextResult {
        val username = input?.trim().orEmpty()
        if (username.isEmpty()) return TextResult.Invalid("Please enter your username and password")
        if (isNewAccount && username.length < MIN_USERNAME_LENGTH) {
            return TextResult.Invalid("The username must be at least $MIN_USERNAME_LENGTH characters")
        }
        return TextResult.Valid(username)
    }

    /**
     * checks the password field. passwords are not trimmed, because spaces can be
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
     * checks a phone number for sms notifications. the original version accepted
     * anything that wasn't empty. allows common formatting like (210) 555-0123.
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
