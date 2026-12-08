package com.luksstore.clock

import android.content.Context
import java.io.File

object TmpStage {
    // Agora não usamos mais /data/local/tmp, usamos a pasta do app
    private const val PREFIX = "luks_script_"

    fun stage(ctx: Context, id: String, content: String): String? {
        if (Shell.mode() == Shell.NONE) return null
        
        val name = "$PREFIX${id.take(8)}.sh"
        val file = File(ctx.filesDir, name)
        
        // Limpa as quebras de linha
        val cleanContent = content.replace("\r\n", "\n").replace("\r", "\n")
        file.writeText(cleanContent, Charsets.UTF_8)
        
        // Dá permissão de execução (o root vai ignorar as restrições do Android)
        Shell.out("chmod 755 '${file.absolutePath}'")
        
        return file.absolutePath // Retorna o caminho completo
    }

    fun remove(path: String) {
        // Como agora fica na pasta do app, o próprio Android limpa quando o app fecha
        // Mas vamos forçar a remoção se precisar
        Shell.out("pkill -f '${path.substringAfterLast('/')}' 2>/dev/null; rm -f '$path' 2>/dev/null")
    }

    fun sweepAll(ctx: Context) {
        val files = ctx.filesDir.listFiles { file -> file.name.startsWith(PREFIX) }
        files?.forEach { it.delete() }
    }
}
