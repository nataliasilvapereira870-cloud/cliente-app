package com.luksstore.clock

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class SupportActivity : AppCompatActivity() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var optionsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_support)

        chatContainer = findViewById(R.id.chatContainer)
        scrollView = findViewById(R.id.scrollViewChat)
        optionsContainer = findViewById(R.id.optionsContainer) // Precisamos adicionar isso no XML

        addBotMessage("Olá! Sou a IA de suporte da LUKS STORE. Como posso te ajudar hoje?")
        
        // Mostra as opções iniciais
        showOptions(listOf(
            "Erro: Pdcache não encontrado",
            "O Script não executa",
            "Outro problema"
        )) { selected ->
            when(selected) {
                "Erro: Pdcache não encontrado" -> {
                    addUserMessage(selected)
                    solvePdcache()
                }
                "O Script não executa" -> {
                    addUserMessage(selected)
                    solveScript()
                }
                else -> {
                    addUserMessage(selected)
                    addBotMessage("Para problemas variados, a melhor solução é falar com um humano.")
                    addInstagramButton()
                }
            }
        }
    }

    private fun solvePdcache() {
        addBotMessage("O erro 'Pdcache' significa que o jogo bloqueou os arquivos ou não foi aberto corretamente.")
        addBotMessage("Vou tentar limpar o cache e corrigir as permissões do seu jogo agora. Clique no botão abaixo para rodar a análise automática.")

        val btnAnalise = Button(this).apply {
            text = "🛠️ Executar Análise Automática"
            setBackgroundColor(Color.parseColor("#00E676"))
            setTextColor(Color.BLACK)
            setPadding(16, 16, 16, 16)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16, 0, 16) }
            
            setOnClickListener {
                if (Shell.mode() == Shell.NONE) {
                    Toast.makeText(this@SupportActivity, "Root necessário para análise.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                // Aqui roda o script de correção de permissão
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
        chatContainer.addView(btnAnalise)
        scrollDown()

        // Depois da análise, pergunta se resolveu
        addBotMessage("Funcionou?")
        showOptions(listOf("Sim, funcionou!", "Não, ainda dá erro")) { selected ->
            addUserMessage(selected)
            if (selected == "Sim, funcionou!") {
                addBotMessage("Que bom que deu certo! Bom jogo. 🚀")
            } else {
                addBotMessage("Vamos tentar mais uma coisa. Vá nas configurações do seu celular > Aplicativos > Free Fire > Armazenamento > Limpar Cache. Depois abra o jogo no Treino e tente de novo.")
                addBotMessage("Se mesmo assim não funcionar, precisará de suporte humano.")
                addInstagramButton()
            }
        }
    }

    private fun solveScript() {
        addBotMessage("O script não executa geralmente por falta de permissão de Root.")
        addBotMessage("1. Vá na área de DOWNLOADS no menu lateral.\n2. Baixe o KernelSU ou DF Root.\n3. Assista ao vídeo passo a passo e instale.")
        addBotMessage("Você já instalou o Root e concedeu permissão para o app 'Relógio'?")
        
        showOptions(listOf("Sim, já fiz isso", "Não, preciso baixar")) { selected ->
            addUserMessage(selected)
            if (selected == "Sim, já fiz isso") {
                addBotMessage("Se o Root está concedido e o script não roda, pode ser um bloqueio do Android. Tente consultar o suporte no Instagram.")
                addInstagramButton()
            } else {
                addBotMessage("Acesse a área de Downloads no menu e siga o tutorial.")
            }
        }
    }

    // Funções Auxiliares da Interface do Chat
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

    // Cria os botões de opção dinamicamente
    private fun showOptions(options: List<String>, onClick: (String) -> Unit) {
        optionsContainer.removeAllViews() // Limpa opções antigas
        for (option in options) {
            val btn = Button(this).apply {
                text = option
                setBackgroundColor(Color.parseColor("#333333"))
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 8, 0, 0) }
                
                setOnClickListener {
                    optionsContainer.removeAllViews() // Esconde as opções após clicar
                    onClick(option)
                }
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
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16, 0, 0) }
            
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
