package com.luksstore.clock

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.BufferedReader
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

        val cmd = "cd /data/local/tmp && sh './$scriptName'"
        process = Shell.exec(cmd)
        writer = OutputStreamWriter(process?.outputStream)

        // Ler a saída do terminal em tempo real
        Thread {
            try {
                val readerOut = BufferedReader(InputStreamReader(process?.inputStream))
                var line: String?
                while (readerOut.readLine().also { line = it } != null) {
                    runOnUiThread {
                        tvOutput.append(line + "\n")
                        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
                    }
                }
                // Ler os erros também
                val readerErr = BufferedReader(InputStreamReader(process?.errorStream))
                while (readerErr.readLine().also { line = it } != null) {
                    runOnUiThread {
                        tvOutput.append("[ERRO] " + line + "\n")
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
