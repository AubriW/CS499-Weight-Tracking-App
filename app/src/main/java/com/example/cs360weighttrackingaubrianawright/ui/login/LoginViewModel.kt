// Handles the login and create account logic for the login screen
package com.example.cs360weighttrackingaubrianawright.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
            val userId = users.login(username, password)
            if (userId != null) {
                _events.send(LoginEvent.ShowMessage("Login successful!"))
                _events.send(LoginEvent.LoginSucceeded(userId, username))
            } else {
                // Same message for a wrong username or wrong password
                _events.send(LoginEvent.ShowMessage("Invalid username or password"))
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

    // Returns the cleaned-up username and password, or null (after showing a message) if invalid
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
