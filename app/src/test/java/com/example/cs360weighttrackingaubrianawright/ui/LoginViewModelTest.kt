package com.example.cs360weighttrackingaubrianawright.ui

import com.example.cs360weighttrackingaubrianawright.ui.login.LoginEvent
import com.example.cs360weighttrackingaubrianawright.ui.login.LoginViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private lateinit var users: FakeUserRepository
    private lateinit var vm: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        users = FakeUserRepository()
        vm = LoginViewModel(users)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createAccount_thenLogin_succeeds() = runTest {
        vm.createAccount("aub", "pass1234")
        vm.events.take(2).toList() // account created messages

        vm.login("aub", "pass1234")

        val events = vm.events.take(2).toList()
        assertEquals(LoginEvent.LoginSucceeded(1, "aub"), events.last())
    }

    @Test
    fun wrongPassword_showsGenericMessage() = runTest {
        users.createUser("aub", "pass1234")

        vm.login("aub", "wrong")

        assertEquals(LoginEvent.ShowMessage("Invalid username or password"), vm.events.first())
    }

    @Test
    fun duplicateUsername_isRejected() = runTest {
        users.createUser("aub", "pass1234")

        vm.createAccount("aub", "another1")

        assertEquals(LoginEvent.ShowMessage("This username is already in use, choose another."), vm.events.first())
    }

    @Test
    fun shortPasswordOnSignUp_isRejected() = runTest {
        vm.createAccount("aub", "abc1234")

        assertEquals(LoginEvent.ShowMessage("The password must be at least 8 characters"), vm.events.first())
    }

    @Test
    fun lockedAccount_showsMinutesLeft() = runTest {
        users.lockedMinutes = 3

        vm.login("aub", "whatever1")

        assertEquals(LoginEvent.ShowMessage("Too many failed attempts. Try again in 3 minutes."), vm.events.first())
    }

    @Test
    fun lockedAccount_oneMinute_usesSingularWord() = runTest {
        users.lockedMinutes = 1

        vm.login("aub", "whatever1")

        assertEquals(LoginEvent.ShowMessage("Too many failed attempts. Try again in 1 minute."), vm.events.first())
    }
}
