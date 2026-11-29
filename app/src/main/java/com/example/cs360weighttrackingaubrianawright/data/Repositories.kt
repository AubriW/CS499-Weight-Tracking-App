// repository layer: the only part of the app that talks to the database
package com.example.cs360weighttrackingaubrianawright.data

import android.database.sqlite.SQLiteException
import com.example.cs360weighttrackingaubrianawright.data.db.UserDao
import com.example.cs360weighttrackingaubrianawright.data.db.UserEntity
import com.example.cs360weighttrackingaubrianawright.data.db.WeightDao
import com.example.cs360weighttrackingaubrianawright.data.db.WeightEntity
import com.example.cs360weighttrackingaubrianawright.security.HashedPassword
import com.example.cs360weighttrackingaubrianawright.security.LoginPolicy
import com.example.cs360weighttrackingaubrianawright.security.PasswordHasher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/*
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

// enhancement three: login can now end three different ways instead of just yes or no
sealed class LoginResult {
    data class Success(val userId: Int) : LoginResult()
    object InvalidCredentials : LoginResult()
    data class LockedOut(val minutesLeft: Int) : LoginResult()
}

interface UserDataSource {
    // returns true if the account was created, false if the username is taken
    suspend fun createUser(username: String, password: String): Boolean
    suspend fun login(username: String, password: String): LoginResult
}

// enhancement three: each user now has their own phone number saved in the database
interface PhoneDataSource {
    suspend fun getPhoneNumber(userId: Int): String?
    suspend fun setPhoneNumber(userId: Int, phoneNumber: String?): Boolean
}

/*
 * the real version that uses the room database.
 * every call moves the database work to a background thread so it never
 * freezes the screen.
 */
class WeightRepository(
    private val dao: WeightDao,
    private val users: UserDao,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : WeightDataSource {

    override suspend fun getEntries(userId: Int) = withContext(io) {
        dao.getEntries(userId).map { WeightEntry(it.id, it.weight, it.date) }
    }

    override suspend fun addWeight(userId: Int, weight: Double, date: LocalDate) = withContext(io) {
        // if the database rules reject the row (like a second entry on the same day),
        // sqlite throws an exception, so we catch it and report false instead of crashing
        safely { dao.insert(WeightEntity(userId = userId, weight = weight, date = date)) > 0 }
    }

    override suspend fun updateWeight(userId: Int, weightId: Int, weight: Double) = withContext(io) {
        safely { dao.updateWeight(userId, weightId, weight) > 0 }
    }

    override suspend fun deleteWeight(userId: Int, weightId: Int) = withContext(io) {
        safely { dao.delete(userId, weightId) > 0 }
    }

    override suspend fun getGoalWeight(userId: Int) = withContext(io) {
        users.getGoalWeight(userId) ?: 0.0
    }

    override suspend fun setGoalWeight(userId: Int, goalWeight: Double) = withContext(io) {
        safely { users.setGoalWeight(userId, goalWeight) > 0 }
    }
}

class UserRepository(
    private val dao: UserDao,
    private val hasher: PasswordHasher = PasswordHasher(),
    private val now: () -> Long = { System.currentTimeMillis() },
    private val io: CoroutineDispatcher = Dispatchers.IO
) : UserDataSource, PhoneDataSource {

    override suspend fun createUser(username: String, password: String) = withContext(io) {
        val hashed = hasher.hash(password)
        val user = UserEntity(
            username = username,
            passwordHash = hashed.hash,
            passwordSalt = hashed.salt,
            hashIterations = hashed.iterations
        )
        // insert gives back -1 when the unique username index blocks a duplicate
        safely { dao.insert(user) > 0 }
    }

    override suspend fun login(username: String, password: String): LoginResult = withContext(io) {
        val user = dao.findByUsername(username)
        if (user == null) {
            // still hash something so a wrong username takes about as long as a wrong
            // password. otherwise an attacker could tell which usernames exist by timing it.
            hasher.hash(password)
            return@withContext LoginResult.InvalidCredentials
        }

        val time = now()
        val state = LoginPolicy.State(user.failedAttempts, user.lockedUntil)
        if (LoginPolicy.isLocked(state, time)) {
            return@withContext LoginResult.LockedOut(LoginPolicy.minutesLeft(state, time))
        }

        val stored = HashedPassword(user.passwordHash, user.passwordSalt, user.hashIterations)
        if (hasher.verify(password, stored)) {
            if (user.failedAttempts != 0 || user.lockedUntil != 0L) {
                dao.updateLoginState(user.id, LoginPolicy.cleared.failedAttempts, LoginPolicy.cleared.lockedUntil)
            }
            // if this password was hashed with fewer rounds than we use now, upgrade it
            if (hasher.needsRehash(stored)) {
                val fresh = hasher.hash(password)
                dao.updatePassword(user.id, fresh.hash, fresh.salt, fresh.iterations)
            }
            return@withContext LoginResult.Success(user.id)
        }

        val next = LoginPolicy.afterFailure(state, time)
        dao.updateLoginState(user.id, next.failedAttempts, next.lockedUntil)
        if (LoginPolicy.isLocked(next, time)) {
            LoginResult.LockedOut(LoginPolicy.minutesLeft(next, time))
        } else {
            LoginResult.InvalidCredentials
        }
    }

    override suspend fun getPhoneNumber(userId: Int) = withContext(io) { dao.getPhoneNumber(userId) }

    override suspend fun setPhoneNumber(userId: Int, phoneNumber: String?) = withContext(io) {
        safely { dao.setPhoneNumber(userId, phoneNumber) > 0 }
    }
}

// runs a database write and turns a rejected write into false instead of a crash
private inline fun safely(block: () -> Boolean): Boolean =
    try {
        block()
    } catch (e: SQLiteException) {
        false
    }
