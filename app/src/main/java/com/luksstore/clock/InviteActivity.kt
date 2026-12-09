package com.luksstore.clock

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // PREMIUM: PERMITE TIRAR PRINT APENAS NESTA TELA
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        
        setContentView(R.layout.activity_invite)

        tvMyInviteCode = findViewById(R.id.tvMyInviteCode)
        etFriendCode = findViewById(R.id.etFriendCode)
        rewardsContainer = findViewById(R.id.rewardsContainer)

        myDeviceId = getSharedPreferences("clock", Context.MODE_PRIVATE).getString("did", "") ?: ""
        
        val inviteCode = "LUKS-" + myDeviceId.take(4).uppercase() + "-" + myDeviceId.takeLast(4).uppercase()
        tvMyInviteCode.text = inviteCode

        findViewById<Button>(R.id.btnCopyCode).setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Código de Convite", inviteCode))
            Toast.makeText(this, "Código copiado! Envie para seu amigo.", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnRedeemCode).setOnClickListener {
            val friendCode = etFriendCode.text.toString().trim().uppercase()
            if (friendCode.isEmpty()) return@setOnClickListener Toast.makeText(this, "Cole o código do amigo.", Toast.LENGTH_SHORT).show()
            if (friendCode == inviteCode) return@setOnClickListener Toast.makeText(this, "Você não pode usar seu próprio código.", Toast.LENGTH_SHORT).show()
            
            redeemInvite(friendCode)
        }

        loadMyRewards()
    }

    private fun redeemInvite(friendCode: String) {
        val prefs = getSharedPreferences("clock", Context.MODE_PRIVATE)
        val currentKeyCode = prefs.getString("key", null)

        if (currentKeyCode == null) {
            return Toast.makeText(this, "Você precisa ativar uma Key para resgatar um convite.", Toast.LENGTH_LONG).show()
        }

        val btnRedeem = findViewById<Button>(R.id.btnRedeemCode)
        btnRedeem.isEnabled = false
        btnRedeem.text = "Verificando..."

        db.collection("keys").document(currentKeyCode).get().addOnSuccessListener { doc ->
            val k = doc.toObject(KeyEntry::class.java)
            
            // REGRA PREMIUM: KEY BÔNUS NÃO PODE GERAR CONVITE
            if (k != null && k.isBonusKey) {
                Toast.makeText(this, "❌ Keys gratuitas não podem gerar convites. Compre uma Key para indicar.", Toast.LENGTH_LONG).show()
                btnRedeem.isEnabled = true
                btnRedeem.text = "RESGATAR CÓDIGO"
                return@addOnSuccessListener
            }

            if (k != null && k.usedForInvite) {
                Toast.makeText(this, "❌ Esta Key já foi usada para resgatar um convite. Compre uma nova Key.", Toast.LENGTH_LONG).show()
                btnRedeem.isEnabled = true
                btnRedeem.text = "RESGATAR CÓDIGO"
                return@addOnSuccessListener
            }

            val targetDeviceIdPrefix = friendCode.replace("LUKS-", "").replace("-", "").lowercase()
            
            doc.reference.update("usedForInvite", true).addOnSuccessListener {
                val newCode = "LUKS-BONUS-" + UUID.randomUUID().toString().take(4).uppercase()
                
                // CRIA A KEY COMO BÔNUS (isBonusKey = true)
                val freeKey = KeyEntry(
                    code = newCode,
                    durationMs = 86400000L,
                    createdAt = System.currentTimeMillis(),
                    deviceIds = listOf(targetDeviceIdPrefix),
                    maxDevices = 1,
                    isBonusKey = true 
                )

                db.collection("keys").document(newCode).set(freeKey).addOnSuccessListener {
                    Toast.makeText(this, "✅ Convite resgatado! Seu amigo ganhou 1 dia grátis.", Toast.LENGTH_LONG).show()
                    etFriendCode.setText("")
                    btnRedeem.isEnabled = true
                    btnRedeem.text = "RESGATAR CÓDIGO"
                }.addOnFailureListener {
                    Toast.makeText(this, "Erro: ${it.message}", Toast.LENGTH_SHORT).show()
                    btnRedeem.isEnabled = true
                    btnRedeem.text = "RESGATAR CÓDIGO"
                }
            }
        }
    }

    private fun loadMyRewards() {
        rewardsListener = db.collection("keys")
            .whereArrayContains("deviceIds", myDeviceId)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                rewardsContainer.removeAllViews()
                var hasReward = false
                
                snap?.documents?.forEach { doc ->
                    val k = doc.toObject(KeyEntry::class.java) ?: return@forEach
                    if (k.activatedAt == 0L && k.code.startsWith("LUKS-BONUS")) {
                        hasReward = true
                        val tv = TextView(this).apply {
                            text = "🎁 ${k.code}\n1 Dia Grátis (Toque para copiar)"
                            setTextColor(Color.parseColor("#00E676"))
                            setPadding(24, 24, 24, 24)
                            setBackgroundColor(Color.parseColor("#1A1A1A"))
                            setOnClickListener {
                                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Recompensa", k.code))
                                Toast.makeText(this@InviteActivity, "Copiado! Vá para a tela inicial e ative.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                        params.setMargins(0, 0, 0, 16)
                        tv.layoutParams = params
                        rewardsContainer.addView(tv)
                    }
                }

                if (!hasReward) {
                    val tv = TextView(this).apply {
                        text = "Nenhuma recompensa ainda. Convide seus amigos!"
                        setTextColor(Color.parseColor("#666666"))
                    }
                    rewardsContainer.addView(tv)
                }
            }
    }

    override fun onDestroy() {
        rewardsListener?.remove()
        super.onDestroy()
    }
}
