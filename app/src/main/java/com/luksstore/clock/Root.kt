package com.luksstore.clock

import android.content.Context

object Root {
    fun backup(paths: String, ctx: Context) {
        val list = paths.lines().filter { it.isNotBlank() }
        if (list.isEmpty()) return
        val dir = "/data/data/${ctx.packageName}/files/backup"
        Shell.out("mkdir -p $dir")
        list.forEachIndexed { i, p ->
            if (p.trim().isNotEmpty()) Shell.out("cp -a '${p.trim()}' '$dir/$i.bak' 2>/dev/null")
        }
    }

    fun restore(paths: String, ctx: Context) {
        val list = paths.lines().filter { it.isNotBlank() }
        val dir = "/data/data/${ctx.packageName}/files/backup"
        list.forEachIndexed { i, p ->
            Shell.out("test -e '$dir/$i.bak' && cp -a '$dir/$i.bak' '${p.trim()}' 2>/dev/null")
        }
    }
}
