package com.luksstore.clock

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.security.MessageDigest

object Integrity {
    
    // Verifica se o app está seguro para rodar
    fun isSecure(ctx: Context): Boolean {
        if (isEmulator()) return false
        if (isDebuggerConnected()) return false
        if (isHooked()) return false
        if (isXposedInstalled(ctx)) return false
        return true
    }

    // 1. Bloqueia Emuladores
    private fun isEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
    }

    // 2. Bloqueia Debugger (Alguém tentando ler o app em tempo real)
    private fun isDebuggerConnected(): Boolean {
        return Debug.isDebuggerConnected() || Debug.waitingForDebugger()
    }

    // 3. Bloqueia Frida e Substrate (Ferramentas de Hack)
    private fun isHooked(): Boolean {
        try {
            val maps = File("/proc/self/maps").readText()
            if (maps.contains("frida") || maps.contains("substrate") || maps.contains("libhook")) {
                return true
            }
        } catch (_: Exception) {}
        
        // Verifica se a porta padrão do Frida está aberta
        try {
            val socket = java.net.Socket("127.0.0.1", 27042)
            socket.close()
            return true // Se conectou, o Frida está rodando
        } catch (_: Exception) {}
        
        return false
    }

    // 4. Bloqueia Xposed Framework
    private fun isXposedInstalled(ctx: Context): Boolean {
        val packages = listOf("de.robv.android.xposed.installer", "com.saurik.substrate")
        for (pkg in packages) {
            try {
                ctx.packageManager.getPackageInfo(pkg, 0)
                return true
            } catch (_: PackageManager.NameNotFoundException) {}
        }
        return false
    }

    // Função de tempo mantida
    fun now(ctx: Context): Long {
        val p = ctx.getSharedPreferences("clock", Context.MODE_PRIVATE)
        val wall = System.currentTimeMillis()
        val el = android.os.SystemClock.elapsedRealtime()
        val bw = p.getLong("bw", 0L)
        val be = p.getLong("be", 0L)
        if (bw == 0L) { p.edit().putLong("bw", wall).putLong("be", el).apply(); return wall }
        return if (wall < bw - 120_000) bw + (el - be) else wall
    }
}
