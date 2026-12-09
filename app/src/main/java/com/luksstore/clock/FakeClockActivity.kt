package com.luksstore.clock

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class FakeClockActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fake_clock)
        
        val tvTime = findViewById<TextView>(R.id.tvFakeTime)
        val tvDate = findViewById<TextView>(R.id.tvFakeDate)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenuFake)

        val runnable = object : Runnable {
            override fun run() {
                val now = Date()
                tvTime.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
                tvDate.text = SimpleDateFormat("EEE, dd 'de' MMM", Locale("pt", "BR")).format(now)
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(runnable)

        // Menu secreto
        btnMenu.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add("Configurações")
            popup.menu.add("Sobre")
            popup.menu.add("Sair (Abrir Painel)") // A OPÇÃO SECRETA
            
            popup.setOnMenuItemClickListener { item ->
                when (item.title) {
                    "Sair (Abrir Painel)" -> {
                        // Abre o painel verdadeiro
                        val intent = Intent(this, MainActivity::class.java)
                        intent.putExtra("from_disguise", true)
                        startActivity(intent)
                        finish()
                        true
                    }
                    "Sobre" -> { 
                        android.widget.Toast.makeText(this, "Relógio v1.0", android.widget.Toast.LENGTH_SHORT).show()
                        true 
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }
    
    override fun onBackPressed() {
        // Impede de voltar para o painel sem ser pelo menu
        // Não faz nada
    }
}
