package com.example.focusdesk

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class AuthActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private var isSignUpMode = false

    private lateinit var tabLayoutAuth: TabLayout
    private lateinit var tilFullName: TextInputLayout
    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var layoutPasswordStrength: LinearLayout
    private lateinit var progressPasswordStrength: LinearProgressIndicator
    private lateinit var tvPasswordStrength: TextView
    private lateinit var tilPinCode: TextInputLayout
    private lateinit var etPinCode: TextInputEditText
    private lateinit var layoutRoleSelection: LinearLayout
    private lateinit var chipGroupRole: ChipGroup
    private lateinit var tvRolePresetHint: TextView
    private lateinit var btnAuthSubmit: MaterialButton
    private lateinit var btnQuickPinLogin: MaterialButton

    private var selectedRole = "Student"
    private var suggestedDurationSec = 10
    private var suggestedLuxThreshold = 50f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dbHelper = DatabaseHelper(this)
        val prefs = getSharedPreferences("focusdesk_prefs", Context.MODE_PRIVATE)
        val activeUserId = prefs.getLong("active_user_id", -1L)

        if (activeUserId != -1L && dbHelper.getUserById(activeUserId) != null) {
            navigateToMain(activeUserId)
            return
        }

        setContentView(R.layout.activity_auth)

        tabLayoutAuth = findViewById(R.id.tabLayoutAuth)
        tilFullName = findViewById(R.id.tilFullName)
        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        layoutPasswordStrength = findViewById(R.id.layoutPasswordStrength)
        progressPasswordStrength = findViewById(R.id.progressPasswordStrength)
        tvPasswordStrength = findViewById(R.id.tvPasswordStrength)
        tilPinCode = findViewById(R.id.tilPinCode)
        etPinCode = findViewById(R.id.etPinCode)
        layoutRoleSelection = findViewById(R.id.layoutRoleSelection)
        chipGroupRole = findViewById(R.id.chipGroupRole)
        tvRolePresetHint = findViewById(R.id.tvRolePresetHint)
        btnAuthSubmit = findViewById(R.id.btnAuthSubmit)
        btnQuickPinLogin = findViewById(R.id.btnQuickPinLogin)

        setupTabs()
        setupPasswordStrengthMeter()
        setupRoleChips()
        setupQuickPinOption(prefs.getLong("last_logged_user_id", -1L))

        btnAuthSubmit.setOnClickListener {
            if (isSignUpMode) handleSignUp() else handleSignIn()
        }
    }

    private fun setupTabs() {
        tabLayoutAuth.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                isSignUpMode = tab.position == 1
                if (isSignUpMode) {
                    tilFullName.visibility = View.VISIBLE
                    layoutPasswordStrength.visibility = View.VISIBLE
                    tilPinCode.visibility = View.VISIBLE
                    layoutRoleSelection.visibility = View.VISIBLE
                    btnQuickPinLogin.visibility = View.GONE
                    btnAuthSubmit.text = "Creează cont inteligent"
                } else {
                    tilFullName.visibility = View.GONE
                    layoutPasswordStrength.visibility = View.GONE
                    tilPinCode.visibility = View.GONE
                    layoutRoleSelection.visibility = View.GONE
                    btnAuthSubmit.text = "Intră în cont"
                    val lastUserId = getSharedPreferences("focusdesk_prefs", Context.MODE_PRIVATE)
                        .getLong("last_logged_user_id", -1L)
                    setupQuickPinOption(lastUserId)
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupPasswordStrengthMeter() {
        etPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val pass = s?.toString() ?: ""
                var score = 0
                if (pass.length >= 6) score += 35
                if (pass.any { it.isUpperCase() }) score += 20
                if (pass.any { it.isDigit() }) score += 25
                if (pass.any { !it.isLetterOrDigit() }) score += 20

                progressPasswordStrength.progress = score
                when {
                    score < 40 -> {
                        progressPasswordStrength.setIndicatorColor(Color.parseColor("#EF4444"))
                        tvPasswordStrength.text = "Putere parolă: Slabă (adaugă cifre/majuscule)"
                        tvPasswordStrength.setTextColor(Color.parseColor("#EF4444"))
                    }
                    score < 75 -> {
                        progressPasswordStrength.setIndicatorColor(Color.parseColor("#F59E0B"))
                        tvPasswordStrength.text = "Putere parolă: Medie"
                        tvPasswordStrength.setTextColor(Color.parseColor("#F59E0B"))
                    }
                    else -> {
                        progressPasswordStrength.setIndicatorColor(Color.parseColor("#22C55E"))
                        tvPasswordStrength.text = "Putere parolă: Puternică (protejată SHA-256)"
                        tvPasswordStrength.setTextColor(Color.parseColor("#22C55E"))
                    }
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupRoleChips() {
        chipGroupRole.setOnCheckedStateChangeListener { _, checkedIds ->
            when (checkedIds.firstOrNull()) {
                R.id.chipStudent -> {
                    selectedRole = "Student"
                    suggestedDurationSec = 10
                    suggestedLuxThreshold = 50f
                    tvRolePresetHint.text = "Preset Student: prag lumină 50 lux, durată implicită 10s (modificabilă oricând din butonul Durată)."
                }
                R.id.chipDeveloper -> {
                    selectedRole = "Developer"
                    suggestedDurationSec = 45 * 60
                    suggestedLuxThreshold = 70f
                    tvRolePresetHint.text = "Preset Developer: prag lumină 70 lux, durată implicită 45m (modificabilă oricând din butonul Durată)."
                }
                R.id.chipReader -> {
                    selectedRole = "Cititor"
                    suggestedDurationSec = 30 * 60
                    suggestedLuxThreshold = 60f
                    tvRolePresetHint.text = "Preset Cititor: prag lumină 60 lux, durată implicită 30m (modificabilă oricând din butonul Durată)."
                }
            }
        }
    }

    private fun handleSignUp() {
        val name = etFullName.text?.toString()?.trim() ?: ""
        val email = etEmail.text?.toString()?.trim() ?: ""
        val password = etPassword.text?.toString() ?: ""
        val pinCode = etPinCode.text?.toString()?.trim() ?: ""

        if (name.length < 2) {
            etFullName.error = "Introdu numele tău"
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Introdu o adresă de e-mail validă"
            return
        }
        if (password.length < 6) {
            etPassword.error = "Parola trebuie să aibă minim 6 caractere"
            return
        }
        if (pinCode.length != 4) {
            etPinCode.error = "Introdu un cod PIN format din exact 4 cifre"
            return
        }

        val newUserId = dbHelper.registerUser(
            fullName = name,
            email = email,
            password = password,
            pinCode = pinCode,
            role = selectedRole,
            preferredDurationSec = suggestedDurationSec,
            luxThreshold = suggestedLuxThreshold
        )

        if (newUserId == -1L) {
            Toast.makeText(this, "Există deja un cont cu acest e-mail!", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "Cont creat cu succes! Bun venit, $name!", Toast.LENGTH_SHORT).show()
            saveSessionAndEnter(newUserId)
        }
    }

    private fun handleSignIn() {
        val email = etEmail.text?.toString()?.trim() ?: ""
        val password = etPassword.text?.toString() ?: ""

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Completează e-mailul și parola!", Toast.LENGTH_SHORT).show()
            return
        }

        val user = dbHelper.loginUser(email, password)
        if (user != null) {
            Toast.makeText(this, "Autentificat ca ${user.fullName} (${user.role})", Toast.LENGTH_SHORT).show()
            saveSessionAndEnter(user.id)
        } else {
            Toast.makeText(this, "E-mail sau parolă incorectă!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupQuickPinOption(lastUserId: Long) {
        val savedUser = if (lastUserId != -1L) dbHelper.getUserById(lastUserId) else null
        if (savedUser == null) {
            btnQuickPinLogin.visibility = View.GONE
            return
        }

        btnQuickPinLogin.visibility = View.VISIBLE
        btnQuickPinLogin.text = "🔢 Continuă ca ${savedUser.fullName} (PIN 4 cifre)"
        btnQuickPinLogin.setOnClickListener {
            showPinDialog(savedUser)
        }
    }

    private fun showPinDialog(user: UserProfile) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 24, 64, 8)
        }

        val etPinInput = EditText(this).apply {
            hint = "• • • •"
            gravity = Gravity.CENTER
            textSize = 24f
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            filters = arrayOf(InputFilter.LengthFilter(4))
        }

        container.addView(etPinInput)

        AlertDialog.Builder(this)
            .setTitle("Deblocare rapidă cu PIN")
            .setMessage("Introdu codul PIN de 4 cifre pentru ${user.fullName}:")
            .setView(container)
            .setPositiveButton("Deblochează") { _, _ ->
                val enteredPin = etPinInput.text.toString().trim()
                val verifiedUser = dbHelper.loginWithPin(user.id, enteredPin)
                if (verifiedUser != null) {
                    Toast.makeText(this, "PIN verificat! Bun venit, ${verifiedUser.fullName}!", Toast.LENGTH_SHORT).show()
                    saveSessionAndEnter(verifiedUser.id)
                } else {
                    Toast.makeText(this, "Cod PIN incorect!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Anulează", null)
            .show()
    }

    private fun saveSessionAndEnter(userId: Long) {
        val prefs = getSharedPreferences("focusdesk_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("active_user_id", userId)
            .putLong("last_logged_user_id", userId)
            .apply()
        navigateToMain(userId)
    }

    private fun navigateToMain(userId: Long) {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("USER_ID", userId)
        }
        startActivity(intent)
        finish()
    }
}