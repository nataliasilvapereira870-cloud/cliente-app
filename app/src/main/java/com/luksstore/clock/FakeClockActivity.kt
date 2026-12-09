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
        
        val tvTime = findViewById<TextView>(R.id.tvFakeTime)
        val tvDate = findViewById<TextView>(R.id.tvFakeDate)
        val tvStopwatch = findViewById<TextView>(R.id.tvStopwatch)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenuFake)
        val btnStartStopwatch = findViewById<Button>(R.id.btnStartStopwatch)
        
        val layoutClock = findViewById<LinearLayout>(R.id.layoutClock)
        val layoutStopwatch = findViewById<LinearLayout>(R.id.layoutStopwatch)
        val navClock = findViewById<TextView>(R.id.navClock)
        val navStopwatch = findViewById<TextView>(R.id.navStopwatch)

        // RELÓGIO NORMAL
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

        btnStartStopwatch.setOnClickListener {
            if (isStopwatchRunning) {
                isStopwatchRunning = false
                btnStartStopwatch.text = "Continuar"
            } else {
                stopwatchStartTime = SystemClock.elapsedRealtime() - stopwatchElapsed
                isStopwatchRunning = true
                btnStartStopwatch.text = "Parar"
                handler.post(stopwatchRunnable)
            }
        }

        // NAVEGAÇÃO DAS ABAS
        navClock.setOnClickListener {
            layoutClock.visibility = View.VISIBLE
            layoutStopwatch.visibility = View.GONE
            navClock.setTextColor(0xFF2979FF.toInt())
            navStopwatch.setTextColor(0xFF666666.toInt())
        }
        navStopwatch.setOnClickListener {
            layoutClock.visibility = View.GONE
            layoutStopwatch.visibility = View.VISIBLE
            navStopwatch.setTextColor(0xFF2979FF.toInt())
            navClock.setTextColor(0xFF666666.toInt())
        }

        // MENU SECRETO
        btnMenu.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add("Configurações")
            popup.menu.add("Sobre")
            
            popup.setOnMenuItemClickListener { item ->
                if (item.title == "Configurações") {
                    showFakeSettings()
                    true
                } else if (item.title == "Sobre") {
                    AlertDialog.Builder(this)
                        .setTitle("Relógio")
                        .setMessage("Versão 2.1.0\nUm simples app de relógio.")
                        .setPositiveButton("OK", null).show()
                    true
                } else false
            }
            popup.show()
        }
    }
    
    private fun showFakeSettings() {
        // Rola até o final para achar o "Exit" (igual você pediu)
        val options = arrayOf("Formato de hora", "Som do alarme", "Vibração", "Restaurar padrão", "--- EXIT TOUCH ---")
        
        AlertDialog.Builder(this)
            .setTitle("Configurações")
            .setItems(options) { _, which ->
                if (which == 4) {
                    // OPÇÃO SECRETA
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
