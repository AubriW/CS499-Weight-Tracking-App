package com.example.cs360weighttrackingaubrianawright.ui

import com.example.cs360weighttrackingaubrianawright.data.UserDataSource
import com.example.cs360weighttrackingaubrianawright.data.WeightDataSource
import com.example.cs360weighttrackingaubrianawright.data.WeightEntry

/** In-memory stand-in for the database so ViewModels can be tested without Android. */
class FakeWeightRepository(var goal: Double = 0.0) : WeightDataSource {
    val entries = mutableListOf<WeightEntry>()
    var failWrites = false
    private var nextId = 1

    override suspend fun getEntries(userId: Int) = entries.toList()

    override suspend fun addWeight(userId: Int, weight: Double): Boolean {
        if (failWrites) return false
        entries.add(0, WeightEntry(nextId++, weight, "11/22/2026"))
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

    override suspend fun login(username: String, password: String): Int? =
        users[username]?.takeIf { it.second == password }?.first
}
