package com.luksstore.clock

import android.content.Context
import java.io.File

object TmpStage {
    private const val DIR = "/data/local/tmp"
    private const val PREFIX = "luks_"
    private const val MODE = "777"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("stage", Context.MODE_PRIVATE)

    fun stage(ctx: Context, id: String, content: String): String? {
        if (Shell.mode() == Shell.NONE) return null
        val name = "$PREFIX${id.take(8)}_${System.currentTimeMillis()}.sh"
        val target = "$DIR/$name"
        val local = File(ctx.filesDir, "stg_$name")
        
        // Limpa as quebras de linha
        val cleanContent = content.replace("\r\n", "\n").replace("\r", "\n")
        local.writeText(cleanContent, Charsets.UTF_8)
        
        // Usa o root normal para copiar e dar permissão. (Isso funciona sempre).
        val r = Shell.out(
            "cp '${local.absolutePath}' '$target' && chmod $MODE '$target' && " +
            "chown 2000:2000 '$target' && restorecon '$target' 2>/dev/null; ls '$target'")
        local.delete()
        if (!r.contains(name)) return null
        val p = prefs(ctx)
        p.edit().putStringSet("paths",
            (p.getStringSet("paths", emptySet()) ?: emptySet()) + target).apply()
        return target
    }

    fun remove(path: String) {
        Shell.out("pkill -f '${path.substringAfterLast('/')}' 2>/dev/null; rm -f '$path' 2>/dev/null")
    }

    fun sweepAll(ctx: Context) {
        val p = prefs(ctx)
        (p.getStringSet("paths", emptySet()) ?: emptySet()).forEach { remove(it) }
        p.edit().putStringSet("paths", emptySet()).apply()
        Shell.out("rm -f $DIR/$PREFIX*.sh 2>/dev/null")
    }
}
