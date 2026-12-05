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

  private val aead: Aead by lazy {
    AeadConfig.register()
    val keysetHandle = AndroidKeysetManager.Builder()
      .withSharedPref(context, KEYSET_NAME, PREF_FILE_NAME)
      .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
      .withMasterKeyUri(MASTER_KEY_URI)
      .build()
      .keysetHandle
    keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
  }

  override fun encrypt(plaintext: String): String {
    val encrypted = aead.encrypt(
      plaintext.toByteArray(StandardCharsets.UTF_8),
      ASSOCIATED_DATA,
    )
    return Base64.encodeToString(encrypted, Base64.NO_WRAP)
  }

  override fun decrypt(ciphertextBase64: String): String {
    val decoded = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
    val decrypted = aead.decrypt(decoded, ASSOCIATED_DATA)
    return String(decrypted, StandardCharsets.UTF_8)
  }

  private companion object {
    const val KEYSET_NAME = "coshare_master_keyset"
    const val PREF_FILE_NAME = "coshare_keyset_prefs"
    const val MASTER_KEY_URI = "android-keystore://coshare_aead_master_key"
    val ASSOCIATED_DATA = "coshare-token-store-v1".toByteArray(StandardCharsets.UTF_8)
  }
}
