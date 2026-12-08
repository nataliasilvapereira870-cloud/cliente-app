package com.luksstore.clock

import android.content.Context
import java.io.File

object TmpStage {
    private const val PREFIX = "luks_script_"

    fun stage(ctx: Context, id: String, content: String): String? {
        if (Shell.mode() == Shell.NONE) return null
        
        val name = "$PREFIX${id.take(8)}.sh"
        val file = File(ctx.filesDir, name)
        
        // Limpa as quebras de linha e salva
        val cleanContent = content.replace("\r\n", "\n").replace("\r", "\n")
        file.writeText(cleanContent, Charsets.UTF_8)
        
        // Dá permissão de execução
        Shell.out("chmod 755 '${file.absolutePath}'")
        
        return file.absolutePath
    }

    fun remove(path: String) {
        Shell.out("pkill -f '${path.substringAfterLast('/')}' 2>/dev/null; rm -f '$path' 2>/dev/null")
    }

    fun sweepAll(ctx: Context) {
        val files = ctx.filesDir.listFiles { file -> file.name.startsWith(PREFIX) }
        files?.forEach { it.delete() }
    }
}
