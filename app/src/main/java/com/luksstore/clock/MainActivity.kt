package com.luksstore.clock

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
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
    private var appListener: ListenerRegistration? = null
    private var keyRevokeListener: ListenerRegistration? = null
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

        findViewById<Button>(R.id.activate).setOnClickListener { activate() }
        findViewById<LinearLayout>(R.id.menuBtn).setOnClickListener {
            drawer.openDrawer(GravityCompat.START)
        }
        findViewById<LinearLayout>(R.id.settingsItem).setOnClickListener {
            drawer.closeDrawers(); showStatusDialog()
        }
        findViewById<LinearLayout>(R.id.supportItem).setOnClickListener {
            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://www.instagram.com/luksstore001")))
        }

        if (!Integrity.signatureOk(this)) toast("APK não assinado pelo original")

        FirebaseAuth.getInstance().signInAnonymously().addOnCompleteListener {
            Thread {
                val m = Shell.detect()
                runOnUiThread {
                    when (m) {
                        Shell.ROOT -> {
                            rootBanner.text = "ROOT OK"
                            rootBanner.setTextColor(0xFF00E676.toInt())
                        }
                        Shell.SHIZUKU -> {
                            rootBanner.text = "SHIZUKU (sem root — ESP pode falhar)"
                            rootBanner.setTextColor(0xFFFFC107.toInt())
                        }
                        else -> {
                            rootBanner.text = "SEM ROOT — toque p/ Shizuku"
                            rootBanner.setTextColor(0xFFFF1744.toInt())
                            rootBanner.setOnClickListener {
                                Shell.requestShizuku()
                                handler.postDelayed({ Shell.detect() }, 1500)
                            }
                        }
                    }
                    if (m != Shell.NONE) TmpStage.sweepAll(this@MainActivity)
                    val saved = prefs().getString("key", null)
                    if (saved != null) { keyInput.setText(saved); validate(saved) }
                }
            }.start()
        }
    }

    private fun prefs() = getSharedPreferences("clock", Context.MODE_PRIVATE)

    private fun activate() {
        val code = keyInput.text.toString().trim().uppercase()
        if (code.isEmpty()) return toast("Digite a Key")
        if (Shell.mode() == Shell.NONE) return toast("Root ou Shizuku necessário")
        validate(code, true)
    }

    private fun validate(code: String, persist: Boolean = false) {
        db.collection("keys").document(code).get().addOnSuccessListener { doc ->
            if (!doc.exists()) return@addOnSuccessListener toast("Key inválida")
            val revoked = doc.getBoolean("revoked") ?: false
            val exp = doc.getLong("expiresAt") ?: 0L
            val dev = doc.getString("deviceId") ?: ""
            val myId = deviceId()
            
            if (revoked) return@addOnSuccessListener toast("Key revogada")
            if (exp < System.currentTimeMillis()) return@addOnSuccessListener toast("Key expirada")
            
            // AQUI É O BLOQUEIO DE 1 DISPOSITIVO
            if (dev.isNotEmpty() && dev != myId) {
                return@addOnSuccessListener toast("⛔ Acesso Negado: Esta Key já está vinculada a outro dispositivo.")
            }

            val bind = if (dev.isEmpty())
                db.collection("keys").document(code).update("deviceId", myId, "active", true)
            else com.google.android.gms.tasks.Tasks.forResult<Void>(null)

            bind.addOnSuccessListener {
                val uid = FirebaseAuth.getInstance().currentUser!!.uid
                db.collection("sessions").document(uid)
                    .set(mapOf("keyCode" to code, "deviceId" to myId, "at" to System.currentTimeMillis()))
                    .addOnSuccessListener {
                        if (persist) prefs().edit().putString("key", code).apply()
                        currentKey = code
                        unlock(exp)
                    }.addOnFailureListener { e ->
                        toast("Erro ao criar sessão: ${e.message}")
                    }
            }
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

    // NOVO CRONÔMETRO REGRESSIVO
    private fun startCountdown() {
        countdownRunnable?.let { handler.removeCallbacks(it) }
        countdownRunnable = object : Runnable {
            override fun run() {
                if (kicked) return
                val agora = Integrity.now(this@MainActivity)
                val restante = expiresAt - agora
                
                if (restante <= 0) {
                    clockText.text = "00:00:00"
                    kick("Key expirada! Tempo esgotado.")
                    return
                }

                val h = (restante / (1000 * 60 * 60)) % 24
                val m = (restante / (1000 * 60)) % 60
                val s = (restante / 1000) % 60
                
                clockText.text = String.format("%02d:%02d:%02d", h, m, s)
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
            if (snap == null || !snap.exists()) {
                kick("Key excluída pelo vendedor")
            } else {
                val revoked = snap.getBoolean("revoked") ?: false
                if (revoked) kick("Key revogada pelo vendedor")
            }
        }
    }

    private fun watchConfig() {
        db.collection("config").document("app").addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            if (snap?.getBoolean("online") == false) kick("Desativado pelo vendedor")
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
        btn.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor(b.color))
        btn.setTextColor(0xFF000000.toInt())
        btn.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(24, 12, 24, 12) }
        btn.setOnClickListener { askInput(b) }
        return btn
    }

    private fun askInput(b: AppButton) {
        val input = EditText(this).apply { hint = "argumento (opcional)" }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0)
            addView(TextView(this@MainActivity).apply { text = "Executar ${b.label}" })
            addView(input)
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(b.label).setView(box)
            .setPositiveButton("EXECUTAR") { _, _ -> runScript(b, input.text.toString()) }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun runScript(b: AppButton, arg: String) {
        if (Shell.mode() == Shell.NONE) return toast("Sem root/Shizuku")
        if (b.backupPaths.isNotBlank()) Root.backup(b.backupPaths, this)
        
        val path = TmpStage.stage(this, b.id, b.script)
        if (path == null) return toast("Falha ao copiar p/ /data/local/tmp")
        
        val name = path.substringAfterLast('/')
        val argEsc = if (arg.isBlank()) "" else "'${arg.replace("'", "'\\''")}'"
        
        // Abre o Terminal Interativo
        val intent = android.content.Intent(this, TerminalActivity::class.java)
        intent.putExtra("SCRIPT_NAME", name)
        intent.putExtra("SCRIPT_ARG", argEsc)
        startActivity(intent)
    }

    private fun kick(motivo: String) {
        if (kicked) return
        kicked = true
        appListener?.remove()
        keyRevokeListener?.remove()
        countdownRunnable?.let { handler.removeCallbacks(it) }
        btnContainer.removeAllViews()
        btnContainer.visibility = View.GONE
        lockView.visibility = View.VISIBLE
        clockText.text = "00:00:00"
        statusText.text = "OFFLINE — $motivo"
        Thread {
            TmpStage.sweepAll(this)
            db.collection("buttons").get().addOnSuccessListener { snap ->
                snap.documents.forEach { d ->
                    d.toObject(AppButton::class.java)?.let {
                        if (it.backupPaths.isNotBlank()) Root.restore(it.backupPaths, this)
                    }
                }
            }
            FirebaseAuth.getInstance().currentUser?.let {
                db.collection("sessions").document(it.uid).delete()
            }
            prefs().edit().remove("key").apply()
        }.start()
        toast(motivo)
    }

    private fun showStatusDialog() {
        val v = layoutInflater.inflate(R.layout.dialog_settings, null)
        v.findViewById<TextView>(R.id.creator).text = "Criador: LUKS STORE 👑"
        v.findViewById<TextView>(R.id.keyShown).text = "Key: ${currentKey.ifEmpty { "—" }}"
        val sp = v.findViewById<Spinner>(R.id.colorSpinner)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Roxo (original)", "Verde", "Vermelho", "Azul"))
        v.findViewById<Button>(R.id.saveTheme).setOnClickListener {
            statusText.setTextColor(android.graphics.Color.parseColor(
                listOf("#A020F0", "#00E676", "#FF1744", "#2979FF")[sp.selectedItemPosition]))
        }
        androidx.appcompat.app.AlertDialog.Builder(this).setView(v)
            .setPositiveButton("Fechar", null).show()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        appListener?.remove(); keyRevokeListener?.remove(); countdownRunnable?.let { handler.removeCallbacks(it) }; super.onDestroy()
    }
}
