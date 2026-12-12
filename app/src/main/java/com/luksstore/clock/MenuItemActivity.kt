package com.luksstore.clock

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class MenuItemActivity : AppCompatActivity() {

    private lateinit var fullscreenView: FrameLayout
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu_item)

        val title = intent.getStringExtra("title") ?: ""
        val type = intent.getStringExtra("type") ?: ""
        val videoUrl = intent.getStringExtra("videoUrl") ?: ""
        val actionUrl = intent.getStringExtra("actionUrl") ?: ""
        val scriptCode = intent.getStringExtra("scriptCode") ?: ""
        val description = intent.getStringExtra("description") ?: ""

        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val webView = findViewById<WebView>(R.id.webViewVideo)
        val btnAction = findViewById<Button>(R.id.btnAction)
        val btnScript = findViewById<Button>(R.id.btnRunScript)
        val tvDesc = findViewById<TextView>(R.id.tvDescription)
        fullscreenView = findViewById(R.id.fullscreenView)

        tvTitle.text = title; tvDesc.text = description

        if (videoUrl.isNotBlank()) {
            webView.visibility = View.VISIBLE
            val videoId = extractYouTubeId(videoUrl)
            if (videoId != null) {
                val embedUrl = "https://www.youtube.com/embed/$videoId?rel=0"
                webView.settings.javaScriptEnabled = true; webView.settings.domStorageEnabled = true
                webView.setOnTouchListener { v, event -> v.parent.requestDisallowInterceptTouchEvent(true); false }
                webView.webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                        if (customView != null) { onHideCustomView(); return }
                        customView = view; customViewCallback = callback
                        fullscreenView.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                        fullscreenView.visibility = View.VISIBLE; webView.visibility = View.GONE
                    }
                    override fun onHideCustomView() {
                        fullscreenView.removeView(customView); fullscreenView.visibility = View.GONE
                        webView.visibility = View.VISIBLE; customView = null; customViewCallback?.onCustomViewHidden()
                    }
                }
                webView.webViewClient = WebViewClient(); webView.loadUrl(embedUrl)
            } else { webView.visibility = View.GONE }
        }

        if (actionUrl.isNotBlank() && type != "script") {
            btnAction.visibility = View.VISIBLE
            btnAction.text = if (type == "download") "BAIXAR ARQUIVO" else "ACESSAR LINK"
            btnAction.setOnClickListener { 
                if (type == "download") {
                    checkTosBeforeDownload(actionUrl)
                } else {
                    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(actionUrl))) } 
                    catch (e: Exception) { Toast.makeText(this, "Link inválido!", Toast.LENGTH_SHORT).show() }
                }
            }
        } else { btnAction.visibility = View.GONE }

        if (scriptCode.isNotBlank()) {
            btnScript.visibility = View.VISIBLE
            btnScript.setOnClickListener {
                if (Shell.mode() == Shell.NONE) return@setOnClickListener Toast.makeText(this, "Root necessário.", Toast.LENGTH_SHORT).show()
                val path = TmpStage.stage(this, UUID.randomUUID().toString().take(8), scriptCode)
                if (path != null) {
                    val intent = Intent(this, TerminalActivity::class.java)
                    intent.putExtra("SCRIPT_PATH", path); startActivity(intent)
                }
            }
        } else { btnScript.visibility = View.GONE }
    }

    private fun checkTosBeforeDownload(url: String) {
        val prefs = getSharedPreferences("clock", MODE_PRIVATE)
        if (prefs.getBoolean("tos_accepted", false)) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } 
            catch (e: Exception) { Toast.makeText(this, "Link inválido!", Toast.LENGTH_SHORT).show() }
        } else {
            val db = FirebaseFirestore.getInstance()
            db.collection("config").document("texts").get().addOnSuccessListener { doc ->
                val tosContent = doc.getString("tos_content") ?: "Ao baixar, você assume total responsabilidade pelo uso do arquivo."
                val dialogView = layoutInflater.inflate(R.layout.dialog_tos, null)
                val tvTos = dialogView.findViewById<TextView>(R.id.tvTosContent)
                val cbAccept = dialogView.findViewById<CheckBox>(R.id.cbAcceptTos)
                tvTos.text = tosContent

                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setView(dialogView)
                    .setPositiveButton("Aceitar e Baixar") { _, _ ->
                        if (cbAccept.isChecked) {
                            prefs.edit().putBoolean("tos_accepted", true).apply()
                            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } 
                            catch (e: Exception) { Toast.makeText(this, "Link inválido!", Toast.LENGTH_SHORT).show() }
                        } else {
                            Toast.makeText(this, "Você precisa marcar a caixa de aceite.", Toast.LENGTH_LONG).show()
                        }
                    }
                    .setNegativeButton("Cancelar", null).show()
            }.addOnFailureListener { Toast.makeText(this, "Erro ao carregar Termos.", Toast.LENGTH_SHORT).show() }
        }
    }

    override fun onBackPressed() {
        if (customView != null) (findViewById<WebView>(R.id.webViewVideo).webChromeClient as WebChromeClient).onHideCustomView()
        else super.onBackPressed()
    }

    private fun extractYouTubeId(url: String): String? {
        val regex = "(?<=watch\\?v=|/videos/|embed\\/|youtu.be\\/|\\/v\\/|\\/e\\/|watch\\?v%3D|watch\\?feature=player_embedded&v=|%2Fvideos%2F|embed%2F|youtu.be%2F|%2Fv%2F)[^#&?\\n]*".toRegex()
        return regex.find(url)?.value
    }
}
