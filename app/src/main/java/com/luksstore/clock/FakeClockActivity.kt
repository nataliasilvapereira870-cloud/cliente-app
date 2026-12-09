package com.luksstore.clock

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class FakeClockActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    
    private var isStopwatchRunning = false
    private var stopwatchStartTime = 0L
    private var stopwatchElapsed = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fake_clock)
        
        val tvTime = findViewById<TextView>(R.id.tvTime)
        val tvDate = findViewById<TextView>(R.id.tvDate)
        val tvStopwatch = findViewById<TextView>(R.id.tvStopwatchTime)
        val btnStopwatchStart = findViewById<Button>(R.id.btnStopwatchStart)
        val btnStopwatchReset = findViewById<Button>(R.id.btnStopwatchReset)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenuFake)
        
        val tabClock = findViewById<LinearLayout>(R.id.tabClock)
        val tabAlarm = findViewById<LinearLayout>(R.id.tabAlarm)
        val tabStopwatch = findViewById<LinearLayout>(R.id.tabStopwatch)
        val tabTimer = findViewById<LinearLayout>(R.id.tabTimer)
        
        val navClock = findViewById<TextView>(R.id.navClock)
        val navAlarm = findViewById<TextView>(R.id.navAlarm)
        val navStopwatch = findViewById<TextView>(R.id.navStopwatch)
        val navTimer = findViewById<TextView>(R.id.navTimer)

        // RELÓGIO
        val timeRunnable = object : Runnable {
            override fun run() {
                val now = Date()
                tvTime.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
                tvDate.text = SimpleDateFormat("EEE, dd 'de' MMM", Locale("pt", "BR")).format(now)
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(timeRunnable)

        // CRONÔMETRO
        val stopwatchRunnable = object : Runnable {
            override fun run() {
                if (isStopwatchRunning) {
                    stopwatchElapsed = SystemClock.elapsedRealtime() - stopwatchStartTime
                    val minutes = (stopwatchElapsed / 1000) / 60
                    val seconds = (stopwatchElapsed / 1000) % 60
                    val millis = (stopwatchElapsed % 1000) / 10
                    tvStopwatch.text = String.format("%02d:%02d.%02d", minutes, seconds, millis)
                    handler.postDelayed(this, 10)
                }
            }
        }

        btnStopwatchStart.setOnClickListener {
            if (isStopwatchRunning) {
                isStopwatchRunning = false
                btnStopwatchStart.text = "Continuar"
            } else {
                stopwatchStartTime = SystemClock.elapsedRealtime() - stopwatchElapsed
                isStopwatchRunning = true
                btnStopwatchStart.text = "Pausar"
                handler.post(stopwatchRunnable)
            }
        }

        btnStopwatchReset.setOnClickListener {
            isStopwatchRunning = false
            stopwatchElapsed = 0L
            tvStopwatch.text = "00:00.00"
            btnStopwatchStart.text = "Iniciar"
        }

        // NAVEGAÇÃO
        navClock.setOnClickListener { showTab(tabClock, "Relógio", navClock) }
        navAlarm.setOnClickListener { showTab(tabAlarm, "Alarme", navAlarm) }
        navStopwatch.setOnClickListener { showTab(tabStopwatch, "Cronômetro", navStopwatch) }
        navTimer.setOnClickListener { showTab(tabTimer, "Temporizador", navTimer) }

        // MENU SECRETO
        btnMenu.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add("Configurações")
            popup.menu.add("Sobre o Relógio")
            
            popup.setOnMenuItemClickListener { item ->
                if (item.title == "Configurações") {
                    showFakeSettings()
                    true
                } else if (item.title == "Sobre o Relógio") {
                    AlertDialog.Builder(this)
                        .setTitle("Relógio")
                        .setMessage("Versão 1.0.5\nO melhor app de relógio para o seu dia a dia.")
                        .setPositiveButton("OK", null).show()
                    true
                } else false
            }
            popup.show()
        }
    }

    private fun showTab(targetTab: View, title: String, activeNav: TextView) {
        findViewById<LinearLayout>(R.id.tabClock).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabAlarm).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabStopwatch).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabTimer).visibility = View.GONE
        
        targetTab.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvTitleFake).text = title
        
        findViewById<TextView>(R.id.navClock).setTextColor(0xFF888888.toInt())
        findViewById<TextView>(R.id.navAlarm).setTextColor(0xFF888888.toInt())
        findViewById<TextView>(R.id.navStopwatch).setTextColor(0xFF888888.toInt())
        findViewById<TextView>(R.id.navTimer).setTextColor(0xFF888888.toInt())
        
        activeNav.setTextColor(0xFF2979FF.toInt())
    }
    
    private fun showFakeSettings() {
        val options = arrayOf("Formato de hora", "Som do alarme", "Vibração", "Restaurar padrão", "Idioma", "--- EXIT TOUCH ---")
        
        AlertDialog.Builder(this)
            .setTitle("Configurações")
            .setItems(options) { _, which ->
                if (which == 5) {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("from_disguise", true)
                    startActivity(intent)
                    finish()
                }
            }.show()
    }
    
    override fun onBackPressed() {
        // Impede voltar sem senha
    }
}
