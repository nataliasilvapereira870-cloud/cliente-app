package com.luksstore.clock

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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

        tvTitle.text = title
        tvDesc.text = description

        if (videoUrl.isNotBlank()) {
            webView.visibility = View.VISIBLE
            val videoId = extractYouTubeId(videoUrl)
            if (videoId != null) {
                val embedUrl = "https://www.youtube.com/embed/$videoId?autoplay=1&rel=0"
                
                webView.settings.javaScriptEnabled = true
                webView.settings.mediaPlaybackRequiresUserGesture = false // PERMITE AUTOPLAY
                webView.settings.domStorageEnabled = true
                
                // ISSO FAZ O VÍDEO NÃO PAUSAR QUANDO CLICAR NA TELA
                webView.setOnTouchListener { v, event ->
                    v.parent.requestDisallowInterceptTouchEvent(true)
                    false
                }

                // CONFIGURAÇÃO DE TELA CHEIA DO VÍDEO
                webView.webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                        if (customView != null) {
                            onHideCustomView()
                            return
                        }
                        customView = view
                        customViewCallback = callback
                        fullscreenView.addView(view, FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        ))
                        fullscreenView.visibility = View.VISIBLE
                        webView.visibility = View.GONE
                    }

                    override fun onHideCustomView() {
                        fullscreenView.removeView(customView)
                        fullscreenView.visibility = View.GONE
                        webView.visibility = View.VISIBLE
                        customView = null
                        customViewCallback?.onCustomViewHidden()
                    }
                }
                
                webView.webViewClient = WebViewClient()
                webView.loadUrl(embedUrl)
            } else {
                webView.visibility = View.GONE
            }
        }

        if (actionUrl.isNotBlank() && type != "script") {
            btnAction.visibility = View.VISIBLE
            btnAction.text = if (type == "download") "BAIXAR ARQUIVO" else "ACESSAR LINK"
            btnAction.setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(actionUrl)))
                } catch (e: Exception) {
                    Toast.makeText(this, "Link inválido!", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            btnAction.visibility = View.GONE
        }

        if (scriptCode.isNotBlank()) {
            btnScript.visibility = View.VISIBLE
            btnScript.setOnClickListener {
                if (Shell.mode() == Shell.NONE) {
                    Toast.makeText(this, "Root necessário para análise.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val path = TmpStage.stage(this, UUID.randomUUID().toString().take(8), scriptCode)
                if (path != null) {
                    val intent = Intent(this, TerminalActivity::class.java)
                    intent.putExtra("SCRIPT_PATH", path)
                    startActivity(intent)
                }
            }
        } else {
            btnScript.visibility = View.GONE
        }
    }

    override fun onBackPressed() {
        if (customView != null) {
            // Se estiver em tela cheia, o botão voltar fecha o vídeo
            (findViewById<WebView>(R.id.webViewVideo).webChromeClient as WebChromeClient).onHideCustomView()
        } else {
            super.onBackPressed()
        }
    }

    private fun extractYouTubeId(url: String): String? {
        val regex = "(?<=watch\\?v=|/videos/|embed\\/|youtu.be\\/|\\/v\\/|\\/e\\/|watch\\?v%3D|watch\\?feature=player_embedded&v=|%2Fvideos%2F|embed%2F|youtu.be%2F|%2Fv%2F)[^#&?\\n]*".toRegex()
        return regex.find(url)?.value
    }
}
