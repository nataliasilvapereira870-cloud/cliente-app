package com.luksstore.clock

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Window
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.*

class InviteActivity : AppCompatActivity() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private lateinit var tvMyInviteCode: TextView
    private lateinit var etFriendCode: EditText
    private lateinit var rewardsContainer: LinearLayout
    private var rewardsListener: ListenerRegistration? = null
    private lateinit var myDeviceId: String
    private lateinit var inviteCode: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_invite)

        tvMyInviteCode = findViewById(R.id.tvMyInviteCode)
        etFriendCode = findViewById(R.id.etFriendCode)
        rewardsContainer = findViewById(R.id.rewardsContainer)

        // BOTÃO DE SAIR (SETINHA NO TOPO)
        findViewById<ImageButton>(R.id.btnExitInvite).setOnClickListener { finish() }

        myDeviceId = getSharedPreferences("clock", Context.MODE_PRIVATE).getString("did", "") ?: ""
        inviteCode = "LUKS-" + myDeviceId.take(4).uppercase() + "-" + myDeviceId.takeLast(4).uppercase()
        tvMyInviteCode.text = inviteCode

        // BOTÃO DO DISCORD
        findViewById<Button>(R.id.btnDiscordInvite).setOnClickListener {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.gg/am8eZ7BCpa"))) } catch (e: Exception) {}
        }

        // BOTÃO COMPARTILHAR
        findViewById<Button>(R.id.btnShareCode).setOnClickListener { showShareDialog() }

        // BOTÃO RESGATAR CÓDIGO
        findViewById<Button>(R.id.btnRedeemCode).setOnClickListener {
            val friendCode = etFriendCode.text.toString().trim().uppercase()
            if (friendCode.isEmpty()) return@setOnClickListener Toast.makeText(this, "Cole o código do amigo.", Toast.LENGTH_SHORT).show()
            if (friendCode == inviteCode) return@setOnClickListener Toast.makeText(this, "Você não pode usar seu próprio código.", Toast.LENGTH_SHORT).show()
            redeemInvite(friendCode)
        }

        loadMyRewards()
    }

    private fun showShareDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_share)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Puxa o texto do Firebase (se não existir, usa o padrão)
        db.collection("config").document("texts").get().addOnSuccessListener { doc ->
            val customText = doc.getString("share_text") ?: "Oi! 😊 Tô usando a LUKS STORE e você pode resgatar meu código de convite: {CODE}. É só colocar na área de convites do app e comprar sua Key!"
            val msg = customText.replace("{CODE}", inviteCode)
            
            dialog.findViewById<ImageButton>(R.id.btnShareWhats).setOnClickListener { shareTo("com.whatsapp", msg); dialog.dismiss() }
            dialog.findViewById<ImageButton>(R.id.btnShareInsta).setOnClickListener { shareTo("com.instagram.android", msg); dialog.dismiss() }
            dialog.findViewById<ImageButton>(R.id.btnShareDiscord).setOnClickListener { shareTo("com.discord", msg); dialog.dismiss() }
            dialog.findViewById<ImageButton>(R.id.btnShareTiktok).setOnClickListener { shareTo("com.zhiliaoapp.musically", msg); dialog.dismiss() }
            dialog.findViewById<Button>(R.id.btnCopyLink).setOnClickListener { 
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Convite", msg))
                Toast.makeText(this, "Copiado!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            dialog.show()
        }
    }

    private fun shareTo(packageName: String, message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage(packageName)
        }
        try { startActivity(intent) } 
        catch (e: Exception) { 
            val fallback = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message) }
            startActivity(Intent.createChooser(fallback, "Compartilhar via"))
        }
    }

    private fun redeemInvite(friendCode: String) {
        // 1. VALIDAÇÃO RIGOROSA DO FORMATO: LUKS-XXXX-XXXX
        if (!friendCode.matches(Regex("^LUKS-[A-Z0-9]{4}-[A-Z0-9]{4}$"))) {
            return Toast.makeText(this, "❌ Código inválido! O formato correto é LUKS-XXXX-XXXX.", Toast.LENGTH_LONG).show()
        }

        val prefs = getSharedPreferences("clock", Context.MODE_PRIVATE)
        val currentKeyCode = prefs.getString("key", null)
        if (currentKeyCode == null) return Toast.makeText(this, "Ative uma Key comprada para resgatar.", Toast.LENGTH_LONG).show()

        val btnRedeem = findViewById<Button>(R.id.btnRedeemCode)
        btnRedeem.isEnabled = false; btnRedeem.text = "Verificando..."

        // 2. VERIFICA SE O CÓDIGO DO AMIGO REALMENTE EXISTE NO BANCO
        val targetDeviceIdPrefix = friendCode.replace("LUKS-", "").replace("-", "").lowercase()
        
        db.collection("keys").whereArrayContains("deviceIds", targetDeviceIdPrefix).get().addOnSuccessListener { querySnap ->
            if (querySnap.isEmpty) {
                Toast.makeText(this, "❌ Código de convite não encontrado. Peça ao seu amigo para copiar o código novamente.", Toast.LENGTH_LONG).show()
                btnRedeem.isEnabled = true; btnRedeem.text = "RESGATAR CÓDIGO"; return@addOnSuccessListener
            }

            // 3. VERIFICA SE A KEY DE QUEM ESTÁ RESGATANDO É VÁLIDA (PAGA E NÃO USADA)
            db.collection("keys").document(currentKeyCode).get().addOnSuccessListener { doc ->
                val k = doc.toObject(KeyEntry::class.java)
                if (k != null && k.isBonusKey) {
                    Toast.makeText(this, "❌ Keys grátis não podem gerar convites.", Toast.LENGTH_LONG).show()
                    btnRedeem.isEnabled = true; btnRedeem.text = "RESGATAR CÓDIGO"; return@addOnSuccessListener
                }
                if (k != null && k.usedForInvite) {
                    Toast.makeText(this, "❌ Esta Key já usou um convite.", Toast.LENGTH_LONG).show()
                    btnRedeem.isEnabled = true; btnRedeem.text = "RESGATAR CÓDIGO"; return@addOnSuccessListener
                }

                // 4. CRIA A KEY BÔNUS PARA O AMIGO
                doc.reference.update("usedForInvite", true).addOnSuccessListener {
                    val newCode = "LUKS-BONUS-" + UUID.randomUUID().toString().take(4).uppercase()
                    val freeKey = KeyEntry(
                        code = newCode, durationMs = 86400000L, createdAt = System.currentTimeMillis(),
                        deviceIds = listOf(targetDeviceIdPrefix), maxDevices = 1, isBonusKey = true 
                    )
                    db.collection("keys").document(newCode).set(freeKey).addOnSuccessListener {
                        Toast.makeText(this, "✅ Convite resgatado! Seu amigo ganhou 1 dia grátis.", Toast.LENGTH_LONG).show()
                        etFriendCode.setText(""); btnRedeem.isEnabled = true; btnRedeem.text = "RESGATAR CÓDIGO"
                    }.addOnFailureListener {
                        Toast.makeText(this, "Erro: ${it.message}", Toast.LENGTH_SHORT).show()
                        btnRedeem.isEnabled = true; btnRedeem.text = "RESGATAR CÓDIGO"
                    }
                }
            }
        }.addOnFailureListener {
            Toast.makeText(this, "Erro ao verificar código: ${it.message}", Toast.LENGTH_SHORT).show()
            btnRedeem.isEnabled = true; btnRedeem.text = "RESGATAR CÓDIGO"
        }
    }

    private fun loadMyRewards() {
        rewardsListener = db.collection("keys").whereArrayContains("deviceIds", myDeviceId).addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                rewardsContainer.removeAllViews()
                var hasReward = false
                snap?.documents?.forEach { doc ->
                    val k = doc.toObject(KeyEntry::class.java) ?: return@forEach
                    if (k.activatedAt == 0L && k.code.startsWith("LUKS-BONUS")) {
                        hasReward = true
                        val tv = TextView(this).apply {
                            text = "🎁 ${k.code}\n1 Dia Grátis (Toque para copiar)"
                            setTextColor(Color.parseColor("#00E676")); setPadding(24, 24, 24, 24); setBackgroundColor(Color.parseColor("#1A1A1A"))
                            setOnClickListener {
                                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Recompensa", k.code))
                                Toast.makeText(this@InviteActivity, "Copiado! Vá para a tela inicial e ative.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                        params.setMargins(0, 0, 0, 16); tv.layoutParams = params; rewardsContainer.addView(tv)
                    }
                }
                if (!hasReward) {
                    val tv = TextView(this).apply { text = "Nenhuma recompensa ainda."; setTextColor(Color.parseColor("#666666")) }
                    rewardsContainer.addView(tv)
                }
            }
    }
    override fun onDestroy() { rewardsListener?.remove(); super.onDestroy() }
}
