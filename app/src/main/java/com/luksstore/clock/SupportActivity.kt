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
import java.util.*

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
                    botResponse("O erro 'Pdcache' significa que o jogo bloqueou os arquivos ou não foi aberto corretamente.\n\n1. Abra o Free Fire, entre na Sala de Treino por 2 minutos e feche.\n2. Se o erro continuar, execute o diagnóstico abaixo para limpar o cache do jogo.")
                    addDiagnosticButton()
                }
                "❌ O Script não executa" -> {
                    addUserMessage(selected)
                    botResponse("O script não executa geralmente por falta de permissão de Root.\n\nVá na área de Downloads no menu, baixe o KernelSU e siga o tutorial em vídeo.")
                    addInstagramButton()
                }
                "🎟️ O que é o Código de Convite?" -> {
                    addUserMessage(selected)
                    botResponse("O Programa de Convites é a nossa forma de te recompensar!\n\n1. Copie seu código único no menu lateral.\n2. Envie para um amigo que ainda não tem Key.\n3. Quando ele comprar a Key dele e usar seu código, você ganha 1 dia de Key GRÁTIS na hora!\n\n⚠️ Lembrando: Só Keys compradas na LUKS STORE podem resgatar convites. Keys grátis não geram códigos.")
                }
                else -> {
                    addUserMessage(selected)
                    botResponse("Para problemas variados, a melhor solução é falar com um humano no nosso Instagram.")
                    addInstagramButton()
                }
            }
        }
    }

    private fun botResponse(text: String) {
        tvTypingIndicator.visibility = View.VISIBLE
        optionsContainer.removeAllViews()
        handler.postDelayed({
            tvTypingIndicator.visibility = View.GONE
            addBotMessage(text)
        }, 1500)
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
            text = "📸 Falar com Suporte no Instagram"
            setBackgroundColor(Color.parseColor("#E1306C"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 16, 0, 0) }
            setOnClickListener { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/luksstore001"))) } catch (e: Exception) {} }
        }
        chatContainer.addView(btn)
        scrollDown()
    }

    private fun addDiagnosticButton() {
        val btn = Button(this).apply {
            text = "🛠️ Executar Diagnóstico Automático"
            setBackgroundColor(Color.parseColor("#00E676"))
            setTextColor(Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 16, 0, 0) }
            setOnClickListener {
                if (Shell.mode() == Shell.NONE) return@setOnClickListener Toast.makeText(this@SupportActivity, "Root necessário.", Toast.LENGTH_SHORT).show()
                val scriptFix = """
                    #!/system/bin/sh
                    echo "Iniciando Analise e Correcao..."
                    am force-stop com.dts.freefireth
                    chmod -R 777 /data/data/com.dts.freefireth/files/
                    chown -R 1000:1000 /data/data/com.dts.freefireth/files/
                    restorecon -R /data/data/com.dts.freefireth/files/
                    echo "[OK] Permissoes corrigidas!"
                    echo "Agora abra o Free Fire, entre no Treino por 2 minutos e feche."
                """.trimIndent()
                val path = TmpStage.stage(this@SupportActivity, "fix_${System.currentTimeMillis()}", scriptFix)
                if (path != null) {
                    val intent = Intent(this@SupportActivity, TerminalActivity::class.java)
                    intent.putExtra("SCRIPT_PATH", path)
                    startActivity(intent)
                    addBotMessage("Análise concluída! Agora abra o Free Fire, jogue 2 minutos no Treino, feche e tente aplicar o mod novamente.")
                }
            }
        }
        chatContainer.addView(btn)
        scrollDown()
    }

    private fun scrollDown() { scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) } }
}
