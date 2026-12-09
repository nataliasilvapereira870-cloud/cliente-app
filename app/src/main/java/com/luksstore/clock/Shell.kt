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
    
    // O VERDADEIRO GOD MODE (Cascata de tentativas)
    fun execGodMode(cmd: String): Process = if (mode == ROOT) {
        // O comando abaixo tenta:
        // 1. KernelSU (-M)
        // 2. Magisk (-mm)
        // 3. nsenter no zygote64 (O truque do MT Manager)
        // 4. Root padrão (-c)
        val scriptWrapper = """
            #!/system/bin/sh
            setenforce 0 2>/dev/null
            (su -M -c "$cmd" 2>/dev/null) && exit 0
            (su -mm -c "$cmd" 2>/dev/null) && exit 0
            ZYGOTE=${'$'}(pidof zygote64)
            if [ -n "$ZYGOTE" ]; then
                (su -c "nsenter -t ${'$'}ZYGOTE -m -p -u -i -n -- /system/bin/sh -c '$cmd'" 2>/dev/null) && exit 0
            fi
            su -c "$cmd"
        """.trimIndent().replace("\n", "; ")
        
        // Executa o wrapper inteiro com root
        Runtime.getRuntime().exec(arrayOf("su", "-c", scriptWrapper))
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
