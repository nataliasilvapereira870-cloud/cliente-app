package com.luksstore.clock

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

object Integrity {
    fun signatureOk(ctx: Context): Boolean = try {
        val pm = ctx.packageManager
        val info = if (Build.VERSION.SDK_INT >= 28)
            pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        else @Suppress("DEPRECATION") pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNATURES)
        val sigs = (if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners
                   else @Suppress("DEPRECATION") info.signatures) ?: emptyArray()
        val hex = sigs.joinToString("") { s ->
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
                .joinToString("") { "%02X".format(it) }
        }
        BuildConfig.CERT_SHA256.isNotBlank() && hex.contains(BuildConfig.CERT_SHA256)
    } catch (e: Exception) { false }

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
