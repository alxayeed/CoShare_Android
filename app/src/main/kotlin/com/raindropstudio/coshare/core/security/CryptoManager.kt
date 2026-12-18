package com.raindropstudio.coshare.core.security

import android.content.Context
import android.util.Base64
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.inject.Inject
import javax.inject.Singleton

interface StringEncryptor {
  fun encrypt(plaintext: String): String

  fun decrypt(ciphertextBase64: String): String
}

@Singleton
class CryptoManager @Inject constructor(
  @param:ApplicationContext private val context: Context,
) : StringEncryptor {

  @Volatile
  private var cachedAead: Aead? = null
  private val lock = Any()

  private fun getOrBuildAead(): Aead {
    cachedAead?.let { return it }
    return synchronized(lock) {
      cachedAead ?: buildAead().also { cachedAead = it }
    }
  }

  private fun buildAead(): Aead {
    AeadConfig.register()
    val keysetHandle = AndroidKeysetManager.Builder()
      .withSharedPref(context, KEYSET_NAME, PREF_FILE_NAME)
      .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
      .withMasterKeyUri(MASTER_KEY_URI)
      .build()
      .keysetHandle
    return keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
  }

  private fun resetCorruptedKeyset(): Aead = synchronized(lock) {
    context.getSharedPreferences(PREF_FILE_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    runCatching {
      val ks = KeyStore.getInstance("AndroidKeyStore")
      ks.load(null)
      if (ks.containsAlias(MASTER_KEY_ALIAS)) {
        ks.deleteEntry(MASTER_KEY_ALIAS)
      }
    }
    buildAead().also { cachedAead = it }
  }

  override fun encrypt(plaintext: String): String {
    val bytes = plaintext.toByteArray(StandardCharsets.UTF_8)
    val encrypted = try {
      getOrBuildAead().encrypt(bytes, ASSOCIATED_DATA)
    } catch (_: GeneralSecurityException) {
      resetCorruptedKeyset().encrypt(bytes, ASSOCIATED_DATA)
    }
    return Base64.encodeToString(encrypted, Base64.NO_WRAP)
  }

  override fun decrypt(ciphertextBase64: String): String {
    val decoded = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
    val decrypted = getOrBuildAead().decrypt(decoded, ASSOCIATED_DATA)
    return String(decrypted, StandardCharsets.UTF_8)
  }

  private companion object {
    const val KEYSET_NAME = "coshare_master_keyset"
    const val PREF_FILE_NAME = "coshare_keyset_prefs"
    const val MASTER_KEY_ALIAS = "coshare_aead_master_key"
    const val MASTER_KEY_URI = "android-keystore://$MASTER_KEY_ALIAS"
    val ASSOCIATED_DATA = "coshare-token-store-v1".toByteArray(StandardCharsets.UTF_8)
  }
}
