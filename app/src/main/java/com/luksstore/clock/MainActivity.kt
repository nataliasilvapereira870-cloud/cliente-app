package com.luksstore.clock

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import nl.dionsegijn.konfetti.xml.KonfettiView
import java.util.*
import java.util.concurrent.TimeUnit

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
    
    private lateinit var layoutNotification: LinearLayout
    private lateinit var tvNotificationBanner: TextView
    
    private lateinit var menuDownload: LinearLayout
    private lateinit var menuSupport: LinearLayout
    private lateinit var menuAbout: LinearLayout
    private lateinit var menuSettings: LinearLayout
    private lateinit var menuInvite: LinearLayout
    
    private lateinit var icDownload: ImageView
    private lateinit var icSupport: ImageView
    private lateinit var icAbout: ImageView
    private lateinit var icSettings: ImageView
    private lateinit var icInvite: ImageView
    
    private lateinit var activateBtn: Button
    
    // VARIAVEIS DE SOM E CONFETTE
    private lateinit var konfettiView: KonfettiView
    private lateinit var soundPool: SoundPool
    private var soundClick = 0
    private var soundSuccess = 0
    
    private var appListener: ListenerRegistration? = null
    private var keyRevokeListener: ListenerRegistration? = null
    private var menuListener: ListenerRegistration? = null
    private var notificationListener: ListenerRegistration? = null
    
    private var currentKey = ""
    private var expiresAt = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var countdownRunnable: Runnable? = null
    private var kicked = false
    private var currentThemeColor = "#A020F0"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("clock", Context.MODE_PRIVATE)
        val isDisguiseActive = prefs.getBoolean("disguise_active", false)
        val isFromDisguise = intent.getBooleanExtra("from_disguise", false)
        
        if (isDisguiseActive && !isFromDisguise) {
            startActivity(Intent(this, FakeClockActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        drawer = findViewById(R.id.drawer)
        btnContainer = findViewById(R.id.btnContainer)
        lockView = findViewById(R.id.lockView)
        clockText = findViewById(R.id.clockText)
        statusText = findViewById(R.id.statusText)
        rootBanner = findViewById(R.id.rootBanner)
        keyInput = findViewById(R.id.keyInput)
        dynamicMenuContainer = findViewById(R.id.dynamicMenuContainer)
        layoutNotification = findViewById(R.id.layoutNotification)
        tvNotificationBanner = findViewById(R.id.tvNotificationBanner)
        
        menuDownload = findViewById(R.id.menuDownload)
        menuSupport = findViewById(R.id.menuSupport)
        menuAbout = findViewById(R.id.menuAbout)
        menuSettings = findViewById(R.id.menuSettings)
        menuInvite = findViewById(R.id.menuInvite)
        
        icDownload = menuDownload.getChildAt(0) as ImageView
        icSupport = menuSupport.getChildAt(0) as ImageView
        icAbout = menuAbout.getChildAt(0) as ImageView
        icSettings = menuSettings.getChildAt(0) as ImageView
        icInvite = menuInvite.getChildAt(0) as ImageView
        activateBtn = findViewById(R.id.activate)

        // INICIALIZA SONS E CONFETES
        soundPool = SoundPool.Builder().setMaxStreams(5).build()
        soundClick = soundPool.load(this, R.raw.click, 1)
        soundSuccess = soundPool.load(this, R.raw.success, 1)
        konfettiView = findViewById(R.id.konfettiView)

        activateBtn.setOnClickListener { v -> v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); playSound(soundClick); activate() }
        menuSupport.setOnClickListener { v -> v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); playSound(soundClick); drawer.closeDrawers(); startActivity(Intent(this, SupportActivity::class.java)); overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out) }
        menuInvite.setOnClickListener { v -> v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); playSound(soundClick); drawer.closeDrawers(); startActivity(Intent(this, InviteActivity::class.java)); overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out) }
        findViewById<ImageView>(R.id.menuBtn).setOnClickListener { v -> v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); playSound(soundClick); drawer.openDrawer(GravityCompat.START) }
        findViewById<ImageButton>(R.id.btnCloseNotification).setOnClickListener { layoutNotification.visibility = View.GONE }
        menuAbout.setOnClickListener { v -> v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); playSound(soundClick); drawer.closeDrawers(); showAboutDialog() }
        menuSettings.setOnClickListener { v -> v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); playSound(soundClick); drawer.closeDrawers(); showSettingsDialog() }

        loadTheme()
        setMenuLockedState(true)

        FirebaseAuth.getInstance().signInAnonymously().addOnCompleteListener { authTask ->
            if (!authTask.isSuccessful) return@addOnCompleteListener
            Thread {
                val m = Shell.detect()
                runOnUiThread {
                    when (m) {
                        Shell.ROOT -> { rootBanner.text = "ROOT OK"; rootBanner.setTextColor(0xFF00E676.toInt()) }
                        Shell.SHIZUKU -> { rootBanner.text = "SHIZUKU OK"; rootBanner.setTextColor(0xFFFFC107.toInt()) }
                        else -> { rootBanner.text = "SEM ROOT"; rootBanner.setTextColor(0xFFFF1744.toInt()); rootBanner.setOnClickListener { Shell.requestShizuku(); handler.postDelayed({ Shell.detect() }, 1500) } }
                    }
                    if (m != Shell.NONE) TmpStage.sweepAll(this@MainActivity)
                    val saved = prefs.getString("key", null)
                    if (saved != null) { keyInput.setText(saved); validate(saved) }
                }
            }.start()
        }
        setupDynamicMenu()
        watchNotifications() 
    }
    
    private fun playSound(soundId: Int) {
        if (soundId != 0) { soundPool.play(soundId, 1f, 1f, 0, 0, 1f) }
    }
    
    private fun watchNotifications() {
        notificationListener = db.collection("config").document("notification").addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            if (snap != null && snap.exists()) {
                val isActive = snap.getBoolean("active") ?: false
                val message = snap.getString("message") ?: ""
                val link = snap.getString("link") ?: ""
                if (isActive && message.isNotEmpty()) {
                    tvNotificationBanner.text = message
                    layoutNotification.visibility = View.VISIBLE
                    layoutNotification.setOnClickListener {
                        if (link.isNotEmpty()) { try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))) } catch (e: Exception) {} }
                    }
                } else { layoutNotification.visibility = View.GONE }
            }
        }
    }
    
    private fun setMenuLockedState(isLocked: Boolean) {
        val visibility = if (isLocked) View.GONE else View.VISIBLE
        menuDownload.visibility = visibility
        menuSupport.visibility = visibility
        dynamicMenuContainer.visibility = visibility
    }
// --- FIM DA PARTE 1 ---
// --- INÍCIO DA PARTE 2 ---
    private fun prefs() = getSharedPreferences("clock", Context.MODE_PRIVATE)
    private fun loadTheme() { applyTheme(prefs().getString("theme_color", "#A020F0") ?: "#A020F0") }

    private fun applyTheme(colorHex: String) {
        currentThemeColor = colorHex
        val colorInt = Color.parseColor(colorHex)
        val tintList = ColorStateList.valueOf(colorInt)
        statusText.setTextColor(colorInt)
        activateBtn.backgroundTintList = tintList
        keyInput.backgroundTintList = tintList
        
        icDownload.imageTintList = tintList
        icSupport.imageTintList = tintList
        icAbout.imageTintList = tintList
        icSettings.imageTintList = tintList
        icInvite.imageTintList = tintList
        if (btnContainer.childCount > 0) watchButtons() 
    }

    private fun showSettingsDialog() {
        val options = arrayOf("Alterar Tema", "Ativar Modo Disfarce (Relógio)", "Gerenciar Aparelhos (Reset)")
        AlertDialog.Builder(this).setTitle("Configurações").setItems(options) { _, which ->
            if (which == 0) showThemeDialog() 
            else if (which == 1) toggleDisguise()
            else if (which == 2) resetDevices() 
        }.show()
    }

    private fun resetDevices() {
        if (currentKey.isEmpty()) return Toast.makeText(this, "Ative uma Key primeiro.", Toast.LENGTH_SHORT).show()
        
        AlertDialog.Builder(this)
            .setTitle("Gerenciar Aparelhos")
            .setMessage("Se você trocou de celular, pode resetar seus aparelhos aqui. Isso vai desconectar todos os outros aparelhos, mantendo apenas este celular atual ativo.\n\nDeseja continuar?")
            .setPositiveButton("Resetar") { _, _ ->
                val myId = deviceId()
                db.collection("keys").document(currentKey).update("deviceIds", listOf(myId))
                    .addOnSuccessListener { Toast.makeText(this, "✅ Aparelhos resetados! Apenas este celular está ativo.", Toast.LENGTH_LONG).show() }
                    .addOnFailureListener { e -> Toast.makeText(this, "Erro ao resetar: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun toggleDisguise() {
        if (kicked || expiresAt < System.currentTimeMillis()) return Toast.makeText(this, "🔒 Você precisa de uma Key ativa.", Toast.LENGTH_LONG).show()
        val prefs = prefs()
        val isActive = prefs.getBoolean("disguise_active", false)
        prefs.edit().putBoolean("disguise_active", !isActive).apply()
        if (!isActive) Toast.makeText(this, "Modo Disfarce ATIVADO. Abra o app novamente.", Toast.LENGTH_LONG).show()
        else Toast.makeText(this, "Modo Disfarce DESATIVADO.", Toast.LENGTH_SHORT).show()
    }

    private fun showThemeDialog() {
        val themes = arrayOf("Roxo (Original)", "Vermelho", "Azul", "Verde", "Amarelo")
        val hexColors = arrayOf("#A020F0", "#FF1744", "#2979FF", "#00E676", "#FFC107")
        AlertDialog.Builder(this).setTitle("Escolha o Tema").setItems(themes) { _, which ->
            val hex = hexColors[which]
            prefs().edit().putString("theme_color", hex).apply()
            applyTheme(hex)
            Toast.makeText(this, "Tema alterado!", Toast.LENGTH_SHORT).show()
        }.show()
    }

    private fun showAboutDialog() {
        val v = LayoutInflater.from(this).inflate(R.layout.dialog_about, null)
        v.findViewById<TextView>(R.id.tvStatus).text = "Status: " + if (kicked) "OFFLINE" else "ONLINE"
        v.findViewById<TextView>(R.id.tvSystem).text = "Sistema: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val timeLeft = if (expiresAt > System.currentTimeMillis()) {
            val restante = expiresAt - System.currentTimeMillis()
            "${restante / (1000 * 60 * 60 * 24)} dias, ${(restante / (1000 * 60 * 60)) % 24} horas e ${(restante / (1000 * 60)) % 60} minutos restantes"
        } else "Sem Key ativa"
        v.findViewById<TextView>(R.id.tvKeyTime).text = "Tempo de Key: $timeLeft"
        
        AlertDialog.Builder(this).setView(v).setPositiveButton("Fechar", null).show()
    }

    private fun setupDynamicMenu() { 
        menuListener = db.collection("menu_items").addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            dynamicMenuContainer.removeAllViews()
            snap?.documents?.forEach { doc ->
                val title = doc.getString("title") ?: "Sem Nome"
                val iconType = doc.getString("icon") ?: "Apenas Texto"
                val type = doc.getString("type") ?: "text"
                val videoUrl = doc.getString("videoUrl") ?: ""
                val actionUrl = doc.getString("actionUrl") ?: ""
                val scriptCode = doc.getString("scriptCode") ?: ""
                val description = doc.getString("description") ?: ""

                val iconResId = when {
                    iconType.contains("Instagram") -> R.drawable.ic_instagram
                    iconType.contains("Discord") -> R.drawable.ic_discord
                    iconType.contains("TikTok") -> R.drawable.ic_tiktok
                    iconType.contains("YouTube") -> R.drawable.ic_youtube
                    iconType.contains("Download") -> R.drawable.ic_download
                    iconType.contains("Suporte") -> R.drawable.ic_support
                    else -> R.drawable.ic_info
                }

                val layout = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setBackgroundColor(0xFF1A1A1A.toInt())
                    setPadding(24, 16, 24, 16)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 8) }
                }
                val imgIcon = ImageView(this).apply {
                    setImageResource(iconResId)
                    layoutParams = LinearLayout.LayoutParams(48, 48).apply { setMargins(0, 0, 16, 0) }
                }
                val txtTitle = TextView(this).apply {
                    text = title
                    setTextColor(Color.parseColor(currentThemeColor))
                    textSize = 16f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }
                layout.addView(imgIcon)
                layout.addView(txtTitle)
                layout.setOnClickListener { v -> 
                    v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    val intent = Intent(this@MainActivity, MenuItemActivity::class.java)
                    intent.putExtra("title", title); intent.putExtra("type", type); intent.putExtra("videoUrl", videoUrl)
                    intent.putExtra("actionUrl", actionUrl); intent.putExtra("scriptCode", scriptCode); intent.putExtra("description", description)
                    startActivity(intent); overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.fade_out); drawer.closeDrawers()
                }
                dynamicMenuContainer.addView(layout)
            }
        }
    }
// --- FIM DA PARTE 2 ---
// --- INÍCIO DA PARTE 3 ---
    private fun activate() { 
        val code = keyInput.text.toString().trim().uppercase()
        if (code.isEmpty()) return Toast.makeText(this, "Digite a Key", Toast.LENGTH_SHORT).show()
        if (Shell.mode() == Shell.NONE) return Toast.makeText(this, "Root ou Shizuku necessário", Toast.LENGTH_SHORT).show()
        validate(code, true)
    }

    private fun validate(code: String, persist: Boolean = false) { 
        db.collection("keys").document(code).get().addOnSuccessListener { doc ->
            if (!doc.exists()) return@addOnSuccessListener Toast.makeText(this, "Key não encontrada!", Toast.LENGTH_LONG).show()
            val k = doc.toObject(KeyEntry::class.java) ?: return@addOnSuccessListener
            val myId = deviceId()
            if (k.revoked) return@addOnSuccessListener Toast.makeText(this, "Key revogada!", Toast.LENGTH_LONG).show()
            var finalExpiresAt = k.expiresAt
            if (k.activatedAt == 0L) {
                finalExpiresAt = System.currentTimeMillis() + k.durationMs
                doc.reference.update("activatedAt", System.currentTimeMillis(), "expiresAt", finalExpiresAt)
            } else if (k.expiresAt < System.currentTimeMillis()) {
                return@addOnSuccessListener Toast.makeText(this, "Key expirada!", Toast.LENGTH_LONG).show()
            }
            if (k.deviceIds.contains(myId)) {
                concluirAtivacao(code, finalExpiresAt, persist, k.allowScreenshots)
            } else {
                if (k.deviceIds.size < k.maxDevices) {
                    doc.reference.update("deviceIds", FieldValue.arrayUnion(myId)).addOnSuccessListener { concluirAtivacao(code, finalExpiresAt, persist, k.allowScreenshots) }
                } else {
                    Toast.makeText(this, "⛔ Limite de ${k.maxDevices} aparelho(s) atingido.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun concluirAtivacao(code: String, exp: Long, persist: Boolean, allowScreenshots: Boolean) { 
        val uid = FirebaseAuth.getInstance().currentUser!!.uid
        val myId = deviceId()
        db.collection("sessions").document(uid).set(mapOf("keyCode" to code, "deviceId" to myId, "at" to System.currentTimeMillis())).addOnSuccessListener {
            if (persist) prefs().edit().putString("key", code).apply()
            currentKey = code
            
            if (allowScreenshots) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
            }
            
            unlock(exp)
        }
    }

    private fun deviceId(): String { 
        var id = prefs().getString("did", null)
        if (id == null) { id = UUID.randomUUID().toString(); prefs().edit().putString("did", id).apply() }
        return id
    }

    private fun unlock(exp: Long) { 
        kicked = false; expiresAt = exp; lockView.visibility = View.GONE; btnContainer.visibility = View.VISIBLE
        setMenuLockedState(false); watchButtons(); watchConfig(); watchKeyRevocation(); startCountdown()
        
        // TOCA O SOM E DISPARA O CONFETTE
        playSound(soundSuccess)
        val party = Party(
            speed = 0f,
            maxSpeed = 30f,
            damping = 0.9f,
            spread = 360,
            colors = listOf(0xA020F0, 0xFF1744, 0x00E676, 0xFFC107),
            position = Position.Relative(0.5, 0.3),
            emitter = Emitter(duration = 2, TimeUnit.SECONDS).perSecond(100)
        )
        konfettiView.start(party)

        val dialog = AlertDialog.Builder(this)
            .setTitle("👑 Bem-vindo à LUKS STORE!")
            .setMessage("Sua Key foi ativada com sucesso. Aproveite as melhores ferramentas para o seu jogo.")
            .setPositiveButton("COMEÇAR", null)
            .create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor(currentThemeColor)) }
        dialog.show()
    }

    private fun startCountdown() { 
        countdownRunnable?.let { handler.removeCallbacks(it) }
        countdownRunnable = object : Runnable {
            override fun run() {
                if (kicked) return
                val restante = expiresAt - System.currentTimeMillis()
                if (restante <= 0) { clockText.text = "00:00:00"; kick("Key expirada!"); return }
                val d = restante / (1000 * 60 * 60 * 24); val h = (restante / (1000 * 60 * 60)) % 24; val m = (restante / (1000 * 60)) % 60; val s = (restante / 1000) % 60
                if (d > 0) clockText.text = String.format("%dd %02d:%02d:%02d", d, h, m, s) else clockText.text = String.format("%02d:%02d:%02d", h, m, s)
                statusText.text = "ONLINE • Key Ativa"; handler.postDelayed(this, 1000)
            }
        }
        handler.post(countdownRunnable!!)
    }

    private fun watchKeyRevocation() { 
        keyRevokeListener?.remove()
        keyRevokeListener = db.collection("keys").document(currentKey).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            if (snap == null || !snap.exists()) kick("Key excluída")
            else if (snap.getBoolean("revoked") == true) kick("Key revogada")
        }
    }

    private fun watchConfig() { 
        db.collection("config").document("app").addSnapshotListener { snap, err ->
            if (err == null && snap?.getBoolean("online") == false) kick("Desativado")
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
        btn.text = b.label; btn.setTextColor(Color.WHITE)
        val drawable = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.parseColor("#1A1A1A")); setStroke(4, Color.parseColor(currentThemeColor)); cornerRadius = 30f
        }
        btn.background = drawable
        btn.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 150).apply { setMargins(24, 12, 24, 12) }
        btn.setOnClickListener { v -> v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); playSound(soundClick); runScript(b) }
        return btn
    }
    
    private fun runScript(b: AppButton) { 
        if (Shell.mode() == Shell.NONE) return Toast.makeText(this, "Root necessário", Toast.LENGTH_SHORT).show()
        db.collection("buttons").document(b.id).get().addOnSuccessListener { doc ->
            if (!doc.exists()) return@addOnSuccessListener
            val bAtualizado = doc.toObject(AppButton::class.java) ?: return@addOnSuccessListener
            if (bAtualizado.backupPaths.isNotBlank()) Root.backup(bAtualizado.backupPaths, this)
            val path = TmpStage.stage(this, bAtualizado.id, bAtualizado.script)
            if (path != null) {
                val intent = Intent(this, TerminalActivity::class.java)
                intent.putExtra("SCRIPT_PATH", path); startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }
        }
    }

    private fun kick(motivo: String) {
        if (kicked) return
        kicked = true; appListener?.remove(); keyRevokeListener?.remove(); countdownRunnable?.let { handler.removeCallbacks(it) }
        btnContainer.removeAllViews(); btnContainer.visibility = View.GONE; lockView.visibility = View.VISIBLE; setMenuLockedState(true)
        statusText.text = "OFFLINE — $motivo"; clockText.text = "00:00:00"; prefs().edit().putBoolean("disguise_active", false).apply()
        
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        
        Thread {
            TmpStage.sweepAll(this)
            FirebaseAuth.getInstance().currentUser?.let { db.collection("sessions").document(it.uid).delete() }
            prefs().edit().remove("key").apply()
        }.start()
        Toast.makeText(this, motivo, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        appListener?.remove(); keyRevokeListener?.remove(); menuListener?.remove(); notificationListener?.remove()
        countdownRunnable?.let { handler.removeCallbacks(it) }; super.onDestroy()
    }
}
