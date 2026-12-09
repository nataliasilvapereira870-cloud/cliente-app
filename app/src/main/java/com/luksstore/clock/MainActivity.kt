package com.luksstore.clock

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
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
    private lateinit var dynamicMenuContainer: LinearLayout
    
    // Elementos do Menu
    private lateinit var menuDownload: LinearLayout
    private lateinit var menuSupport: LinearLayout
    private lateinit var menuAbout: LinearLayout
    private lateinit var menuSettings: LinearLayout
    
    // Ícones do Menu (para mudar a cor)
    private lateinit var icDownload: ImageView
    private lateinit var icSupport: ImageView
    private lateinit var icAbout: ImageView
    private lateinit var icSettings: ImageView
    
    private lateinit var activateBtn: Button
    
    private var appListener: ListenerRegistration? = null
    private var keyRevokeListener: ListenerRegistration? = null
    private var menuListener: ListenerRegistration? = null
    
    private var currentKey = ""
    private var expiresAt = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var countdownRunnable: Runnable? = null
    private var kicked = false
    private var currentThemeColor = "#A020F0" // Cor padrão (Roxo)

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
        dynamicMenuContainer = findViewById(R.id.dynamicMenuContainer)
        
        // Menu Items e Ícones
        menuDownload = findViewById(R.id.menuDownload)
        menuSupport = findViewById(R.id.menuSupport)
        menuAbout = findViewById(R.id.menuAbout)
        menuSettings = findViewById(R.id.menuSettings)
        
        icDownload = menuDownload.getChildAt(0) as ImageView
        icSupport = menuSupport.getChildAt(0) as ImageView
        icAbout = menuAbout.getChildAt(0) as ImageView
        icSettings = menuSettings.getChildAt(0) as ImageView
        
        activateBtn = findViewById(R.id.activate)

        findViewById<ImageView>(R.id.menuBtn).setOnClickListener { drawer.openDrawer(GravityCompat.START) }
        
        // Aplica o tema salvo
        loadTheme()
        
        // Começa com o menu bloqueado (escondido)
        setMenuLockedState(true)

        menuAbout.setOnClickListener { drawer.closeDrawers(); showAboutDialog() }
        menuSettings.setOnClickListener { drawer.closeDrawers(); showThemeDialog() }
        menuDownload.setOnClickListener { drawer.closeDrawers() }
        menuSupport.setOnClickListener { drawer.closeDrawers() }

        FirebaseAuth.getInstance().signInAnonymously().addOnCompleteListener { authTask ->
            if (!authTask.isSuccessful) {
                Toast.makeText(this, "Erro de conexão com o servidor.", Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }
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
    
    // ESCONDE OU MOSTRA OS ITENS DO MENU BASEADO NO STATUS DA KEY
    private fun setMenuLockedState(isLocked: Boolean) {
        val visibility = if (isLocked) View.GONE else View.VISIBLE
        menuDownload.visibility = visibility
        menuSupport.visibility = visibility
        dynamicMenuContainer.visibility = visibility
        // Configurações e Sobre sempre ficam visíveis
    }

    private fun prefs() = getSharedPreferences("clock", Context.MODE_PRIVATE)

    private fun loadTheme() {
        val savedColor = prefs().getString("theme_color", "#A020F0") ?: "#A020F0"
        applyTheme(savedColor)
    }

    private fun applyTheme(colorHex: String) {
        currentThemeColor = colorHex
        val colorInt = Color.parseColor(colorHex)
        val tintList = ColorStateList.valueOf(colorInt)
        
        // Muda a cor do relógio e botões
        statusText.setTextColor(colorInt)
        activateBtn.backgroundTintList = tintList
        keyInput.backgroundTintList = tintList
        
        // MUDA A COR DOS ÍCONES (O SEGREDO ESTÁ AQUI: imageTintList)
        icDownload.imageTintList = tintList
        icSupport.imageTintList = tintList
        icAbout.imageTintList = tintList
        icSettings.imageTintList = tintList

        // Recarrega os botões da tela principal para pegar a borda nova
        if (btnContainer.childCount > 0) {
            watchButtons() 
        }
    }

    private fun showThemeDialog() {
        val themes = arrayOf("Roxo (Original)", "Vermelho", "Azul", "Verde", "Amarelo")
        val hexColors = arrayOf("#A020F0", "#FF1744", "#2979FF", "#00E676", "#FFC107")
        
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Escolha o Tema")
        builder.setItems(themes) { _, which ->
            val hex = hexColors[which]
            prefs().edit().putString("theme_color", hex).apply()
            applyTheme(hex)
            Toast.makeText(this, "Tema alterado!", Toast.LENGTH_SHORT).show()
        }
        builder.show()
    }

    private fun showAboutDialog() {
        val v = LayoutInflater.from(this).inflate(R.layout.dialog_about, null)
        val tvStatus = v.findViewById<TextView>(R.id.tvStatus)
        val tvSystem = v.findViewById<TextView>(R.id.tvSystem)
        val tvKeyTime = v.findViewById<TextView>(R.id.tvKeyTime)
        
        tvStatus.text = "Status: " + if (kicked) "OFFLINE" else "ONLINE"
        tvSystem.text = "Sistema: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        
        val timeLeft = if (expiresAt > 0) {
            val restante = expiresAt - System.currentTimeMillis()
            val d = restante / (1000 * 60 * 60 * 24)
            val h = (restante / (1000 * 60 * 60)) % 24
            "$d dias e $h horas restantes"
        } else "Sem Key ativa"
        
        tvKeyTime.text = "Tempo de Key: $timeLeft"
        
        AlertDialog.Builder(this).setView(v).setPositiveButton("Fechar", null).show()
    }

    private fun setupDynamicMenu() {
        menuListener = db.collection("menu_items").addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            dynamicMenuContainer.removeAllViews()
            
            snap?.documents?.forEach { doc ->
                val title = doc.getString("title") ?: "Sem Nome"
                val icon = doc.getString("icon") ?: "📌"
                val type = doc.getString("type") ?: "text"
                val videoUrl = doc.getString("videoUrl") ?: ""
                val actionUrl = doc.getString("actionUrl") ?: ""
                val scriptCode = doc.getString("scriptCode") ?: ""
                val description = doc.getString("description") ?: ""

                val btn = Button(this).apply {
                    text = "$icon  $title"
                    setBackgroundColor(0xFF1A1A1A.toInt())
                    setTextColor(Color.parseColor(currentThemeColor))
                    setPadding(16, 16, 16, 16)
                    textSize = 14f
                    setOnClickListener { 
                        val intent = Intent(this@MainActivity, MenuItemActivity::class.java)
                        intent.putExtra("title", title)
                        intent.putExtra("type", type)
                        intent.putExtra("videoUrl", videoUrl)
                        intent.putExtra("actionUrl", actionUrl)
                        intent.putExtra("scriptCode", scriptCode)
                        intent.putExtra("description", description)
                        startActivity(intent)
                        drawer.closeDrawers()
                    }
                }
                dynamicMenuContainer.addView(btn)
            }
        }
    }

    private fun activate() {
        val code = keyInput.text.toString().trim().uppercase()
        if (code.isEmpty()) return Toast.makeText(this, "Digite a Key", Toast.LENGTH_SHORT).show()
        if (Shell.mode() == Shell.NONE) return Toast.makeText(this, "Root ou Shizuku necessário", Toast.LENGTH_SHORT).show()
        validate(code, true)
    }

    // --- CORREÇÃO DA VALIDAÇÃO DA KEY ---
    private fun validate(code: String, persist: Boolean = false) {
        db.collection("keys").document(code).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    Toast.makeText(this, "Key não encontrada ou inválida!", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }
                
                val k = doc.toObject(KeyEntry::class.java) 
                if (k == null) {
                    Toast.makeText(this, "Erro ao ler dados da Key.", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }
                
                val myId = deviceId()

                if (k.revoked) {
                    Toast.makeText(this, "Esta Key foi revogada pelo vendedor.", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }
                
                var finalExpiresAt = k.expiresAt
                if (k.activatedAt == 0L) {
                    finalExpiresAt = System.currentTimeMillis() + k.durationMs
                    doc.reference.update("activatedAt", System.currentTimeMillis(), "expiresAt", finalExpiresAt)
                } else if (k.expiresAt < System.currentTimeMillis()) {
                    Toast.makeText(this, "Key expirada! O tempo acabou.", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }

                if (k.deviceIds.contains(myId)) {
                    concluirAtivacao(code, finalExpiresAt, persist)
                } else {
                    if (k.deviceIds.size < k.maxDevices) {
                        doc.reference.update("deviceIds", FieldValue.arrayUnion(myId))
                            .addOnSuccessListener { concluirAtivacao(code, finalExpiresAt, persist) }
                            .addOnFailureListener { e -> Toast.makeText(this, "Erro ao registrar aparelho: ${e.message}", Toast.LENGTH_LONG).show() }
                    } else {
                        Toast.makeText(this, "⛔ Limite de ${k.maxDevices} aparelho(s) atingido.", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Erro de conexão: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun concluirAtivacao(code: String, exp: Long, persist: Boolean) {
        val uid = FirebaseAuth.getInstance().currentUser!!.uid
        val myId = deviceId()
        db.collection("sessions").document(uid)
            .set(mapOf("keyCode" to code, "deviceId" to myId, "at" to System.currentTimeMillis()))
            .addOnSuccessListener {
                if (persist) prefs().edit().putString("key", code).apply()
                currentKey = code
                unlock(exp)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Erro ao criar sessão: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun deviceId(): String {
        var id = prefs().getString("did", null)
        if (id == null) { id = UUID.randomUUID().toString(); prefs().edit().putString("did", id).apply() }
        return id
    }

    private fun unlock(exp: Long) {
        kicked = false
        expiresAt = exp
        lockView.visibility = View.GONE
        btnContainer.visibility = View.VISIBLE
        setMenuLockedState(false) // LIBERA O MENU
        watchButtons(); watchConfig(); watchKeyRevocation(); startCountdown()
    }

    private fun startCountdown() {
        countdownRunnable?.let { handler.removeCallbacks(it) }
        countdownRunnable = object : Runnable {
            override fun run() {
                if (kicked) return
                val restante = expiresAt - System.currentTimeMillis()
                if (restante <= 0) {
                    clockText.text = "00:00:00"
                    kick("Key expirada! Tempo esgotado.")
                    return
                }
                val d = restante / (1000 * 60 * 60 * 24)
                val h = (restante / (1000 * 60 * 60)) % 24
                val m = (restante / (1000 * 60)) % 60
                val s = (restante / 1000) % 60
                if (d > 0) clockText.text = String.format("%dd %02d:%02d:%02d", d, h, m, s)
                else clockText.text = String.format("%02d:%02d:%02d", h, m, s)
                statusText.text = "ONLINE • Key Ativa"
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(countdownRunnable!!)
    }

    private fun watchKeyRevocation() {
        keyRevokeListener?.remove()
        keyRevokeListener = db.collection("keys").document(currentKey).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            if (snap == null || !snap.exists()) kick("Key excluída")
            else if (snap.getBoolean("revoked") == true) kick("Key revogada pelo vendedor")
        }
    }

    private fun watchConfig() {
        db.collection("config").document("app").addSnapshotListener { snap, err ->
            if (err == null && snap?.getBoolean("online") == false) kick("Desativado pelo vendedor")
        }
    }

    private fun watchButtons() {
        appListener?.remove()
        appListener = db.collection("buttons").addSnapshotListener { snap, err ->
            if (err != null) { kick("Sessão inválida"); return@addSnapshotListener }
            btnContainer.removeAllViews()
            snap?.documents?.sortedBy { it.getLong("order") ?: 0L }?.forEach { doc ->
                val b = doc.toObject(AppButton::class.java) ?: return@forEach
                btnContainer.addView(makeButton(b))
            }
        }
    }

    private fun makeButton(b: AppButton): View {
        val btn = Button(this)
        btn.text = b.label
        btn.setTextColor(Color.WHITE)
        btn.textSize = 16f
        
        val drawable = android.graphics.drawable.GradientDrawable()
        drawable.setColor(Color.parseColor("#1A1A1A"))
        drawable.setStroke(4, Color.parseColor(currentThemeColor))
        drawable.cornerRadius = 30f
        btn.background = drawable
        
        btn.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 
            150
        ).apply { setMargins(24, 12, 24, 12) }
        
        btn.setOnClickListener { runScript(b) }
        return btn
    }
    
    private fun runScript(b: AppButton) {
        if (Shell.mode() == Shell.NONE) return Toast.makeText(this, "Root ou Shizuku necessário", Toast.LENGTH_SHORT).show()
        db.collection("buttons").document(b.id).get().addOnSuccessListener { doc ->
            if (!doc.exists()) return@addOnSuccessListener Toast.makeText(this, "Botão excluído.", Toast.LENGTH_SHORT).show()
            val bAtualizado = doc.toObject(AppButton::class.java) ?: return@addOnSuccessListener
            if (bAtualizado.backupPaths.isNotBlank()) Root.backup(bAtualizado.backupPaths, this)
            val path = TmpStage.stage(this, bAtualizado.id, bAtualizado.script)
            if (path == null) return@addOnSuccessListener Toast.makeText(this, "Falha no script", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, TerminalActivity::class.java)
            intent.putExtra("SCRIPT_PATH", path) 
            startActivity(intent)
        }.addOnFailureListener { Toast.makeText(this, "Erro de conexão.", Toast.LENGTH_SHORT).show() }
    }

    private fun kick(motivo: String) {
        if (kicked) return
        kicked = true
        appListener?.remove(); keyRevokeListener?.remove(); countdownRunnable?.let { handler.removeCallbacks(it) }
        btnContainer.removeAllViews()
        btnContainer.visibility = View.GONE
        lockView.visibility = View.VISIBLE
        setMenuLockedState(true) // BLOQUEIA O MENU NOVAMENTE
        statusText.text = "OFFLINE — $motivo"
        clockText.text = "00:00:00"
        Thread {
            TmpStage.sweepAll(this)
            FirebaseAuth.getInstance().currentUser?.let { db.collection("sessions").document(it.uid).delete() }
            prefs().edit().remove("key").apply()
        }.start()
        Toast.makeText(this, motivo, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        appListener?.remove(); keyRevokeListener?.remove(); menuListener?.remove()
        countdownRunnable?.let { handler.removeCallbacks(it) }; super.onDestroy()
    }
}
