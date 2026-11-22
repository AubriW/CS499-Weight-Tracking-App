// Manages the SQLite database for storing users and their weight entries
package com.example.cs360weighttrackingaubrianawright.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Low-level database access.
 *
 * In the original Java version, the Activities called this class directly on the
 * main (UI) thread. Now only the repositories talk to it, and they always call it
 * from a background thread.
 *
 * The schema is intentionally unchanged in this enhancement so existing user data
 * keeps working. Schema, password, and migration improvements are planned for the
 * databases enhancement.
 */
class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        // Database configuration
        private const val DATABASE_NAME = "WeightTracker.db"
        private const val DATABASE_VERSION = 1

        // Users table columns
        private const val TABLE_USERS = "users"
        private const val USER_ID = "id"
        private const val USER_USERNAME = "username"
        private const val USER_PASSWORD = "password"
        private const val USER_GOAL = "goal_weight"

        // Weights table columns
        private const val TABLE_WEIGHTS = "weights"
        private const val WEIGHT_ID = "id"
        private const val WEIGHT_USER_ID = "user_id"
        private const val WEIGHT_VALUE = "weight_value"
        private const val WEIGHT_DATE = "date"

        private const val DATE_PATTERN = "MM/dd/yyyy"

        /** Returned by [validateUser] when the login fails. */
        const val INVALID_USER_ID = -1
    }

    // Create the tables the first time the app runs
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE_USERS (" +
                "$USER_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$USER_USERNAME TEXT UNIQUE, " +
                "$USER_PASSWORD TEXT, " +
                "$USER_GOAL REAL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_WEIGHTS (" +
                "$WEIGHT_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$WEIGHT_USER_ID INTEGER, " +
                "$WEIGHT_VALUE REAL, " +
                "$WEIGHT_DATE TEXT)"
        )
    }

    // NOTE: This still drops all data on upgrade. A real migration is planned
    // for the databases enhancement.
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_WEIGHTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    // Add a new user account, returns true if it succeeded
    fun createUser(username: String, password: String): Boolean {
        val values = ContentValues().apply {
            put(USER_USERNAME, username)
            put(USER_PASSWORD, password)
        }
        return writableDatabase.insert(TABLE_USERS, null, values) != -1L
    }

    // Check the username and password, returns the user's ID or INVALID_USER_ID
    fun validateUser(username: String, password: String): Int {
        val query = "SELECT $USER_ID FROM $TABLE_USERS WHERE $USER_USERNAME = ? AND $USER_PASSWORD = ?"
        // use {} closes the cursor automatically, even if an exception is thrown
        return readableDatabase.rawQuery(query, arrayOf(username, password)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else INVALID_USER_ID
        }
    }

    // Get the user's goal weight, or 0.0 if no goal has been set
    fun getGoalWeight(userId: Int): Double {
        val query = "SELECT $USER_GOAL FROM $TABLE_USERS WHERE $USER_ID = ?"
        return readableDatabase.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0
        }
    }

    // Set or change the user's goal weight
    fun setGoalWeight(userId: Int, goalWeight: Double): Boolean {
        val values = ContentValues().apply { put(USER_GOAL, goalWeight) }
        val rows = writableDatabase.update(TABLE_USERS, values, "$USER_ID = ?", arrayOf(userId.toString()))
        return rows > 0
    }

    // Add a daily weight entry for the user
    fun addWeight(userId: Int, weight: Double): Boolean {
        val values = ContentValues().apply {
            put(WEIGHT_USER_ID, userId)
            put(WEIGHT_VALUE, weight)
            put(WEIGHT_DATE, currentDate())
        }
        return writableDatabase.insert(TABLE_WEIGHTS, null, values) != -1L
    }

    // Get all of the user's weight entries as a list of model objects
    // (the original version returned a raw Cursor to the Activity)
    fun getWeightEntries(userId: Int): List<WeightEntry> {
        val entries = mutableListOf<WeightEntry>()
        readableDatabase.query(
            TABLE_WEIGHTS,
            arrayOf(WEIGHT_ID, WEIGHT_VALUE, WEIGHT_DATE),
            "$WEIGHT_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null,
            "$WEIGHT_DATE DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                entries.add(
                    WeightEntry(
                        id = cursor.getInt(0),
                        weight = cursor.getDouble(1),
                        date = cursor.getString(2)
                    )
                )
            }
        }
        return entries
    }

    // Delete one weight entry, but only if it belongs to this user
    fun deleteWeight(userId: Int, weightId: Int): Boolean {
        val rows = writableDatabase.delete(
            TABLE_WEIGHTS,
            "$WEIGHT_ID = ? AND $WEIGHT_USER_ID = ?",
            arrayOf(weightId.toString(), userId.toString())
        )
        return rows > 0
    }

    private fun currentDate(): String =
        SimpleDateFormat(DATE_PATTERN, Locale.US).format(Date())
}
