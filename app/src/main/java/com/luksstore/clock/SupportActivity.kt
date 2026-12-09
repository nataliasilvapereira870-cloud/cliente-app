package com.luksstore.clock

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SupportActivity : AppCompatActivity() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollView: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Bloqueia print e gravação de tela
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        
        setContentView(R.layout.activity_support)

        chatContainer = findViewById(R.id.chatContainer)
        // AQUI ESTÁ A CORREÇÃO: Usando o ID que criamos no XML
        scrollView = findViewById(R.id.scrollViewChat) 

        addBotMessage("Olá! Sou a IA de suporte da LUKS STORE. Selecione o erro que está enfrentando abaixo.")

        findViewById<Button>(R.id.btnErroPdcache).setOnClickListener {
            handlePdcacheError()
        }

        findViewById<Button>(R.id.btnErroScript).setOnClickListener {
            addUserMessage("O Script não executa nada")
            addBotMessage("Isso geralmente ocorre por falta de permissão de Root. Vá no seu Magisk/KernelSU e certifique-se de que o app 'Relógio' tem permissão de Superusuário concedida.")
            addInstagramButton()
        }
    }

    private fun handlePdcacheError() {
        addUserMessage("Deu erro 'Pdcache não encontrado'")
        addBotMessage("Isso significa que o arquivo do jogo está protegido ou você não abriu o jogo antes.\n\n1. Abra o Free Fire, entre na Sala de Treino e feche.\n2. Se o erro continuar, execute o diagnóstico abaixo.")
        
        val btnDiag = Button(this).apply {
            text = "🛠️ Executar Diagnóstico"
            setBackgroundColor(Color.parseColor("#00E676"))
            setTextColor(Color.BLACK)
            setOnClickListener {
                addUserMessage("Executei o diagnóstico.")
                addBotMessage("O diagnóstico abriu no terminal. Tire um print da tela e envie no meu Instagram. Clique abaixo para falar comigo.")
                addInstagramButton()
            }
        }
        chatContainer.addView(btnDiag)
    }

    private fun addBotMessage(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#222222"))
            setPadding(24, 24, 24, 24)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 8, 64, 16)
            layoutParams = params
        }
        chatContainer.addView(tv)
        scrollDown()
    }

    private fun addUserMessage(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.parseColor("#A020F0"))
            setPadding(24, 24, 24, 24)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(64, 16, 0, 8)
            params.gravity = Gravity.END
            layoutParams = params
        }
        chatContainer.addView(tv)
        scrollDown()
    }

    private fun addInstagramButton() {
        val btn = Button(this).apply {
            text = "📸 Mandar Print no Instagram"
            setBackgroundColor(Color.parseColor("#E1306C"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/luksstore001"))
                    startActivity(intent)
                } catch (e: Exception) {}
            }
        }
        chatContainer.addView(btn)
        scrollDown()
    }

    private fun scrollDown() {
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }
}
