package com.luksstore.clock

import android.util.Base64

object StrObfuscator {
    // Se alguém abrir o APK, vai ver apenas o Base64, não a URL real.
    
    // Exemplo: "https://luks-store.firebaseio.com"
    private const val FB_URL = "aHR0cHM6Ly9sdWtzLXN0b3JlLmZpcmViYXNlaW8uY29t" 
    
    // Exemplo: "su -c"
    private const val SU_CMD = "c3UgLWM="

    fun getFirebaseUrl(): String {
        return String(Base64.decode(FB_URL, Base64.DEFAULT))
    }

    fun getSuCommand(): String {
        return String(Base64.decode(SU_CMD, Base64.DEFAULT))
    }
}
