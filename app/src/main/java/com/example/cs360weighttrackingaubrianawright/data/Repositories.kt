// repository layer: the only part of the app that talks to the database
package com.example.cs360weighttrackingaubrianawright.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * these interfaces describe what the database can do without being tied to the
 * real database. that way the tests can swap in a simple fake version, so they
 * run without a phone or emulator.
 */
interface WeightDataSource {
    suspend fun getEntries(userId: Int): List<WeightEntry>
    suspend fun addWeight(userId: Int, weight: Double, date: LocalDate): Boolean
    suspend fun updateWeight(userId: Int, weightId: Int, weight: Double): Boolean
    suspend fun deleteWeight(userId: Int, weightId: Int): Boolean
    suspend fun getGoalWeight(userId: Int): Double
    suspend fun setGoalWeight(userId: Int, goalWeight: Double): Boolean
}

interface UserDataSource {
    /** returns true if the account was created, false if the username is taken. */
    suspend fun createUser(username: String, password: String): Boolean

    /** returns the user's id, or null if the login failed. */
    suspend fun login(username: String, password: String): Int?
}

/**
 * the real version that uses the sqlite database.
 * every call moves the database work to a background thread so it never
 * freezes the screen.
 */
class WeightRepository(
    private val db: DatabaseHelper,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : WeightDataSource {

    override suspend fun getEntries(userId: Int) = withContext(io) { db.getWeightEntries(userId) }

    override suspend fun addWeight(userId: Int, weight: Double, date: LocalDate) =
        withContext(io) { db.addWeight(userId, weight, date) }

    override suspend fun updateWeight(userId: Int, weightId: Int, weight: Double) =
        withContext(io) { db.updateWeight(userId, weightId, weight) }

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
