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
    
    // Variáveis do Cronômetro
    private var isStopwatchRunning = false
    private var stopwatchStartTime = 0L
    private var stopwatchElapsed = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fake_clock)
        
        // Elementos Relógio
        val tvTime = findViewById<TextView>(R.id.tvTime)
        val tvDate = findViewById<TextView>(R.id.tvDate)
        
        // Elementos Cronômetro
        val tvStopwatch = findViewById<TextView>(R.id.tvStopwatchTime)
        val btnStopwatchStart = findViewById<Button>(R.id.btnStopwatchStart)
        val btnStopwatchReset = findViewById<Button>(R.id.btnStopwatchReset)
        
        // Abas e Navegação
        val tabClock = findViewById<LinearLayout>(R.id.tabClock)
        val tabAlarm = findViewById<LinearLayout>(R.id.tabAlarm)
        val tabStopwatch = findViewById<LinearLayout>(R.id.tabStopwatch)
        val navClock = findViewById<TextView>(R.id.navClock)
        val navAlarm = findViewById<TextView>(R.id.navAlarm)
        val navStopwatch = findViewById<TextView>(R.id.navStopwatch)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenuFake)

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

        // 3. NAVEGAÇÃO DAS ABAS
        navClock.setOnClickListener {
            tabClock.visibility = View.VISIBLE
            tabAlarm.visibility = View.GONE
            tabStopwatch.visibility = View.GONE
            navClock.setTextColor(0xFF2979FF.toInt())
            navAlarm.setTextColor(0xFF888888.toInt())
            navStopwatch.setTextColor(0xFF888888.toInt())
        }
        
        navAlarm.setOnClickListener {
            tabClock.visibility = View.GONE
            tabAlarm.visibility = View.VISIBLE
            tabStopwatch.visibility = View.GONE
            navClock.setTextColor(0xFF888888.toInt())
            navAlarm.setTextColor(0xFF2979FF.toInt())
            navStopwatch.setTextColor(0xFF888888.toInt())
        }

        navStopwatch.setOnClickListener {
            tabClock.visibility = View.GONE
            tabAlarm.visibility = View.GONE
            tabStopwatch.visibility = View.VISIBLE
            navClock.setTextColor(0xFF888888.toInt())
            navAlarm.setTextColor(0xFF888888.toInt())
            navStopwatch.setTextColor(0xFF2979FF.toInt())
        }

        // 4. MENU SECRETO (EXIT)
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
    
    private fun showFakeSettings() {
        // Simula as configurações do Android. O "Exit Touch" fica escondido no final.
        val options = arrayOf("Formato de hora", "Som do alarme", "Vibração", "Restaurar padrão", "Idioma", "--- EXIT TOUCH ---")
        
        AlertDialog.Builder(this)
            .setTitle("Configurações")
            .setItems(options) { _, which ->
                if (which == 5) {
                    // A OPÇÃO SECRETA
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("from_disguise", true)
                    startActivity(intent)
                    finish()
                }
            }.show()
    }
    
    override fun onBackPressed() {
        // Impede o usuário de voltar pro painel sem digitar a senha no menu secreto
        // (Deixa o comportamento padrão do Android fechar o app)
        super.onBackPressed()
    }
}
