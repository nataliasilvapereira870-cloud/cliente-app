package com.luksstore.clock

import android.content.Context
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class TerminalActivity : AppCompatActivity() {

    private lateinit var tvOutput: TextView
    private lateinit var etInput: EditText
    private lateinit var scrollView: ScrollView
    private var process: Process? = null
    private var writer: OutputStreamWriter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_terminal)

        tvOutput = findViewById(R.id.tvTerminalOutput)
        etInput = findViewById(R.id.etTerminalInput)
        scrollView = findViewById(R.id.scrollView)
        val btnSend = findViewById<Button>(R.id.btnEnviarInput)

        val scriptName = intent.getStringExtra("SCRIPT_NAME") ?: return

        // Abre o teclado automaticamente ao entrar
        etInput.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT)

        val cmd = "cd /data/local/tmp && sh './$scriptName'"
        process = Shell.exec(cmd)
        writer = OutputStreamWriter(process?.outputStream)

        // LÊ O TERMINAL CARACTER POR CARACTER
        Thread {
            try {
                val readerOut = InputStreamReader(process?.inputStream)
                val buffer = CharArray(1024)
                var read: Int
                
                while (readerOut.read(buffer).also { read = it } != -1) {
                    val text = String(buffer, 0, read)
                    runOnUiThread {
                        tvOutput.append(text)
                        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
                    }
                }
            } catch (_: Exception) {}
        }.start()

        Thread {
            try {
                val readerErr = InputStreamReader(process?.errorStream)
                val buffer = CharArray(1024)
                var read: Int
                while (readerErr.read(buffer).also { read = it } != -1) {
                    val text = String(buffer, 0, read)
                    runOnUiThread {
                        tvOutput.append("[ERRO] " + text)
                        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
                    }
                }
            } catch (_: Exception) {}
        }.start()

        btnSend.setOnClickListener {
            val input = etInput.text.toString()
            if (input.isNotEmpty()) {
                try {
                    writer?.write(input + "\n")
                    writer?.flush()
                    tvOutput.append("> $input\n") 
                    etInput.setText("")
                    scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
                } catch (e: Exception) {
                    tvOutput.append("Erro ao enviar: ${e.message}\n")
                }
            }
        }
    }

    override fun onDestroy() {
        process?.destroy()
        super.onDestroy()
    }
}
