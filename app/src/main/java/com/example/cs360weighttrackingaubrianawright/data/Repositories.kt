// Repository layer: the only part of the app that talks to the database
package com.example.cs360weighttrackingaubrianawright.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Interfaces let the ViewModels depend on "something that can load weights"
 * instead of the real database. That means the ViewModels can be unit tested
 * with simple fake classes, no Android device or emulator needed.
 */
interface WeightDataSource {
    suspend fun getEntries(userId: Int): List<WeightEntry>
    suspend fun addWeight(userId: Int, weight: Double): Boolean
    suspend fun deleteWeight(userId: Int, weightId: Int): Boolean
    suspend fun getGoalWeight(userId: Int): Double
    suspend fun setGoalWeight(userId: Int, goalWeight: Double): Boolean
}

interface UserDataSource {
    /** Returns true if the account was created, false if the username is taken. */
    suspend fun createUser(username: String, password: String): Boolean

    /** Returns the user's ID, or null if the login failed. */
    suspend fun login(username: String, password: String): Int?
}

/**
 * Real implementation backed by SQLite.
 * Every call switches to the IO dispatcher so database work never runs on the
 * main thread and can't freeze the screen.
 */
class WeightRepository(
    private val db: DatabaseHelper,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : WeightDataSource {

    override suspend fun getEntries(userId: Int) = withContext(io) { db.getWeightEntries(userId) }

    override suspend fun addWeight(userId: Int, weight: Double) = withContext(io) { db.addWeight(userId, weight) }

    override suspend fun deleteWeight(userId: Int, weightId: Int) =
        withContext(io) { db.deleteWeight(userId, weightId) }

    override suspend fun getGoalWeight(userId: Int) = withContext(io) { db.getGoalWeight(userId) }

    override suspend fun setGoalWeight(userId: Int, goalWeight: Double) =
        withContext(io) { db.setGoalWeight(userId, goalWeight) }
}

class UserRepository(
    private val db: DatabaseHelper,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : UserDataSource {

    override suspend fun createUser(username: String, password: String) =
        withContext(io) { db.createUser(username, password) }

    override suspend fun login(username: String, password: String): Int? = withContext(io) {
        val id = db.validateUser(username, password)
        if (id == DatabaseHelper.INVALID_USER_ID) null else id
    }
}
