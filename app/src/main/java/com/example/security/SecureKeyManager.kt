package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecureKeyManager {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "nig_self_tdlib_master_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_FILE_NAME = "tdlib_db_key.bin"

    fun getOrCreateTdlibDatabaseKey(context: Context): ByteArray {
        val keyFile = File(context.noBackupFilesDir, KEY_FILE_NAME)
        val masterKey = getOrCreateMasterKey()

        if (keyFile.exists()) {
            val decrypted = runCatching {
                val payload = keyFile.readBytes()
                val ivLen = payload[0].toInt() and 0xFF
                val iv = payload.copyOfRange(1, 1 + ivLen)
                val cipherText = payload.copyOfRange(1 + ivLen, payload.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(128, iv))
                cipher.doFinal(cipherText)
            }.getOrNull()
            if (decrypted != null && decrypted.size == 32) {
                return decrypted
            }
        }

        val rawKey = ByteArray(32)
        SecureRandom().nextBytes(rawKey)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(rawKey)
        val out = ByteArray(1 + iv.size + encrypted.size)
        out[0] = iv.size.toByte()
        System.arraycopy(iv, 0, out, 1, iv.size)
        System.arraycopy(encrypted, 0, out, 1 + iv.size, encrypted.size)
        keyFile.writeBytes(out)
        return rawKey
    }

    fun clearTdlibDatabaseKey(context: Context) {
        val keyFile = File(context.noBackupFilesDir, KEY_FILE_NAME)
        if (keyFile.exists()) {
            keyFile.delete()
        }
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}
