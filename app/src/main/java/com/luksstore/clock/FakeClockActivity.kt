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
    private var timerRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fake_clock)
        
        // Elementos de UI
        val tvTime = findViewById<TextView>(R.id.tvTime)
        val tvDate = findViewById<TextView>(R.id.tvDate)
        val chronometer = findViewById<Chronometer>(R.id.chronometer)
        val btnStartStopwatch = findViewById<Button>(R.id.btnStartStopwatch)
        val btnResetStopwatch = findViewById<Button>(R.id.btnResetStopwatch)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenuFake)
        
        val tvTimer = findViewById<TextView>(R.id.tvTimer)
        val btnStartTimer = findViewById<Button>(R.id.btnStartTimer)

        // Abas e Navegação
        val tabClock = findViewById<LinearLayout>(R.id.tabClock)
        val tabAlarm = findViewById<LinearLayout>(R.id.tabAlarm)
        val tabStopwatch = findViewById<LinearLayout>(R.id.tabStopwatch)
        val tabTimer = findViewById<LinearLayout>(R.id.tabTimer)
        
        val navClock = findViewById<LinearLayout>(R.id.navClock)
        val navAlarm = findViewById<LinearLayout>(R.id.navAlarm)
        val navStopwatch = findViewById<LinearLayout>(R.id.navStopwatch)
        val navTimer = findViewById<LinearLayout>(R.id.navTimer)
        
        // Ícones da Navegação
        val icNavClock = findViewById<ImageView>(R.id.icNavClock)
        val icNavAlarm = findViewById<ImageView>(R.id.icNavAlarm)
        val icNavStopwatch = findViewById<ImageView>(R.id.icNavStopwatch)
        val icNavTimer = findViewById<ImageView>(R.id.icNavTimer)
        
        val tvNavClock = navClock.getChildAt(1) as TextView
        val tvNavAlarm = navAlarm.getChildAt(1) as TextView
        val tvNavStopwatch = navStopwatch.getChildAt(1) as TextView
        val tvNavTimer = navTimer.getChildAt(1) as TextView

        // 1. RELÓGIO EM TEMPO REAL
        val timeRunnable = object : Runnable {
            override fun run() {
                val now = Date()
                tvTime.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
                tvDate.text = SimpleDateFormat("EEE, dd 'de' MMM", Locale("pt", "BR")).format(now)
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(timeRunnable)

        // 2. CRONÔMETRO
        btnStartStopwatch.setOnClickListener {
            if (isStopwatchRunning) {
                chronometer.stop()
                btnStartStopwatch.text = "Continuar"
                isStopwatchRunning = false
            } else {
                chronometer.base = SystemClock.elapsedRealtime()
                chronometer.start()
                btnStartStopwatch.text = "Pausar"
                isStopwatchRunning = true
            }
        }

        btnResetStopwatch.setOnClickListener {
            chronometer.stop()
            chronometer.base = SystemClock.elapsedRealtime()
            btnStartStopwatch.text = "Iniciar"
            isStopwatchRunning = false
        }

        // 3. TEMPORIZADOR
        btnStartTimer.setOnClickListener {
            timerRunnable?.let { handler.removeCallbacks(it) }
            var timeLeft = 5 * 60 * 1000L
            timerRunnable = object : Runnable {
                override fun run() {
                    timeLeft -= 1000
                    if (timeLeft <= 0) {
                        tvTimer.text = "00:00"
                        Toast.makeText(this@FakeClockActivity, "Tempo esgotado!", Toast.LENGTH_LONG).show()
                        return
                    }
                    tvTimer.text = String.format("%02d:%02d", (timeLeft / 1000) / 60, (timeLeft / 1000) % 60)
                    handler.postDelayed(this, 1000)
                }
            }
            handler.post(timerRunnable!!)
        }

        // 4. NAVEGAÇÃO DAS ABAS (Muda cor e mostra a tela)
        navClock.setOnClickListener { 
            showTab(tabClock, "Relógio"); 
            resetNavColors(icNavClock, tvNavClock, true)
            resetNavColors(icNavAlarm, tvNavAlarm, false)
            resetNavColors(icNavStopwatch, tvNavStopwatch, false)
            resetNavColors(icNavTimer, tvNavTimer, false)
        }
        navAlarm.setOnClickListener { 
            showTab(tabAlarm, "Alarme"); 
            resetNavColors(icNavClock, tvNavClock, false)
            resetNavColors(icNavAlarm, tvNavAlarm, true)
            resetNavColors(icNavStopwatch, tvNavStopwatch, false)
            resetNavColors(icNavTimer, tvNavTimer, false)
        }
        navStopwatch.setOnClickListener { 
            showTab(tabStopwatch, "Cronômetro"); 
            resetNavColors(icNavClock, tvNavClock, false)
            resetNavColors(icNavAlarm, tvNavAlarm, false)
            resetNavColors(icNavStopwatch, tvNavStopwatch, true)
            resetNavColors(icNavTimer, tvNavTimer, false)
        }
        navTimer.setOnClickListener { 
            showTab(tabTimer, "Temporizador"); 
            resetNavColors(icNavClock, tvNavClock, false)
            resetNavColors(icNavAlarm, tvNavAlarm, false)
            resetNavColors(icNavStopwatch, tvNavStopwatch, false)
            resetNavColors(icNavTimer, tvNavTimer, true)
        }

        // 5. MENU DE CONFIGURAÇÕES E EXIT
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

    private fun showTab(targetTab: View, title: String) {
        findViewById<LinearLayout>(R.id.tabClock).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabAlarm).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabStopwatch).visibility = View.GONE
        findViewById<LinearLayout>(R.id.tabTimer).visibility = View.GONE
        
        targetTab.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvTitleFake).text = title
    }

    private fun resetNavColors(icon: ImageView, text: TextView, isActive: Boolean) {
        val color = if (isActive) 0xFF1A73E8.toInt() else 0xFF5F6368.toInt()
        icon.setColorFilter(color)
        text.setTextColor(color)
        if (isActive) text.setTypeface(null, android.graphics.Typeface.BOLD) else text.setTypeface(null, android.graphics.Typeface.NORMAL)
    }

    private fun showFakeSettings() {
        // O Segredo está aqui: O "--- EXIT TOUCH ---" fica na última posição do array
        val options = arrayOf(
            "Formato de hora (24h)", 
            "Relógio da tela inicial", 
            "Som do alarme", 
            "Vibração", 
            "Idioma (Português)", 
            "--- EXIT TOUCH ---"
        )
        
        AlertDialog.Builder(this)
            .setTitle("Configurações")
            .setItems(options) { _, which ->
                if (which == 5) {
                    // Ação para voltar ao painel
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("from_disguise", true)
                    startActivity(intent)
                    finish()
                }
            }.show()
    }
    
    override fun onBackPressed() {
        // Impede de voltar para o painel sem ser pelo menu secreto
    }
}
