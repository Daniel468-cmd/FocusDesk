package com.example.focusdesk

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserProfile(
    val id: Long,
    val fullName: String,
    val email: String,
    val role: String,
    val preferredDurationSec: Int,
    val luxThreshold: Float
)

data class FocusSessionItem(
    val id: Long,
    val userId: Long,
    val title: String,
    val note: String,
    val durationSec: Int,
    val completed: Boolean,
    val timestamp: String
)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "focusdesk.db"
        private const val DATABASE_VERSION = 2

        private const val TABLE_USERS = "users"
        private const val COL_USER_ID = "id"
        private const val COL_USER_NAME = "full_name"
        private const val COL_USER_EMAIL = "email"
        private const val COL_USER_PASS_HASH = "password_hash"
        private const val COL_USER_PIN_HASH = "pin_hash"
        private const val COL_USER_ROLE = "role"
        private const val COL_USER_DURATION = "preferred_duration_sec"
        private const val COL_USER_LUX = "lux_threshold"

        private const val TABLE_SESSIONS = "sessions"
        private const val COL_SESS_ID = "id"
        private const val COL_SESS_USER_ID = "user_id"
        private const val COL_SESS_TITLE = "title"
        private const val COL_SESS_NOTE = "note"
        private const val COL_SESS_DURATION = "duration_sec"
        private const val COL_SESS_COMPLETED = "completed"
        private const val COL_SESS_TIMESTAMP = "timestamp"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                $COL_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_USER_NAME TEXT NOT NULL,
                $COL_USER_EMAIL TEXT UNIQUE NOT NULL,
                $COL_USER_PASS_HASH TEXT NOT NULL,
                $COL_USER_PIN_HASH TEXT NOT NULL,
                $COL_USER_ROLE TEXT NOT NULL,
                $COL_USER_DURATION INTEGER NOT NULL,
                $COL_USER_LUX REAL NOT NULL
            )
        """.trimIndent()

        val createSessionsTable = """
            CREATE TABLE $TABLE_SESSIONS (
                $COL_SESS_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SESS_USER_ID INTEGER NOT NULL,
                $COL_SESS_TITLE TEXT NOT NULL,
                $COL_SESS_NOTE TEXT,
                $COL_SESS_DURATION INTEGER NOT NULL,
                $COL_SESS_COMPLETED INTEGER NOT NULL,
                $COL_SESS_TIMESTAMP TEXT NOT NULL
            )
        """.trimIndent()

        db.execSQL(createUsersTable)
        db.execSQL(createSessionsTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SESSIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    private fun hashSecret(secret: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(secret.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun registerUser(
        fullName: String,
        email: String,
        password: String,
        pinCode: String,
        role: String,
        preferredDurationSec: Int,
        luxThreshold: Float
    ): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_USER_NAME, fullName.trim())
            put(COL_USER_EMAIL, email.trim().lowercase(Locale.getDefault()))
            put(COL_USER_PASS_HASH, hashSecret(password))
            put(COL_USER_PIN_HASH, hashSecret(pinCode))
            put(COL_USER_ROLE, role)
            put(COL_USER_DURATION, preferredDurationSec)
            put(COL_USER_LUX, luxThreshold)
        }
        return db.insert(TABLE_USERS, null, values)
    }

    fun loginUser(email: String, password: String): UserProfile? {
        val db = readableDatabase
        val cleanEmail = email.trim().lowercase(Locale.getDefault())
        val passHash = hashSecret(password)

        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COL_USER_EMAIL = ? AND $COL_USER_PASS_HASH = ?",
            arrayOf(cleanEmail, passHash),
            null, null, null
        )

        cursor.use {
            if (it.moveToFirst()) {
                return extractUser(it)
            }
        }
        return null
    }

    fun loginWithPin(userId: Long, pinCode: String): UserProfile? {
        val db = readableDatabase
        val pinHash = hashSecret(pinCode)

        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COL_USER_ID = ? AND $COL_USER_PIN_HASH = ?",
            arrayOf(userId.toString(), pinHash),
            null, null, null
        )

        cursor.use {
            if (it.moveToFirst()) {
                return extractUser(it)
            }
        }
        return null
    }

    fun getUserById(userId: Long): UserProfile? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COL_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null, null
        )

        cursor.use {
            if (it.moveToFirst()) {
                return extractUser(it)
            }
        }
        return null
    }

    private fun extractUser(cursor: android.database.Cursor): UserProfile {
        return UserProfile(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID)),
            fullName = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME)),
            email = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_EMAIL)),
            role = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_ROLE)),
            preferredDurationSec = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_DURATION)),
            luxThreshold = cursor.getFloat(cursor.getColumnIndexOrThrow(COL_USER_LUX))
        )
    }

    fun updateUserPreferredDuration(userId: Long, newDurationSec: Int) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_USER_DURATION, newDurationSec)
        }
        db.update(TABLE_USERS, values, "$COL_USER_ID = ?", arrayOf(userId.toString()))
    }

    fun createSession(
        userId: Long,
        title: String,
        note: String,
        durationSec: Int,
        completed: Boolean
    ): Long {
        val db = writableDatabase
        val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        val now = dateFormat.format(Date())

        val values = ContentValues().apply {
            put(COL_SESS_USER_ID, userId)
            put(COL_SESS_TITLE, title)
            put(COL_SESS_NOTE, note)
            put(COL_SESS_DURATION, durationSec)
            put(COL_SESS_COMPLETED, if (completed) 1 else 0)
            put(COL_SESS_TIMESTAMP, now)
        }
        return db.insert(TABLE_SESSIONS, null, values)
    }

    fun getSessionsForUser(userId: Long): List<FocusSessionItem> {
        val list = mutableListOf<FocusSessionItem>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_SESSIONS,
            null,
            "$COL_SESS_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null,
            "$COL_SESS_ID DESC"
        )

        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    FocusSessionItem(
                        id = it.getLong(it.getColumnIndexOrThrow(COL_SESS_ID)),
                        userId = it.getLong(it.getColumnIndexOrThrow(COL_SESS_USER_ID)),
                        title = it.getString(it.getColumnIndexOrThrow(COL_SESS_TITLE)),
                        note = it.getString(it.getColumnIndexOrThrow(COL_SESS_NOTE)) ?: "",
                        durationSec = it.getInt(it.getColumnIndexOrThrow(COL_SESS_DURATION)),
                        completed = it.getInt(it.getColumnIndexOrThrow(COL_SESS_COMPLETED)) == 1,
                        timestamp = it.getString(it.getColumnIndexOrThrow(COL_SESS_TIMESTAMP))
                    )
                )
            }
        }
        return list
    }

    fun updateSession(sessionId: Long, newTitle: String, newNote: String, newDurationSec: Int): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_SESS_TITLE, newTitle)
            put(COL_SESS_NOTE, newNote)
            put(COL_SESS_DURATION, newDurationSec)
        }
        return db.update(TABLE_SESSIONS, values, "$COL_SESS_ID = ?", arrayOf(sessionId.toString()))
    }

    fun deleteSession(sessionId: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_SESSIONS, "$COL_SESS_ID = ?", arrayOf(sessionId.toString()))
    }

    fun deleteAllSessionsForUser(userId: Long) {
        val db = writableDatabase
        db.delete(TABLE_SESSIONS, "$COL_SESS_USER_ID = ?", arrayOf(userId.toString()))
    }
}