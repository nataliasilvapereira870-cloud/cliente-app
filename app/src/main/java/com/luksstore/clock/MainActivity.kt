package com.luksstore.clock

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.*

class MainActivity : AppCompatActivity() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private lateinit var drawer: DrawerLayout
    private lateinit var btnContainer: LinearLayout
    private lateinit var lockView: LinearLayout
    private lateinit var clockText: TextView
    private lateinit var statusText: TextView
    private lateinit var rootBanner: TextView
    private lateinit var keyInput: EditText
    private lateinit var dynamicMenuContainer: LinearLayout // Onde os itens do menu vão ficar
    
    private var appListener: ListenerRegistration? = null
    private var keyRevokeListener: ListenerRegistration? = null
    private var menuListener: ListenerRegistration? = null
    
    private var currentKey = ""
    private var expiresAt = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var countdownRunnable: Runnable? = null
    private var kicked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawer = findViewById(R.id.drawer)
        btnContainer = findViewById(R.id.btnContainer)
        lockView = findViewById(R.id.lockView)
        clockText = findViewById(R.id.clockText)
        statusText = findViewById(R.id.statusText)
        rootBanner = findViewById(R.id.rootBanner)
        keyInput = findViewById(R.id.keyInput)
        
        // IMPORTANTE: Você precisa adicionar um LinearLayout com id "dynamicMenuContainer"
        // dentro do DrawerLayout no seu activity_main.xml
        dynamicMenuContainer = findViewById(R.id.dynamicMenuContainer) 

        findViewById<Button>(R.id.activate).setOnClickListener { activate() }
        findViewById<LinearLayout>(R.id.menuBtn).setOnClickListener { drawer.openDrawer(GravityCompat.START) }
        
        // Mantenha os botões antigos, mas eles também podem ser adicionados dinamicamente depois
        findViewById<LinearLayout>(R.id.settingsItem).setOnClickListener { drawer.closeDrawers(); showStatusDialog() }

        if (!Integrity.signatureOk(this)) toast("APK não assinado")

        FirebaseAuth.getInstance().signInAnonymously().addOnCompleteListener {
            Thread {
                val m = Shell.detect()
                runOnUiThread {
                    when (m) {
                        Shell.ROOT -> { rootBanner.text = "ROOT OK"; rootBanner.setTextColor(0xFF00E676.toInt()) }
                        Shell.SHIZUKU -> { rootBanner.text = "SHIZUKU OK"; rootBanner.setTextColor(0xFFFFC107.toInt()) }
                        else -> { 
                            rootBanner.text = "SEM ROOT"; rootBanner.setTextColor(0xFFFF1744.toInt())
                            rootBanner.setOnClickListener { Shell.requestShizuku(); handler.postDelayed({ Shell.detect() }, 1500) }
                        }
                    }
                    if (m != Shell.NONE) TmpStage.sweepAll(this@MainActivity)
                    val saved = prefs().getString("key", null)
                    if (saved != null) { keyInput.setText(saved); validate(saved) }
                }
            }.start()
        }
        
        setupDynamicMenu()
    }

    private fun setupDynamicMenu() {
        menuListener?.remove()
        menuListener = db.collection("menu_items").addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            dynamicMenuContainer.removeAllViews()
            
            snap?.documents?.forEach { doc ->
                val title = doc.getString("title") ?: "Sem Nome"
                val type = doc.getString("type") ?: "text"
                val instruction = doc.getString("instruction") ?: ""
                val content = doc.getString("content") ?: ""

                // Cria a instrução (se tiver)
                if (instruction.isNotBlank()) {
                    val tvInst = TextView(this).apply {
                        text = instruction
                        setPadding(24, 8, 24, 8)
                        setTextColor(0xFFAAAAAA.toInt())
                        textSize = 12f
                    }
                    dynamicMenuContainer.addView(tvInst)
                }

                // Cria o botão do menu
                val btn = Button(this).apply {
                    text = title
                    setBackgroundColor(0xFF333333.toInt())
                    setTextColor(0xFFFFFFFF.toInt())
                    setOnClickListener { handleMenuItemClick(type, content, title) }
                }
                dynamicMenuContainer.addView(btn)
            }
        }
    }

    private fun handleMenuItemClick(type: String, content: String, title: String) {
        drawer.closeDrawers()
        when (type) {
            "link", "download" -> {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(content))
                    startActivity(intent)
                } catch (e: Exception) {
                    toast("Não foi possível abrir o link.")
                }
            }
            "script" -> {
                if (Shell.mode() == Shell.NONE) return toast("Root necessário para rodar análise.")
                val path = TmpStage.stage(this, UUID.randomUUID().toString().take(8), content)
                if (path != null) {
                    val intent = Intent(this, TerminalActivity::class.java)
                    intent.putExtra("SCRIPT_PATH", path)
                    startActivity(intent)
                }
            }
            "text" -> {
                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(content)
                    .setPositiveButton("OK", null).show()
            }
        }
    }

    // --- MANTENHA AS FUNÇÕES DE KEY E SCRIPT (Abaixo) ---
    
    private fun prefs() = getSharedPreferences("clock", Context.MODE_PRIVATE)
    private fun activate() { /* ... */ }
    private fun validate(code: String, persist: Boolean = false) { /* ... */ }
    private fun concluirAtivacao(code: String, exp: Long, persist: Boolean) { /* ... */ }
    private fun deviceId(): String { /* ... */ }
    private fun unlock(exp: Long) { /* ... */ }
    private fun startCountdown() { /* ... */ }
    private fun watchKeyRevocation() { /* ... */ }
    private fun watchConfig() { /* ... */ }
    private fun watchButtons() { /* ... */ }
    private fun makeButton(b: AppButton): View { /* ... */ }
    
    private fun runScript(b: AppButton) {
        if (Shell.mode() == Shell.NONE) return toast("Root ou Shizuku necessário")
        
        // A CORREÇÃO DO CACHE:
        db.collection("buttons").document(b.id).get().addOnSuccessListener { doc ->
            if (!doc.exists()) return@addOnSuccessListener toast("Botão excluído.")
            val bAtualizado = doc.toObject(AppButton::class.java) ?: return@addOnSuccessListener
            
            if (bAtualizado.backupPaths.isNotBlank()) Root.backup(bAtualizado.backupPaths, this)
            val path = TmpStage.stage(this, bAtualizado.id, bAtualizado.script)
            if (path == null) return@addOnSuccessListener toast("Falha no script")
            
            val intent = Intent(this, TerminalActivity::class.java)
            intent.putExtra("SCRIPT_PATH", path) 
            startActivity(intent)
        }.addOnFailureListener { toast("Erro de conexão.") }
    }

    private fun kick(motivo: String) { /* ... */ }
    private fun showStatusDialog() { /* ... */ }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        appListener?.remove()
        keyRevokeListener?.remove()
        menuListener?.remove()
        countdownRunnable?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }
}
