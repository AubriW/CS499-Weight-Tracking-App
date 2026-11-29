// manages the sqlite database for storing users and their weight entries
package com.example.cs360weighttrackingaubrianawright.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.cs360weighttrackingaubrianawright.domain.DateFormats
import java.time.LocalDate

/**
 * this class talks directly to the database.
 *
 * in the original java version, the activities called this class directly on the
 * main (ui) thread. now only the repositories talk to it, and they always call it
 * from a background thread.
 *
 * the table layout is on purpose the same in this enhancement so existing user data
 * keeps working. table, password, and upgrade improvements are planned for the
 * databases enhancement.
 */
class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        // database configuration
        private const val DATABASE_NAME = "WeightTracker.db"
        private const val DATABASE_VERSION = 1

        // users table columns
        private const val TABLE_USERS = "users"
        private const val USER_ID = "id"
        private const val USER_USERNAME = "username"
        private const val USER_PASSWORD = "password"
        private const val USER_GOAL = "goal_weight"

        // weights table columns
        private const val TABLE_WEIGHTS = "weights"
        private const val WEIGHT_ID = "id"
        private const val WEIGHT_USER_ID = "user_id"
        private const val WEIGHT_VALUE = "weight_value"
        private const val WEIGHT_DATE = "date"

        /** returned by [validateuser] when the login fails. */
        const val INVALID_USER_ID = -1
    }

    // create the tables the first time the app runs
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

    // note: this still drops all data on upgrade. a real migration is planned
    // for the databases enhancement.
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_WEIGHTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    // add a new user account, returns true if it succeeded
    fun createUser(username: String, password: String): Boolean {
        val values = ContentValues().apply {
            put(USER_USERNAME, username)
            put(USER_PASSWORD, password)
        }
        return writableDatabase.insert(TABLE_USERS, null, values) != -1L
    }

    // check the username and password, returns the user's id or invalid_user_id
    fun validateUser(username: String, password: String): Int {
        val query = "SELECT $USER_ID FROM $TABLE_USERS WHERE $USER_USERNAME = ? AND $USER_PASSWORD = ?"
        // use {} closes the cursor for us, even if something goes wrong
        return readableDatabase.rawQuery(query, arrayOf(username, password)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else INVALID_USER_ID
        }
    }

    // get the user's goal weight, or 0.0 if no goal has been set
    fun getGoalWeight(userId: Int): Double {
        val query = "SELECT $USER_GOAL FROM $TABLE_USERS WHERE $USER_ID = ?"
        return readableDatabase.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0
        }
    }

    // set or change the user's goal weight
    fun setGoalWeight(userId: Int, goalWeight: Double): Boolean {
        val values = ContentValues().apply { put(USER_GOAL, goalWeight) }
        val rows = writableDatabase.update(TABLE_USERS, values, "$USER_ID = ?", arrayOf(userId.toString()))
        return rows > 0
    }

    // add a weight entry for the user on the given day.
    // enhancement two: dates are now saved as yyyy-mm-dd so they sort correctly.
    fun addWeight(userId: Int, weight: Double, date: LocalDate): Boolean {
        val values = ContentValues().apply {
            put(WEIGHT_USER_ID, userId)
            put(WEIGHT_VALUE, weight)
            put(WEIGHT_DATE, DateFormats.toStorage(date))
        }
        return writableDatabase.insert(TABLE_WEIGHTS, null, values) != -1L
    }

    // enhancement two: change the weight on an existing entry, so a second
    // entry on the same day replaces the first instead of creating a duplicate
    fun updateWeight(userId: Int, weightId: Int, weight: Double): Boolean {
        val values = ContentValues().apply { put(WEIGHT_VALUE, weight) }
        val rows = writableDatabase.update(
            TABLE_WEIGHTS,
            values,
            "$WEIGHT_ID = ? AND $WEIGHT_USER_ID = ?",
            arrayOf(weightId.toString(), userId.toString())
        )
        return rows > 0
    }

    // get all of the user's weight entries as a list of model objects
    // (the original version handed the raw cursor to the screen).
    // sorting by date now happens in weightviewmodel, because older entries are
    // stored as mm/dd/yyyy text, which the database can't sort by date correctly.
    fun getWeightEntries(userId: Int): List<WeightEntry> {
        val entries = mutableListOf<WeightEntry>()
        readableDatabase.query(
            TABLE_WEIGHTS,
            arrayOf(WEIGHT_ID, WEIGHT_VALUE, WEIGHT_DATE),
            "$WEIGHT_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null,
            "$WEIGHT_ID ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                // reads both the new and old date formats. a row with an unreadable
                // date is skipped instead of crashing the whole screen.
                val date = DateFormats.parseStored(cursor.getString(2)) ?: continue
                entries.add(
                    WeightEntry(
                        id = cursor.getInt(0),
                        weight = cursor.getDouble(1),
                        date = date
                    )
                )
            }
        }
        return entries
    }

    // delete one weight entry, but only if it belongs to this user
    fun deleteWeight(userId: Int, weightId: Int): Boolean {
        val rows = writableDatabase.delete(
            TABLE_WEIGHTS,
            "$WEIGHT_ID = ? AND $WEIGHT_USER_ID = ?",
            arrayOf(weightId.toString(), userId.toString())
        )
        return rows > 0
    }
}
