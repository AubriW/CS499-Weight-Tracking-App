package com.example.cs360weighttrackingaubrianawright.ui

import com.example.cs360weighttrackingaubrianawright.data.LoginResult
import com.example.cs360weighttrackingaubrianawright.data.PhoneDataSource
import com.example.cs360weighttrackingaubrianawright.data.UserDataSource
import com.example.cs360weighttrackingaubrianawright.data.WeightDataSource
import com.example.cs360weighttrackingaubrianawright.data.WeightEntry
import java.time.LocalDate

/** in-memory stand-in for the database so viewmodels can be tested without android. */
class FakeWeightRepository(var goal: Double = 0.0) : WeightDataSource {
    val entries = mutableListOf<WeightEntry>()
    var failWrites = false
    private var nextId = 1

    fun seed(weight: Double, date: LocalDate) {
        entries.add(WeightEntry(nextId++, weight, date))
    }

    override suspend fun getEntries(userId: Int) = entries.toList()

    override suspend fun addWeight(userId: Int, weight: Double, date: LocalDate): Boolean {
        if (failWrites) return false
        entries.add(WeightEntry(nextId++, weight, date))
        return true
    }

    override suspend fun updateWeight(userId: Int, weightId: Int, weight: Double): Boolean {
        if (failWrites) return false
        val index = entries.indexOfFirst { it.id == weightId }
        if (index < 0) return false
        entries[index] = entries[index].copy(weight = weight)
        return true
    }

    override suspend fun deleteWeight(userId: Int, weightId: Int) = entries.removeAll { it.id == weightId }

    override suspend fun getGoalWeight(userId: Int) = goal

    override suspend fun setGoalWeight(userId: Int, goalWeight: Double): Boolean {
        if (failWrites) return false
        goal = goalWeight
        return true
    }
}

class FakeUserRepository : UserDataSource {
    val users = mutableMapOf<String, Pair<Int, String>>()

    override suspend fun createUser(username: String, password: String): Boolean {
        if (username in users) return false
        users[username] = (users.size + 1) to password
        return true
    }

    var lockedMinutes: Int? = null

    override suspend fun login(username: String, password: String): LoginResult {
        lockedMinutes?.let { return LoginResult.LockedOut(it) }
        val id = users[username]?.takeIf { it.second == password }?.first
        return if (id != null) LoginResult.Success(id) else LoginResult.InvalidCredentials
    }
}

class FakePhoneRepository : PhoneDataSource {
    val phones = mutableMapOf<Int, String?>()

    override suspend fun getPhoneNumber(userId: Int) = phones[userId]

    override suspend fun setPhoneNumber(userId: Int, phoneNumber: String?): Boolean {
        phones[userId] = phoneNumber
        return true
    }
}
