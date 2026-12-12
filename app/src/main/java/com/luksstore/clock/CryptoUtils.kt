package com.luksstore.clock

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {
    // Chave de 32 bytes (AES-256). Pode mudar essa string para a sua.
    private const val SECRET_KEY = "LuksStoreUltraSecureKey2024!!X"
    private const val INIT_VECTOR = "LuksStoreInitVec"

    fun encrypt(data: String): String {
        try {
            val keySpec = SecretKeySpec(SECRET_KEY.toByteArray(), "AES")
            val ivSpec = IvParameterSpec(INIT_VECTOR.toByteArray())
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec)
            val encryptedBytes = cipher.doFinal(data.toByteArray())
            return Base64.encodeToString(encryptedBytes, Base64.DEFAULT)
        } catch (e: Exception) {
            return data // Se falhar, retorna normal para não quebrar
        }
    }

    fun decrypt(encryptedData: String): String {
        try {
            val keySpec = SecretKeySpec(SECRET_KEY.toByteArray(), "AES")
            val ivSpec = IvParameterSpec(INIT_VECTOR.toByteArray())
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec)
            val decodedBytes = Base64.decode(encryptedData, Base64.DEFAULT)
            val decryptedBytes = cipher.doFinal(decodedBytes)
            return String(decryptedBytes)
        } catch (e: Exception) {
            return encryptedData // Se falhar, retorna o que veio
        }
    }
}
