package com.luksstore.clock

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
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
        setContentView(R.layout.activity_support)

        chatContainer = findViewById(R.id.chatContainer)
        scrollView = findViewById(R.id.scrollViewChat)

        addBotMessage("Olá! Sou a IA de suporte da LUKS STORE. Selecione o erro que está enfrentando abaixo.")

        findViewById<Button>(R.id.btnErroPdcache).setOnClickListener {
            addUserMessage("Deu erro 'Pdcache não encontrado'")
            addBotMessage("Calma que é fácil resolver! Siga esses passos:\n\n1. Abra o Free Fire.\n2. Entre em uma partida de TREINAMENTO.\n3. Fique lá dentro por 1 a 3 minutos (para o jogo criar os arquivos).\n4. Feche o jogo e volte para executar o holograma.")
            addInstagramButton()
        }

        findViewById<Button>(R.id.btnErroScript).setOnClickListener {
            addUserMessage("O Script não executa nada")
            addBotMessage("Isso geralmente é falta de Root. Siga esses passos:\n\n1. Abra a área de DOWNLOAD no menu lateral esquerdo.\n2. Baixe o KernelSU ou DF Root e assista ao vídeo passo a passo.\n3. Instale e conceda permissão de Root para o app.\n4. Teste novamente.")
            addBotMessage("Se mesmo assim não der certo, consulte o suporte no Instagram abaixo.")
            addInstagramButton()
        }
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
            text = "📸 Consultar Suporte no Instagram"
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
