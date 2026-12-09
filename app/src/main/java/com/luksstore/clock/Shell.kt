package com.luksstore.clock

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.Collections

object Shell {
    const val NONE = 0
    const val ROOT = 1
    const val SHIZUKU = 2
    @Volatile private var mode = NONE
    private val running = Collections.synchronizedMap(HashMap<String, Process>())

    fun mode(): Int = mode
    fun detect(): Int {
        mode = NONE
        val rooted = try {
            val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val s = p.inputStream.bufferedReader().readText(); p.waitFor(); s.contains("uid=0")
        } catch (e: Exception) { false }
        if (rooted) { mode = ROOT; return mode }
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) mode = SHIZUKU
        } catch (_: Throwable) { }
        return mode
    }
    fun requestShizuku() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) Shizuku.requestPermission(1001)
        } catch (_: Throwable) { }
    }
    private fun shizukuProcess(cmd: Array<String>): Process {
        val method = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
        method.isAccessible = true
        return method.invoke(null, cmd, null, null) as Process
    }
    
    fun exec(cmd: String): Process = if (mode == ROOT) Runtime.getRuntime().exec(arrayOf("su", "-c", cmd)) else shizukuProcess(arrayOf("sh", "-c", cmd))
    
    // O VERDADEIRO GOD MODE (Cascata de tentativas sem erro de compilação)
    fun execGodMode(cmd: String): Process = if (mode == ROOT) {
        // Precisamos escapar as aspas duplas do comando para não quebrar a string do Shell
        val c = cmd.replace("\"", "\\\"")
        
        // O comando abaixo testa todas as formas de root:
        // 1. KernelSU (-M)
        // 2. Magisk (-mm)
        // 3. Zygote64 (O pulo do gato do MT Manager para Android 10+)
        // 4. PID 1 (Padrão)
        // 5. Root normal (-c)
        val fullCmd = "setenforce 0 2>/dev/null; " +
            "(su -M -c \"$c\" 2>/dev/null) || " +
            "(su -mm -c \"$c\" 2>/dev/null) || " +
            "(su -c \"Z=\$(pidof zygote64); if [ -n \\\"\$Z\\\" ]; then nsenter -t \$Z -m -p -u -i -n -- /system/bin/sh -c \\\"$c\\\"; else nsenter -t 1 -m -p -u -i -n -- /system/bin/sh -c \\\"$c\\\"; fi\" 2>/dev/null) || " +
            "(su -c \"$c\")"
            
        Runtime.getRuntime().exec(arrayOf("su", "-c", fullCmd))
    } else { 
        shizukuProcess(arrayOf("sh", "-c", cmd)) 
    }

    fun out(cmd: String): String = try {
        val p = exec(cmd); val s = p.inputStream.bufferedReader().readText(); val e = p.errorStream.bufferedReader().readText(); p.waitFor(); (s + e).trim()
    } catch (e: Exception) { "ERRO: ${e.message}" }

    fun stream(tag: String, cmd: String, onLine: (String) -> Unit) {
        Thread {
            try {
                val p = execGodMode(cmd); running[tag] = p
                p.inputStream.bufferedReader().forEachLine { onLine(it) }
                p.errorStream.bufferedReader().forEachLine { onLine(it) }
                p.waitFor()
            } catch (e: Exception) { onLine("ERRO: ${e.message}") }
            finally { running.remove(tag) }
        }.apply { isDaemon = true }.start()
    }
}
