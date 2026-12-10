package com.luksstore.clock

import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class FakeClockActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private var isStopwatchRunning = false
    private var timerRunnable: Runnable? = null
    private var isDarkMode = false
    
    // Variáveis do Alarme
    private var alarmTime = ""
    private val alarmRunnable = object : Runnable {
        override fun run() {
            val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            if (currentTime == alarmTime) {
                // Toca o som do alarme do celular
                try {
                    val ringtone = RingtoneManager.getRingtone(applicationContext, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                    ringtone.play()
                } catch (e: Exception) {}
                Toast.makeText(this@FakeClockActivity, "ALARME TOCANDO!", Toast.LENGTH_LONG).show()
                alarmTime = "" // Desativa após tocar
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_fake_clock)
        
        val prefs = getSharedPreferences("clock", MODE_PRIVATE)
        isDarkMode = prefs.getBoolean("fake_dark_mode", false)
        applyDarkMode()

        val tvTime = findViewById<TextView>(R.id.tvTime)
        val tvDate = findViewById<TextView>(R.id.tvDate)
        val chronometer = findViewById<Chronometer>(R.id.chronometer)
        val btnStartStopwatch = findViewById<Button>(R.id.btnStartStopwatch)
        val btnResetStopwatch = findViewById<Button>(R.id.btnResetStopwatch)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenuFake)
        
        val tvTimer = findViewById<TextView>(R.id.tvTimer)
        val btnSetTimer = findViewById<Button>(R.id.btnSetTimer)
        val btnStartTimer = findViewById<Button>(R.id.btnStartTimer)
        val btnAddAlarm = findViewById<Button>(R.id.btnAddAlarm)
        val alarmListContainer = findViewById<LinearLayout>(R.id.alarmListContainer)

        val tabClock = findViewById<LinearLayout>(R.id.tabClock)
        val tabAlarm = findViewById<LinearLayout>(R.id.tabAlarm)
        val tabStopwatch = findViewById<LinearLayout>(R.id.tabStopwatch)
        val tabTimer = findViewById<LinearLayout>(R.id.tabTimer)
        
        val navClock = findViewById<LinearLayout>(R.id.navClock)
        val navAlarm = findViewById<LinearLayout>(R.id.navAlarm)
        val navStopwatch = findViewById<LinearLayout>(R.id.navStopwatch)
        val navTimer = findViewById<LinearLayout>(R.id.navTimer)

        // Relógio e Data Realista
        val timeRunnable = object : Runnable {
            override fun run() {
                val now = Date()
                tvTime.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
                // DATA DINÂMICA: "Qui, 10 de dez."
                tvDate.text = SimpleDateFormat("EEE, dd 'de' MMM", Locale("pt", "BR")).format(now).replaceFirstChar { it.uppercase() }
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(timeRunnable)
        handler.post(alarmRunnable)

        // Cronômetro
        btnStartStopwatch.setOnClickListener {
            if (isStopwatchRunning) { chronometer.stop(); btnStartStopwatch.text = "Continuar"; isStopwatchRunning = false }
            else { chronometer.base = SystemClock.elapsedRealtime(); chronometer.start(); btnStartStopwatch.text = "Pausar"; isStopwatchRunning = true }
        }
        btnResetStopwatch.setOnClickListener { chronometer.stop(); chronometer.base = SystemClock.elapsedRealtime(); btnStartStopwatch.text = "Iniciar"; isStopwatchRunning = false }

        // Timer Customizável
        btnSetTimer.setOnClickListener {
            val input = EditText(this).apply { hint = "Minutos (ex: 5)"; inputType = android.text.InputType.TYPE_CLASS_NUMBER }
            AlertDialog.Builder(this).setTitle("Definir Timer").setView(input)
                .setPositiveButton("OK") { _, _ ->
                    val mins = input.text.toString().toIntOrNull() ?: 5
                    tvTimer.text = String.format("%02d:00", mins)
                }.show()
        }

        btnStartTimer.setOnClickListener {
            timerRunnable?.let { handler.removeCallbacks(it) }
            val parts = tvTimer.text.toString().split(":")
            var timeLeft = (parts.getOrNull(0)?.toLongOrNull() ?: 0L) * 60 * 1000L
            if (timeLeft <= 0) return@setOnClickListener Toast.makeText(this, "Defina um tempo primeiro", Toast.LENGTH_SHORT).show()

            timerRunnable = object : Runnable {
                override fun run() {
                    timeLeft -= 1000
                    if (timeLeft <= 0) { tvTimer.text = "00:00"; Toast.makeText(this@FakeClockActivity, "Timer esgotado!", Toast.LENGTH_LONG).show(); return }
                    tvTimer.text = String.format("%02d:%02d", (timeLeft / 1000) / 60, (timeLeft / 1000) % 60)
                    handler.postDelayed(this, 1000)
                }
            }
            handler.post(timerRunnable!!)
        }

        // Adicionar Alarme
        btnAddAlarm.setOnClickListener {
            val input = EditText(this).apply { hint = "Hora (ex: 14:30)"; inputType = android.text.InputType.TYPE_CLASS_DATETIME }
            AlertDialog.Builder(this).setTitle("Novo Alarme").setView(input)
                .setPositiveButton("Salvar") { _, _ ->
                    val time = input.text.toString()
                    if (time.matches(Regex("^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$"))) {
                        alarmTime = time
                        val tv = TextView(this).apply { 
                            text = "Alarme: $time (Ativo)"; setTextColor(if (isDarkMode) Color.WHITE else Color.BLACK); textSize = 24f; setPadding(16,16,16,16) 
                        }
                        alarmListContainer.addView(tv)
                    } else {
                        Toast.makeText(this, "Formato inválido. Use HH:MM", Toast.LENGTH_SHORT).show()
                    }
                }.show()
        }

        // Menu de 3 pontinhos (Configurações e Exit)
        btnMenu.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add("Configurações")
            popup.menu.add("Modo Noturno")
            popup.menu.add("--- EXIT TOUCH ---")
            
            popup.setOnMenuItemClickListener { item ->
                when(item.title) {
                    "Configurações" -> { showFakeSettings(); true }
                    "Modo Noturno" -> { 
                        isDarkMode = !isDarkMode
                        prefs.edit().putBoolean("fake_dark_mode", isDarkMode).apply()
                        applyDarkMode()
                        recreate() // Recria a tela para aplicar as cores
                        true 
                    }
                    "--- EXIT TOUCH ---" -> {
                        startActivity(Intent(this, MainActivity::class.java).putExtra("from_disguise", true))
                        finish(); true
                    }
                    else -> false
                }
            }
            popup.show()
        }

        // Navegação
        navClock.setOnClickListener { showTab(tabClock, "Relógio", navClock) }
        navAlarm.setOnClickListener { showTab(tabAlarm, "Alarme", navAlarm) }
        navStopwatch.setOnClickListener { showTab(tabStopwatch, "Cronômetro", navStopwatch) }
        navTimer.setOnClickListener { showTab(tabTimer, "Timer", navTimer) }
    }

    private fun applyDarkMode() {
        val root = findViewById<LinearLayout>(R.id.rootLayoutFake)
        val tvTitle = findViewById<TextView>(R.id.tvTitleFake)
        val tvTime = findViewById<TextView>(R.id.tvTime)
        val tvDate = findViewById<TextView>(R.id.tvDate)
        
        if (isDarkMode) {
            root.setBackgroundColor(Color.BLACK)
            tvTitle.setTextColor(Color.WHITE)
            tvTime.setTextColor(Color.WHITE)
            tvDate.setTextColor(Color.GRAY)
        } else {
            root.setBackgroundColor(Color.parseColor("#FAFAFA"))
            tvTitle.setTextColor(Color.BLACK)
            tvTime.setTextColor(Color.BLACK)
            tvDate.setTextColor(Color.parseColor("#5F6368"))
        }
    }

    private fun showTab(targetTab: View, title: String, activeNav: View) {
        findViewById<LinearLayout>(R.id.tabClock).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabAlarm).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabStopwatch).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabTimer).visibility = View.GONE
        
        targetTab.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvTitleFake).text = title
        
        val colorInactive = Color.parseColor("#5F6368")
        val colorActive = Color.parseColor("#1A73E8")
        
        findViewById<TextView>(R.id.tvNavClock).setTextColor(colorInactive)
        findViewById<TextView>(R.id.tvNavAlarm).setTextColor(colorInactive)
        findViewById<TextView>(R.id.tvNavStopwatch).setTextColor(colorInactive)
        findViewById<TextView>(R.id.tvNavTimer).setTextColor(colorInactive)
        
        (activeNav as LinearLayout).getChildAt(1).let { (it as TextView).setTextColor(colorActive) }
    }
    
    private fun showFakeSettings() {
        val options = arrayOf("Formato de hora", "Som do alarme", "Vibração", "Restaurar padrão", "Ajuda")
        AlertDialog.Builder(this).setTitle("Configurações").setItems(options) { _, which ->
            if (which == 4) {
                AlertDialog.Builder(this).setTitle("Ajuda").setMessage("Este é um aplicativo de relógio simples e funcional.").setPositiveButton("OK", null).show()
            }
        }.show()
    }
    
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
