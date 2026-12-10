package com.example.focusdesk

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import java.util.Locale

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var dbHelper: DatabaseHelper
    private var currentUser: UserProfile? = null

    // Componente UI
    private lateinit var tvWelcomeUser: TextView
    private lateinit var tvUserRoleBadge: TextView
    private lateinit var btnLogout: MaterialButton
    private lateinit var btnDndPermission: MaterialButton
    private lateinit var btnArmSession: MaterialButton
    private lateinit var btnStopAlarm: MaterialButton
    private lateinit var btnSetDuration: MaterialButton
    private lateinit var btnSelectSound: MaterialButton
    private lateinit var btnOpenStats: MaterialButton
    private lateinit var tvFocusStatus: TextView
    private lateinit var circularTimerProgress: CircularProgressIndicator
    private lateinit var tvTimer: TextView
    private lateinit var tvSelectedSound: TextView
    private lateinit var tvHintText: TextView
    private lateinit var tvLuxValue: TextView
    private lateinit var tvLightStatus: TextView

    // Senzori și servicii sistem
    private lateinit var sensorManager: SensorManager
    private var proximitySensor: Sensor? = null
    private var lightSensor: Sensor? = null
    private lateinit var notificationManager: NotificationManager

    // Variabile de stare (resetate complet la fiecare logare)
    private var isSessionArmed = false
    private var isPhoneFaceDown = false
    private var isLowLight: Boolean? = null
    private var isTimerRunning = false
    private var isSessionPaused = false
    private var countDownTimer: CountDownTimer? = null
    private var activeRingtone: Ringtone? = null

    // Durată și prag lumină personalizate din cont
    private var focusDurationMs: Long = 10 * 1000L
    private var remainingTimeMs: Long = focusDurationMs
    private var lowLightThreshold: Float = 50f
    private var selectedSoundUri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    private val CHANNEL_ID = "focusdesk_alerts_channel"

    private val ringtonePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }

            selectedSoundUri = uri
            if (uri != null) {
                val ringtone = RingtoneManager.getRingtone(this, uri)
                val title = ringtone?.getTitle(this) ?: "Sunet personalizat"
                tvSelectedSound.text = "Sunet finalizare: $title"
            } else {
                tvSelectedSound.text = "Sunet finalizare: Fără sunet (Doar vibrație)"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)
        val prefs = getSharedPreferences("focusdesk_prefs", Context.MODE_PRIVATE)
        val userId = intent.getLongExtra("USER_ID", prefs.getLong("active_user_id", -1L))
        currentUser = dbHelper.getUserById(userId)

        if (currentUser == null) {
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
            return
        }

        // Inițializare UI
        tvWelcomeUser = findViewById(R.id.tvWelcomeUser)
        tvUserRoleBadge = findViewById(R.id.tvUserRoleBadge)
        btnLogout = findViewById(R.id.btnLogout)
        btnDndPermission = findViewById(R.id.btnDndPermission)
        btnArmSession = findViewById(R.id.btnArmSession)
        btnStopAlarm = findViewById(R.id.btnStopAlarm)
        btnSetDuration = findViewById(R.id.btnSetDuration)
        btnSelectSound = findViewById(R.id.btnSelectSound)
        btnOpenStats = findViewById(R.id.btnOpenStats)
        tvFocusStatus = findViewById(R.id.tvFocusStatus)
        circularTimerProgress = findViewById(R.id.circularTimerProgress)
        tvTimer = findViewById(R.id.tvTimer)
        tvSelectedSound = findViewById(R.id.tvSelectedSound)
        tvHintText = findViewById(R.id.tvHintText)
        tvLuxValue = findViewById(R.id.tvLuxValue)
        tvLightStatus = findViewById(R.id.tvLightStatus)

        // Încărcăm setările profilului și resetăm complet starea sesiunii
        currentUser?.let { user ->
            tvWelcomeUser.text = "Salut, ${user.fullName}!"
            lowLightThreshold = user.luxThreshold
            focusDurationMs = user.preferredDurationSec * 1000L
            tvUserRoleBadge.text = "Profil: ${user.role} • Prag lumină: ${lowLightThreshold.toInt()} lux"
        }

        resetTimerStateToIdle()

        // Inițializare servicii și senzori
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        createNotificationChannel()
        requestNotificationPermissionIfNeeded()

        btnLogout.setOnClickListener {
            countDownTimer?.cancel()
            stopCompletionSound()
            setDoNotDisturb(false)
            prefs.edit().remove("active_user_id").apply()
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
        }

        btnArmSession.setOnClickListener {
            if (!isSessionArmed) {
                armFocusSession()
            } else {
                cancelArmedSession()
            }
        }

        btnDndPermission.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }

        btnStopAlarm.setOnClickListener { stopCompletionSound() }
        btnSetDuration.setOnClickListener { showDurationPickerDialog() }
        tvTimer.setOnClickListener { showDurationPickerDialog() }
        btnSelectSound.setOnClickListener { openSoundPicker() }

        btnOpenStats.setOnClickListener {
            val intent = Intent(this, StatsActivity::class.java).apply {
                putExtra("USER_ID", currentUser!!.id)
            }
            startActivity(intent)
        }

        if (proximitySensor == null) tvFocusStatus.text = "Senzor proximitate indisponibil"
        if (lightSensor == null) tvLightStatus.text = "Senzor lumină indisponibil"
    }

    // Resetează cronometrul și dezactivează pornirea automată până la crearea explicită a sesiunii
    private fun resetTimerStateToIdle() {
        countDownTimer?.cancel()
        isSessionArmed = false
        isTimerRunning = false
        isSessionPaused = false
        remainingTimeMs = focusDurationMs

        tvTimer.text = formatTime(focusDurationMs)
        circularTimerProgress.progress = 1000
        circularTimerProgress.setIndicatorColor(Color.parseColor("#38BDF8"))

        tvFocusStatus.text = "SESIUNE NEINIȚIATĂ (Așteaptă start)"
        tvFocusStatus.setTextColor(Color.parseColor("#94A3B8"))
        tvHintText.text = "Configurează durata dorită și apasă „Pregătește sesiunea” înainte de a lăsa telefonul pe masă."

        btnArmSession.text = "▶️ Pregătește sesiunea de focus"
        btnArmSession.setBackgroundColor(Color.parseColor("#22C55E"))
    }

    private fun armFocusSession() {
        stopCompletionSound()
        isSessionArmed = true
        isSessionPaused = false
        remainingTimeMs = focusDurationMs

        tvTimer.text = formatTime(focusDurationMs)
        circularTimerProgress.progress = 1000
        circularTimerProgress.setIndicatorColor(Color.parseColor("#F59E0B"))

        btnArmSession.text = "✖️ Anulează pregătirea sesiunii"
        btnArmSession.setBackgroundColor(Color.parseColor("#64748B"))

        if (isPhoneFaceDown) {
            // Dacă telefonul este deja cu fața în jos în momentul apăsării, pornim imediat
            startOrResumeFocusMode()
        } else {
            tvFocusStatus.text = "⏳ PREGĂTIT! Așază telefonul cu fața în jos"
            tvFocusStatus.setTextColor(Color.parseColor("#F59E0B"))
            tvHintText.text = "Sesiunea este creată. Pune telefonul cu ecranul în jos pe birou pentru a porni cronometrul."
        }
    }

    private fun cancelArmedSession() {
        setDoNotDisturb(false)
        resetTimerStateToIdle()
        Toast.makeText(this, "Sesiunea a fost anulată și resetată.", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        updateDndButtonState()
        updateStatsButtonText()

        proximitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onDestroy() {
        stopCompletionSound()
        countDownTimer?.cancel()
        super.onDestroy()
    }

    private fun updateStatsButtonText() {
        val userId = currentUser?.id ?: return
        val count = dbHelper.getSessionsForUser(userId).size
        btnOpenStats.text = "📊 Jurnal Sesiuni & CRUD ($count înregistrări)"
    }

    // --- DIALOG ALEGERE DURATĂ PERSONALIZATĂ ---

    private fun showDurationPickerDialog() {
        if (isTimerRunning) {
            Toast.makeText(this, "Așteaptă finalizarea sesiunii active!", Toast.LENGTH_SHORT).show()
            return
        }

        val currentTotalSeconds = (focusDurationMs / 1000).toInt()
        val currentMinutes = currentTotalSeconds / 60
        val currentSeconds = currentTotalSeconds % 60

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 16)
        }

        val minutePicker = NumberPicker(this).apply {
            minValue = 0
            maxValue = 120
            value = currentMinutes
        }

        val minLabel = TextView(this).apply {
            text = " min   "
            textSize = 16f
        }

        val secondPicker = NumberPicker(this).apply {
            minValue = 0
            maxValue = 59
            value = currentSeconds
        }

        val secLabel = TextView(this).apply {
            text = " sec"
            textSize = 16f
        }

        container.addView(minutePicker)
        container.addView(minLabel)
        container.addView(secondPicker)
        container.addView(secLabel)

        AlertDialog.Builder(this)
            .setTitle("Setează durata sesiunii de focus")
            .setMessage("Alege durata dorită (se salvează automat pentru contul tău):")
            .setView(container)
            .setPositiveButton("Salvează") { _, _ ->
                val totalSeconds = (minutePicker.value * 60) + secondPicker.value
                if (totalSeconds < 3) {
                    Toast.makeText(this, "Durata minimă este de 3 secunde.", Toast.LENGTH_SHORT).show()
                } else {
                    focusDurationMs = totalSeconds * 1000L
                    resetTimerStateToIdle()

                    currentUser?.let {
                        dbHelper.updateUserPreferredDuration(it.id, totalSeconds)
                    }
                }
            }
            .setNegativeButton("Anulează", null)
            .show()
    }

    // --- CONTROL SUNET ---

    private fun openSoundPicker() {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Alege sunetul de finalizare")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, selectedSoundUri)
        }
        ringtonePickerLauncher.launch(intent)
    }

    private fun playCompletionSound() {
        stopCompletionSound()
        val uri = selectedSoundUri ?: return
        try {
            activeRingtone = RingtoneManager.getRingtone(applicationContext, uri)
            activeRingtone?.play()
            btnStopAlarm.visibility = View.VISIBLE
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopCompletionSound() {
        try {
            if (activeRingtone?.isPlaying == true) activeRingtone?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            activeRingtone = null
            btnStopAlarm.visibility = View.GONE
        }
    }

    // --- SENZORI ---

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                val distance = event.values[0]
                val maxRange = proximitySensor?.maximumRange ?: 5f

                if (distance < maxRange) {
                    if (!isPhoneFaceDown) {
                        isPhoneFaceDown = true
                        // Pornim cronometrul DOAR dacă utilizatorul a pregătit/creat sesiunea!
                        if (isSessionArmed) {
                            startOrResumeFocusMode()
                        }
                    }
                } else {
                    if (isPhoneFaceDown) {
                        isPhoneFaceDown = false
                        if (isSessionArmed) {
                            handlePhoneLifted()
                        }
                    }
                }
            }

            Sensor.TYPE_LIGHT -> {
                val lux = event.values[0]
                tvLuxValue.text = String.format(Locale.getDefault(), "%.0f lux", lux)

                if (isPhoneFaceDown && isSessionArmed) {
                    isLowLight = null
                    tvLightStatus.text = "Monitorizare lumină în pauză (Sesiune activă)"
                    tvLightStatus.setTextColor(Color.parseColor("#94A3B8"))
                    return
                }

                val currentlyLow = lux < lowLightThreshold
                if (currentlyLow) {
                    if (isLowLight != true) {
                        isLowLight = true
                        tvLightStatus.text = "⚠️ Lumină sub ${lowLightThreshold.toInt()} lux! Aprinde o lampă."
                        tvLightStatus.setTextColor(Color.parseColor("#EF4444"))
                        vibratePhone(300)
                        sendSystemNotification(
                            notificationId = 1001,
                            title = "FocusDesk: Lumină insuficientă!",
                            message = "Nivelul luminii a scăzut sub ${lowLightThreshold.toInt()} lux. Aprinde o lampă."
                        )
                    }
                } else {
                    if (isLowLight != false) {
                        isLowLight = false
                        tvLightStatus.text = "✅ Lumină optimă pentru lucru/studiu"
                        tvLightStatus.setTextColor(Color.parseColor("#22C55E"))
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // --- MOD FOCUS CU PROGRES CIRCULAR & PAUZĂ LA RIDICARE ---

    private fun startOrResumeFocusMode() {
        stopCompletionSound()
        tvFocusStatus.text = if (isSessionPaused) "MOD FOCUS RELUAT (Nu deranja)" else "MOD FOCUS ACTIV (Nu deranja)"
        tvFocusStatus.setTextColor(Color.parseColor("#22C55E"))
        circularTimerProgress.setIndicatorColor(Color.parseColor("#22C55E"))
        tvHintText.text = "Sesiune în desfășurare. Nu ridica telefonul până la expirarea timpului!"
        setDoNotDisturb(true)

        if (!isTimerRunning) {
            if (!isSessionPaused) {
                remainingTimeMs = focusDurationMs
            }
            isSessionPaused = false

            countDownTimer = object : CountDownTimer(remainingTimeMs, 100) {
                override fun onTick(millisUntilFinished: Long) {
                    remainingTimeMs = millisUntilFinished
                    tvTimer.text = formatTime(millisUntilFinished)
                    val progressFraction = ((millisUntilFinished.toFloat() / focusDurationMs.toFloat()) * 1000).toInt()
                    circularTimerProgress.progress = progressFraction.coerceIn(0, 1000)
                }

                override fun onFinish() {
                    isTimerRunning = false
                    isSessionPaused = false
                    isSessionArmed = false // Dezarmăm sesiunea după finalizare
                    remainingTimeMs = focusDurationMs

                    tvTimer.text = "00:00"
                    circularTimerProgress.progress = 0
                    tvFocusStatus.text = "🎉 Sesiune finalizată! (DND dezactivat)"
                    tvHintText.text = "Felicitări! Apasă „Pregătește sesiunea” când vrei să începi o sesiune nouă."
                    btnArmSession.text = "▶️ Pregătește o nouă sesiune"
                    btnArmSession.setBackgroundColor(Color.parseColor("#22C55E"))

                    setDoNotDisturb(false)

                    currentUser?.let { user ->
                        dbHelper.createSession(
                            userId = user.id,
                            title = "Sesiune Focus (${user.role})",
                            note = "Finalizată fără întreruperi",
                            durationSec = (focusDurationMs / 1000).toInt(),
                            completed = true
                        )
                        updateStatsButtonText()
                    }

                    vibratePhone(500)
                    playCompletionSound()
                }
            }.start()
            isTimerRunning = true
        }
    }

    private fun handlePhoneLifted() {
        stopCompletionSound()
        setDoNotDisturb(false)

        if (isTimerRunning) {
            countDownTimer?.cancel()
            isTimerRunning = false
            isSessionPaused = true

            tvTimer.text = formatTime(remainingTimeMs)
            tvFocusStatus.text = "⚠️ PAUZĂ! Ai ridicat telefonul prea devreme!"
            tvFocusStatus.setTextColor(Color.parseColor("#EF4444"))
            circularTimerProgress.setIndicatorColor(Color.parseColor("#EF4444"))
            tvHintText.text = "Pune telefonul din nou cu ecranul în jos pentru a continua de la ${formatTime(remainingTimeMs)}."

            currentUser?.let { user ->
                val elapsedSec = ((focusDurationMs - remainingTimeMs) / 1000).toInt().coerceAtLeast(1)
                dbHelper.createSession(
                    userId = user.id,
                    title = "Sesiune întreruptă",
                    note = "Telefon ridicat înainte de expirarea timpului",
                    durationSec = elapsedSec,
                    completed = false
                )
                updateStatsButtonText()
            }

            vibrateWarningPattern()
            sendSystemNotification(
                notificationId = 1002,
                title = "⚠️ FocusDesk: Avertisment întrerupere!",
                message = "Ai ridicat telefonul înainte de finalul sesiunii! Pune-l din nou jos pentru a continua."
            )
        } else {
            // Dacă sesiunea s-a finalizat deja și utilizatorul ridică telefonul, resetăm frumos la starea inițială
            resetTimerStateToIdle()
        }
    }

    private fun formatTime(millis: Long): String {
        val totalSeconds = (millis + 500) / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun setDoNotDisturb(enable: Boolean) {
        if (notificationManager.isNotificationPolicyAccessGranted) {
            val filter = if (enable) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            notificationManager.setInterruptionFilter(filter)
        }
    }

    private fun updateDndButtonState() {
        if (notificationManager.isNotificationPolicyAccessGranted) {
            btnDndPermission.text = "✓ Permisiune Do Not Disturb activă"
            btnDndPermission.setBackgroundColor(Color.parseColor("#16A34A"))
        } else {
            btnDndPermission.text = "Acordă permisiune Do Not Disturb"
            btnDndPermission.setBackgroundColor(Color.parseColor("#EF4444"))
        }
    }

    private fun vibratePhone(durationMs: Long) {
        val vibrator = getVibrator()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    private fun vibrateWarningPattern() {
        val vibrator = getVibrator()
        val pattern = longArrayOf(0, 250, 150, 250)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }

    private fun getVibrator(): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alerte FocusDesk",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun sendSystemNotification(notificationId: Int, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(this).notify(notificationId, notification)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
}