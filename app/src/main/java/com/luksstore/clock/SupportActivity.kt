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
import com.google.firebase.firestore.FirebaseFirestore

class SupportActivity : AppCompatActivity() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var optionsContainer: LinearLayout
    private lateinit var tvTypingIndicator: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val db by lazy { FirebaseFirestore.getInstance() }
    
    // Textos Padrões (Caso o Admin não mude no Firebase)
    private var txtWelcome = "Olá! Sou a LUKS IA. Como posso te ajudar hoje?"
    private var txtInvite = "O Programa de Convites é a nossa forma de te recompensar!\n\n1. Copie seu código único no menu lateral.\n2. Envie para um amigo que ainda não tem Key.\n3. Quando ele comprar a Key dele e usar seu código, você ganha 1 dia de Key GRÁTIS na hora!\n\n⚠️ Lembrando: Só Keys compradas na LUKS STORE podem resgatar convites. Keys grátis não geram códigos."
    private var txtDiscord = "Entre no nosso Discord para suporte humano e novidades!"
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_support)

        chatContainer = findViewById(R.id.chatContainer)
        scrollView = findViewById(R.id.scrollViewChat)
        optionsContainer = findViewById(R.id.optionsContainer)
        tvTypingIndicator = findViewById(R.id.tvTypingIndicator)
        
        findViewById<ImageButton>(R.id.btnBackSupport).setOnClickListener { finish() }

        carregarTextosDinamicos()
    }

    private fun carregarTextosDinamicos() {
        db.collection("config").document("texts").get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                txtWelcome = doc.getString("ia_welcome") ?: txtWelcome
                txtInvite = doc.getString("ia_invite") ?: txtInvite
                txtDiscord = doc.getString("ia_discord") ?: txtDiscord
            }
            addBotMessage(txtWelcome)
            showInitialOptions()
        }.addOnFailureListener {
            addBotMessage(txtWelcome)
            showInitialOptions()
        }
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
                    botResponse("O erro 'Pdcache' significa que o jogo bloqueou os arquivos ou não foi aberto corretamente.\n\n1. Abra o Free Fire, entre na Sala de Treino por 2 minutos e feche.\n2. Se o erro continuar, execute o diagnóstico na aba de downloads.")
                }
                "❌ O Script não executa" -> {
                    addUserMessage(selected)
                    botResponse("O script não executa geralmente por falta de permissão de Root.\n\nVá na área de Downloads no menu, baixe o KernelSU e siga o tutorial em vídeo.")
                }
                "🎟️ O que é o Código de Convite?" -> {
                    addUserMessage(selected)
                    botResponse(txtInvite)
                }
                else -> {
                    addUserMessage(selected)
                    botResponse(txtDiscord)
                    addDiscordButton()
                }
            }
        }
    }

    private fun botResponse(text: String) {
        tvTypingIndicator.visibility = View.VISIBLE
        optionsContainer.removeAllViews() // Esconde as opções enquanto a IA "pensa"
        
        handler.postDelayed({
            tvTypingIndicator.visibility = View.GONE
            addBotMessage(text)
        }, 1500) // 1.5 segundos de delay para parecer real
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

    private fun addDiscordButton() {
        val btn = Button(this).apply {
            text = "🎮 Entrar no Discord LUKS"
            setBackgroundColor(Color.parseColor("#5865F2"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 16, 0, 0) }
            setOnClickListener { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.gg/am8eZ7BCpa"))) } catch (e: Exception) {} }
        }
        chatContainer.addView(btn)
        scrollDown()
    }

    private fun scrollDown() { 
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) } 
    }
}
