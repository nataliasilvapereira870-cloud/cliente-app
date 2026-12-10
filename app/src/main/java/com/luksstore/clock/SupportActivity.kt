package com.luksstore.clock

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class SupportActivity : AppCompatActivity() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var optionsContainer: LinearLayout
    private lateinit var tvTypingIndicator: TextView
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_support)

        chatContainer = findViewById(R.id.chatContainer)
        scrollView = findViewById(R.id.scrollViewChat)
        optionsContainer = findViewById(R.id.optionsContainer)
        tvTypingIndicator = findViewById(R.id.tvTypingIndicator)
        
        findViewById<ImageButton>(R.id.btnBackSupport).setOnClickListener { finish() }

        addBotMessage("Olá! Sou a LUKS IA. Como posso te ajudar hoje?")
        showInitialOptions()
    }

    private fun showInitialOptions() {
        showOptions(listOf(
            "⚠️ Erro: Pdcache não encontrado",
            "❌ O Script não executa",
            "🎟️ O que é o Código de Convite?",
            "Outro problema"
        )) { selected ->
            when(selected) {
                "⚠️ Erro: Pdcache não encontrado" -> {
                    addUserMessage(selected)
                    botResponse("O erro 'Pdcache' significa que o jogo bloqueou os arquivos ou não foi aberto corretamente.\n\n1. Abra o Free Fire, entre na Sala de Treino por 2 minutos e feche.\n2. Se o erro continuar, execute o diagnóstico abaixo.")
                    // Aqui você pode adicionar a lógica do botão de diagnóstico se quiser
                }
                "❌ O Script não executa" -> {
                    addUserMessage(selected)
                    botResponse("O script não executa geralmente por falta de permissão de Root.\n\nVá na área de Downloads no menu, baixe o KernelSU e siga o tutorial em vídeo.")
                }
                "🎟️ O que é o Código de Convite?" -> {
                    addUserMessage(selected)
                    botResponse("O Código de Convite é um sistema de recompensas!\n\n1. Você pega o seu código no menu lateral.\n2. Envia para um amigo.\n3. Se ele comprar uma Key e usar seu código, você ganha 1 dia grátis!\n\nLembrando: só Keys compradas podem resgatar códigos, Keys grátis não.")
                }
                else -> {
                    addUserMessage(selected)
                    botResponse("Para problemas variados, a melhor solução é falar com um humano.")
                    addInstagramButton()
                }
            }
        }
    }

    private fun botResponse(text: String) {
        tvTypingIndicator.visibility = View.VISIBLE
        optionsContainer.removeAllViews() // Esconde os botões enquanto a IA pensa
        
        handler.postDelayed({
            tvTypingIndicator.visibility = View.GONE
            addBotMessage(text)
            if (text.contains("humano")) addInstagramButton()
            // Se quiser que os botões voltem, basta chamar showInitialOptions() aqui
        }, 1500) // 1.5 segundos de delay
    }

    private fun addBotMessage(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#222222"))
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8, 64, 16) }
            alpha = 0f; animate().alpha(1f).setDuration(300).start()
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
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(64, 16, 0, 8); gravity = Gravity.END }
        }
        chatContainer.addView(tv)
        scrollDown()
    }

    private fun showOptions(options: List<String>, onClick: (String) -> Unit) {
        optionsContainer.removeAllViews()
        for (option in options) {
            val btn = Button(this).apply {
                text = option
                setBackgroundColor(Color.parseColor("#1A1A1A"))
                setTextColor(Color.parseColor("#A020F0"))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 8, 0, 0) }
                setOnClickListener { optionsContainer.removeAllViews(); onClick(option) }
            }
            optionsContainer.addView(btn)
        }
        scrollDown()
    }

    private fun addInstagramButton() {
        val btn = Button(this).apply {
            text = "📸 Falar com Suporte"
            setBackgroundColor(Color.parseColor("#E1306C"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 16, 0, 0) }
            setOnClickListener { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/luksstore001"))) } catch (e: Exception) {} }
        }
        chatContainer.addView(btn)
        scrollDown()
    }

    private fun scrollDown() { scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) } }
}
