package com.luksstore.clock

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Verifica se o cliente já viu o aviso
        val prefs = getSharedPreferences("clock", MODE_PRIVATE)
        val hasSeenWarning = prefs.getBoolean("seen_warning", false)

        if (!hasSeenWarning) {
            AlertDialog.Builder(this)
                .setTitle("⚠️ Aviso Importante")
                .setMessage("Se o Google Play Protect aparecer dizendo que este app pode ser perigoso, clique em 'Mais detalhes' e depois em 'Instalar mesmo assim'. O app é 100% seguro e blindado.")
                .setCancelable(false)
                .setPositiveButton("Entendi") { _, _ ->
                    prefs.edit().putBoolean("seen_warning", true).apply()
                    goToNextScreen()
                }
                .show()
        } else {
            goToNextScreen()
        }
    }

    private fun goToNextScreen() {
        Handler(Looper.getMainLooper()).postDelayed({
            val prefs = getSharedPreferences("clock", MODE_PRIVATE)
            val isDisguiseActive = prefs.getBoolean("disguise_active", false)
            
            if (isDisguiseActive) {
                startActivity(Intent(this, FakeClockActivity::class.java))
            } else {
                startActivity(Intent(this, MainActivity::class.java))
            }
            finish()
        }, 1500) // 1.5 segundos de tela de abertura
    }
}
