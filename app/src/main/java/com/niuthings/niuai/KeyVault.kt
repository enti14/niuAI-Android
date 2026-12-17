package com.niuthings.niuai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Provider credentials are encrypted at rest; never committed to the repository. */
class KeyVault(context: Context) {
    private val pref = context.getSharedPreferences("niuai_keys", Context.MODE_PRIVATE)
    private val alias = "niuai_native_credential_aes"
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
        }.generateKey()
    }
    fun put(provider: String, value: String) {
        val slot = "key_"+provider.lowercase()
        if (value.isBlank()) { pref.edit().remove(slot).apply();return }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val payload = c.iv + c.doFinal(value.toByteArray(Charsets.UTF_8))
        pref.edit().putString(slot, Base64.encodeToString(payload, Base64.NO_WRAP)).apply()
    }
    fun get(provider: String): String {
        val value = pref.getString("key_"+provider.lowercase(), null) ?: return ""
        return try {
            val bytes = Base64.decode(value, Base64.NO_WRAP)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0,12)))
            c.doFinal(bytes.copyOfRange(12,bytes.size)).toString(Charsets.UTF_8)
        } catch (_:Exception) { "" }
    }
}
