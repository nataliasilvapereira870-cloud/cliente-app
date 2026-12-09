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
    private lateinit var dynamicMenuContainer: LinearLayout
    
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
        dynamicMenuContainer = findViewById(R.id.dynamicMenuContainer)

        findViewById<Button>(R.id.activate).setOnClickListener { activate() }
        findViewById<LinearLayout>(R.id.menuBtn).setOnClickListener { drawer.openDrawer(GravityCompat.START) }
        
        // Exemplo de botão de settings, se você tiver ele no XML
        findViewById<LinearLayout>(R.id.settingsItem).setOnClickListener { 
            drawer.closeDrawers() 
        }

        if (!Integrity.signatureOk(this)) Toast.makeText(this, "APK não assinado", Toast.LENGTH_SHORT).show()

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
        menuListener = db.collection("menu_items").addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            dynamicMenuContainer.removeAllViews()
            
            snap?.documents?.forEach { doc ->
                val title = doc.getString("title") ?: "Sem Nome"
                val type = doc.getString("type") ?: "text"
                val instruction = doc.getString("instruction") ?: ""
                val content = doc.getString("content") ?: ""

                if (instruction.isNotBlank()) {
                    val tvInst = TextView(this).apply {
                        text = instruction
                        setPadding(16, 8, 16, 8)
                        setTextColor(0xFFAAAAAA.toInt())
                        textSize = 12f
                    }
                    dynamicMenuContainer.addView(tvInst)
                }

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
                    Toast.makeText(this, "Não foi possível abrir o link.", Toast.LENGTH_SHORT).show()
                }
            }
            "script" -> {
                if (Shell.mode() == Shell.NONE) return Toast.makeText(this, "Root necessário para rodar análise.", Toast.LENGTH_SHORT).show()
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

    private fun prefs() = getSharedPreferences("clock", Context.MODE_PRIVATE)

    private fun activate() {
        val code = keyInput.text.toString().trim().uppercase()
        if (code.isEmpty()) return Toast.makeText(this, "Digite a Key", Toast.LENGTH_SHORT).show()
        if (Shell.mode() == Shell.NONE) return Toast.makeText(this, "Root ou Shizuku necessário", Toast.LENGTH_SHORT).show()
        validate(code, true)
    }

    private fun validate(code: String, persist: Boolean = false) {
        db.collection("keys").document(code).get().addOnSuccessListener { doc ->
            if (!doc.exists()) return@addOnSuccessListener Toast.makeText(this, "Key não encontrada", Toast.LENGTH_SHORT).show()
            
            val k = doc.toObject(KeyEntry::class.java) ?: return@addOnSuccessListener
            val myId = deviceId()

            if (k.revoked) return@addOnSuccessListener Toast.makeText(this, "Key revogada", Toast.LENGTH_SHORT).show()
            
            var finalExpiresAt = k.expiresAt
            if (k.activatedAt == 0L) {
                finalExpiresAt = System.currentTimeMillis() + k.durationMs
                doc.reference.update("activatedAt", System.currentTimeMillis(), "expiresAt", finalExpiresAt)
            } else if (k.expiresAt < System.currentTimeMillis()) {
                return@addOnSuccessListener Toast.makeText(this, "Key expirada!", Toast.LENGTH_SHORT).show()
            }

            if (k.deviceIds.contains(myId)) {
                concluirAtivacao(code, finalExpiresAt, persist)
            } else {
                if (k.deviceIds.size < k.maxDevices) {
                    doc.reference.update("deviceIds", FieldValue.arrayUnion(myId))
                        .addOnSuccessListener { concluirAtivacao(code, finalExpiresAt, persist) }
                } else {
                    Toast.makeText(this, "⛔ Limite de ${k.maxDevices} aparelho(s) atingido.", Toast.LENGTH_SHORT).show()
                }
            }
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
        btn.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(b.color))
        btn.setTextColor(0xFF000000.toInt())
        btn.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(24, 12, 24, 12) }
        
        btn.setOnClickListener { runScript(b) }
        return btn
    }
    
    private fun runScript(b: AppButton) {
        if (Shell.mode() == Shell.NONE) return Toast.makeText(this, "Root ou Shizuku necessário", Toast.LENGTH_SHORT).show()
        
        // A CORREÇÃO DO CACHE AQUI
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
