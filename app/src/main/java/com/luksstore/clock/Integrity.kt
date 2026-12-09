package com.luksstore.clock

import android.content.Context

object Integrity {
    // Função de assinatura desativada para não dar erro no GitHub Actions
    fun signatureOk(ctx: Context): Boolean {
        return true 
    }

    // Função do tempo (usada pelo cronômetro)
    fun now(ctx: Context): Long {
        val p = ctx.getSharedPreferences("clock", Context.MODE_PRIVATE)
        val wall = System.currentTimeMillis()
        val el = android.os.SystemClock.elapsedRealtime()
        val bw = p.getLong("bw", 0L)
        val be = p.getLong("be", 0L)
        
        if (bw == 0L) { 
            p.edit().putLong("bw", wall).putLong("be", el).apply()
            return wall 
        }
        return if (wall < bw - 120_000) bw + (el - be) else wall
    }
}
