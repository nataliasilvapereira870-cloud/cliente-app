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
            val s = p.inputStream.bufferedReader().readText()
            p.waitFor()
            s.contains("uid=0")
        } catch (e: Exception) { false }
        if (rooted) { mode = ROOT; return mode }
        try {
            if (Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) mode = SHIZUKU
        } catch (_: Throwable) { }
        return mode
    }

    fun requestShizuku() {
        try {
            if (Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED)
                Shizuku.requestPermission(1001)
        } catch (_: Throwable) { }
    }

    private fun shizukuProcess(cmd: Array<String>): Process {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        return method.invoke(null, cmd, null, null) as Process
    }

    // COMANDO NORMAL
    fun exec(cmd: String): Process =
        if (mode == ROOT) {
            Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
        } else {
            shizukuProcess(arrayOf("sh", "-c", cmd))
        }

    // GOD MODE (NÍVEL 100%)
    fun execGodMode(cmd: String): Process =
        if (mode == ROOT) {
            // Tentativa 1: Magisk com Namespace Global (su -mm)
            // Tentativa 2: KernelSU forçando o namespace do PID 1 (nsenter)
            // Tentativa 3: Root comum com SELinux desativado
            val fullCmd = "setenforce 0 2>/dev/null; " +
                          "(su -mm -c \"$cmd\" 2>/dev/null) || " +
                          "(su -c \"nsenter -t 1 -m -p -u -i -n -- /system/bin/sh -c '$cmd'\" 2>/dev/null) || " +
                          "(su -c \"$cmd\")"
            
            Runtime.getRuntime().exec(arrayOf("su", "-c", fullCmd))
        } else {
            shizukuProcess(arrayOf("sh", "-c", cmd))
        }

    fun out(cmd: String): String = try {
        val p = exec(cmd)
        val s = p.inputStream.bufferedReader().readText()
        val e = p.errorStream.bufferedReader().readText()
        p.waitFor()
        (s + e).trim()
    } catch (e: Exception) { "ERRO: ${e.message}" }

    fun stream(tag: String, cmd: String, onLine: (String) -> Unit) {
        Thread {
            try {
                val p = execGodMode(cmd) 
                running[tag] = p
                p.inputStream.bufferedReader().forEachLine { onLine(it) }
                p.errorStream.bufferedReader().forEachLine { onLine(it) }
                p.waitFor()
            } catch (e: Exception) { onLine("ERRO: ${e.message}") }
            finally { running.remove(tag) }
        }.apply { isDaemon = true }.start()
    }

    fun kill(tag: String) {
        running[tag]?.let { runCatching { it.destroy() } }
        running.remove(tag)
        out("pkill -f '$tag' 2>/dev/null")
    }
}
