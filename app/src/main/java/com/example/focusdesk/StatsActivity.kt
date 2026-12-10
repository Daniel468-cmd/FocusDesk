package com.example.focusdesk

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class StatsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private var userId: Long = -1L

    private lateinit var tvStatCompleted: TextView
    private lateinit var tvStatTotalTime: TextView
    private lateinit var tvStatInterrupted: TextView
    private lateinit var tvEmptyState: TextView
    private lateinit var recyclerSessions: RecyclerView
    private lateinit var adapter: SessionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)

        dbHelper = DatabaseHelper(this)
        val prefs = getSharedPreferences("focusdesk_prefs", Context.MODE_PRIVATE)
        userId = intent.getLongExtra("USER_ID", prefs.getLong("active_user_id", -1L))

        val btnBack: MaterialButton = findViewById(R.id.btnBack)
        val btnCreateSession: MaterialButton = findViewById(R.id.btnCreateSession)
        tvStatCompleted = findViewById(R.id.tvStatCompleted)
        tvStatTotalTime = findViewById(R.id.tvStatTotalTime)
        tvStatInterrupted = findViewById(R.id.tvStatInterrupted)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        recyclerSessions = findViewById(R.id.recyclerSessions)

        adapter = SessionAdapter(
            items = emptyList(),
            onEditClick = { session -> showCreateOrUpdateDialog(session) },
            onDeleteClick = { session -> confirmDeleteSession(session) }
        )

        recyclerSessions.layoutManager = LinearLayoutManager(this)
        recyclerSessions.adapter = adapter

        btnBack.setOnClickListener { finish() }

        // CREATE: Adăugare manuală a unei sesiuni/obiectiv
        btnCreateSession.setOnClickListener {
            showCreateOrUpdateDialog(existingSession = null)
        }

        loadDataAndRefreshUI()
    }

    // READ: Încărcare din SQLite și actualizare carduri + RecyclerView
    private fun loadDataAndRefreshUI() {
        val sessions = dbHelper.getSessionsForUser(userId)
        adapter.updateData(sessions)

        val completedCount = sessions.count { it.completed }
        val interruptedCount = sessions.count { !it.completed }
        val totalSeconds = sessions.filter { it.completed }.sumOf { it.durationSec }

        tvStatCompleted.text = completedCount.toString()
        tvStatInterrupted.text = interruptedCount.toString()

        val min = totalSeconds / 60
        val sec = totalSeconds % 60
        tvStatTotalTime.text = if (min > 0) "${min}m ${sec}s" else "${sec}s"

        tvEmptyState.visibility = if (sessions.isEmpty()) View.VISIBLE else View.GONE
    }

    // CREATE & UPDATE: Dialog comun pentru creare sau editare
    private fun showCreateOrUpdateDialog(existingSession: FocusSessionItem?) {
        val isEdit = existingSession != null

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val etTitle = EditText(this).apply {
            hint = "Titlu sesiune (ex: Laborator SMA)"
            setText(existingSession?.title ?: "")
        }

        val etNote = EditText(this).apply {
            hint = "Notiță / Obiectiv (ex: Recapitulare senzori)"
            setText(existingSession?.note ?: "")
        }

        val etDurationSec = EditText(this).apply {
            hint = "Durată în secunde (ex: 60)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(existingSession?.durationSec?.toString() ?: "60")
        }

        container.addView(etTitle)
        container.addView(etNote)
        container.addView(etDurationSec)

        AlertDialog.Builder(this)
            .setTitle(if (isEdit) "Editează sesiunea (Update)" else "Adaugă sesiune nouă (Create)")
            .setView(container)
            .setPositiveButton(if (isEdit) "Salvează" else "Creează") { _, _ ->
                val title = etTitle.text.toString().trim().ifEmpty { "Sesiune personalizată" }
                val note = etNote.text.toString().trim()
                val duration = etDurationSec.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 10

                if (isEdit) {
                    dbHelper.updateSession(existingSession!!.id, title, note, duration)
                    Toast.makeText(this, "Sesiune actualizată!", Toast.LENGTH_SHORT).show()
                } else {
                    dbHelper.createSession(userId, title, note, duration, completed = true)
                    Toast.makeText(this, "Sesiune adăugată în jurnal!", Toast.LENGTH_SHORT).show()
                }
                loadDataAndRefreshUI()
            }
            .setNegativeButton("Anulează", null)
            .show()
    }

    // DELETE: Confirmare și ștergere individuală din SQLite
    private fun confirmDeleteSession(session: FocusSessionItem) {
        AlertDialog.Builder(this)
            .setTitle("Șterge înregistrarea (Delete)")
            .setMessage("Sigur vrei să ștergi „${session.title}” din baza de date?")
            .setPositiveButton("Șterge") { _, _ ->
                dbHelper.deleteSession(session.id)
                Toast.makeText(this, "Înregistrare ștearsă!", Toast.LENGTH_SHORT).show()
                loadDataAndRefreshUI()
            }
            .setNegativeButton("Anulează", null)
            .show()
    }
}