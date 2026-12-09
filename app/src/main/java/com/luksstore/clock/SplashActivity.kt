package com.luksstore.clock

import android.app.AlertDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File

class SplashActivity : AppCompatActivity() {
    private var downloadId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (isEmulator()) {
            AlertDialog.Builder(this)
                .setTitle("❌ Emulador Detectado")
                .setMessage("Por motivos de segurança, este aplicativo não funciona em emuladores. Use um celular real.")
                .setCancelable(false)
                .setPositiveButton("Fechar") { _, _ -> finish() }
                .show()
            return
        }

        val prefs = getSharedPreferences("clock", MODE_PRIVATE)
        val isDisguiseActive = prefs.getBoolean("disguise_active", false)
        
        if (isDisguiseActive) {
            startActivity(Intent(this, FakeClockActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
            return
        }

        setContentView(R.layout.activity_splash)
        val hasSeenWarning = prefs.getBoolean("seen_warning", false)

        if (!hasSeenWarning) {
            AlertDialog.Builder(this)
                .setTitle("⚠️ Aviso Importante")
                .setMessage("Se o Google Play Protect aparecer, clique em 'Mais detalhes' e 'Instalar mesmo assim'. O app é 100% seguro.")
                .setCancelable(false)
                .setPositiveButton("Entendi") { _, _ ->
                    prefs.edit().putBoolean("seen_warning", true).apply()
                    checkForUpdates()
                }.show()
        } else {
            checkForUpdates()
        }
    }

    private fun isEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.PRODUCT.contains("sdk_google")
                || Build.PRODUCT.contains("google_sdk")
                || Build.PRODUCT.contains("sdk")
                || Build.PRODUCT.contains("sdk_x86")
                || Build.PRODUCT.contains("vbox86p")
                || Build.PRODUCT.contains("emulator")
                || Build.PRODUCT.contains("simulator")
    }

    private fun checkForUpdates() {
        val db = FirebaseFirestore.getInstance()
        val currentVersion = "1.0"

        db.collection("config").document("update").get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                val newVersion = doc.getString("version") ?: "1.0"
                val url = doc.getString("url") ?: ""
                val force = doc.getBoolean("force") ?: false
                if (newVersion != currentVersion && url.isNotEmpty()) {
                    showUpdateDialog(newVersion, url, force)
                } else {
                    goToNextScreen()
                }
            } else {
                goToNextScreen()
            }
        }.addOnFailureListener { goToNextScreen() }
    }

    private fun showUpdateDialog(version: String, url: String, force: Boolean) {
        val builder = AlertDialog.Builder(this)
            .setTitle("🚀 Atualização Disponível!")
            .setMessage("Uma nova versão ($version) foi lançada. Baixe agora.")
            .setCancelable(!force)
        if (force) {
            builder.setPositiveButton("Baixar e Instalar") { _, _ -> startDownload(url) }
        } else {
            builder.setPositiveButton("Baixar e Instalar") { _, _ -> startDownload(url) }
            builder.setNegativeButton("Depois") { _, _ -> goToNextScreen() }
        }
        builder.show()
    }

    private fun startDownload(url: String) {
        Toast.makeText(this, "Baixando atualização...", Toast.LENGTH_LONG).show()
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Atualização LUKS").setDescription("Baixando...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, "update_luks.apk")
            .setMimeType("application/vnd.android.package-archive")
        val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        downloadId = downloadManager.enqueue(request)
        registerReceiver(onDownloadComplete, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
    }

    private val onDownloadComplete = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            if (downloadId == id) {
                val file = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "update_luks.apk")
                if (file.exists()) {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(installIntent)
                } else {
                    goToNextScreen()
                }
            }
        }
    }

    private fun goToNextScreen() {
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, 1000)
    }

    override fun onDestroy() {
        try { unregisterReceiver(onDownloadComplete) } catch (e: Exception) {}
        super.onDestroy()
    }
}
