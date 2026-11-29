// handles the login and create account logic for the login screen
package com.example.cs360weighttrackingaubrianawright.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cs360weighttrackingaubrianawright.data.LoginResult
import com.example.cs360weighttrackingaubrianawright.data.UserDataSource
import com.example.cs360weighttrackingaubrianawright.domain.InputValidator
import com.example.cs360weighttrackingaubrianawright.domain.TextResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed class LoginEvent {
    data class ShowMessage(val message: String) : LoginEvent()
    data class LoginSucceeded(val userId: Int, val username: String) : LoginEvent()
    object AccountCreated : LoginEvent()
}

class LoginViewModel(private val users: UserDataSource) : ViewModel() {

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun login(usernameInput: String, passwordInput: String) {
        val credentials = validate(usernameInput, passwordInput, isNewAccount = false) ?: return
        val (username, password) = credentials

        viewModelScope.launch {
            when (val result = users.login(username, password)) {
                is LoginResult.Success -> {
                    _events.send(LoginEvent.ShowMessage("Login successful!"))
                    _events.send(LoginEvent.LoginSucceeded(result.userId, username))
                }
                // same message for a wrong username or wrong password, so the app
                // doesn't tell an attacker which usernames are real
                LoginResult.InvalidCredentials ->
                    _events.send(LoginEvent.ShowMessage("Invalid username or password"))
                // enhancement three: too many wrong passwords locks the account for a few minutes
                is LoginResult.LockedOut -> {
                    val unit = if (result.minutesLeft == 1) "minute" else "minutes"
                    _events.send(
                        LoginEvent.ShowMessage("Too many failed attempts. Try again in ${result.minutesLeft} $unit.")
                    )
                }
            }
        }
    }

    fun createAccount(usernameInput: String, passwordInput: String) {
        val credentials = validate(usernameInput, passwordInput, isNewAccount = true) ?: return
        val (username, password) = credentials

        viewModelScope.launch {
            if (users.createUser(username, password)) {
                _events.send(LoginEvent.ShowMessage("Your account is created, please login."))
                _events.send(LoginEvent.AccountCreated)
            } else {
                _events.send(LoginEvent.ShowMessage("This username is already in use, choose another."))
            }
        }
    }

    // returns the cleaned-up username and password, or null (after showing a message) if invalid
    private fun validate(usernameInput: String, passwordInput: String, isNewAccount: Boolean): Pair<String, String>? {
        val username = when (val r = InputValidator.validateUsername(usernameInput, isNewAccount)) {
            is TextResult.Invalid -> { showMessage(r.message); return null }
            is TextResult.Valid -> r.value
        }
        val password = when (val r = InputValidator.validatePassword(passwordInput, isNewAccount)) {
            is TextResult.Invalid -> { showMessage(r.message); return null }
            is TextResult.Valid -> r.value
        }
        return username to password
    }

    private fun showMessage(message: String) {
        viewModelScope.launch { _events.send(LoginEvent.ShowMessage(message)) }
    }
}
