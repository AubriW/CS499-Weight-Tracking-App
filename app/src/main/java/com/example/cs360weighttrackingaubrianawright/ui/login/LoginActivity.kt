// login screen: the first screen the user sees
package com.example.cs360weighttrackingaubrianawright.ui.login

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cs360weighttrackingaubrianawright.data.SessionManager
import com.example.cs360weighttrackingaubrianawright.data.UserRepository
import com.example.cs360weighttrackingaubrianawright.data.db.AppDatabase
import com.example.cs360weighttrackingaubrianawright.databinding.ActivityLoginBinding
import com.example.cs360weighttrackingaubrianawright.ui.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var session: SessionManager

    private val viewModel: LoginViewModel by viewModels {
        viewModelFactory {
            initializer { LoginViewModel(UserRepository(AppDatabase.getInstance(applicationContext).userDao())) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionManager(this)

        // skip the login screen if the user is already logged in
        if (session.isLoggedIn) {
            goToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.loginButton.setOnClickListener {
            viewModel.login(binding.usernameField.text.toString(), binding.passwordField.text.toString())
        }
        binding.createAccountButton.setOnClickListener {
            viewModel.createAccount(binding.usernameField.text.toString(), binding.passwordField.text.toString())
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect { event -> handleEvent(event) }
            }
        }
    }

    private fun handleEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.ShowMessage ->
                Toast.makeText(this, event.message, Toast.LENGTH_SHORT).show()
            is LoginEvent.LoginSucceeded -> {
                session.startSession(event.userId, event.username)
                goToMain()
            }
            LoginEvent.AccountCreated -> {
                binding.usernameField.text.clear()
                binding.passwordField.text.clear()
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish() // close the login screen so the back button doesn't return to it
    }
}
