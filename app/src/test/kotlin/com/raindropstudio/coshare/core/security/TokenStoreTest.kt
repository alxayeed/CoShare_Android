package com.raindropstudio.coshare.core.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.util.Base64
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TokenStoreTest {

  @get:Rule
  val tmpFolder = TemporaryFolder()

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val reversibleEncryptor = object : StringEncryptor {
    override fun encrypt(plaintext: String): String =
      "enc:" + Base64.getEncoder().encodeToString(plaintext.toByteArray(Charsets.UTF_8))

    override fun decrypt(ciphertextBase64: String): String {
      require(ciphertextBase64.startsWith("enc:"))
      return String(Base64.getDecoder().decode(ciphertextBase64.removePrefix("enc:")), Charsets.UTF_8)
    }
  }

  private fun createDataStore(): DataStore<Preferences> =
    PreferenceDataStoreFactory.create {
      File(tmpFolder.newFolder(), "test_secure.preferences_pb")
    }

  @Test
  fun saveAndClearSession_roundTripsEncryptedSession() = runTest {
    val store = TokenStore(createDataStore(), reversibleEncryptor, json)
    assertNull(store.getSession())

    val session = StoredSession(
      accessToken = "jwt-access-123",
      refreshToken = "jwt-refresh-456",
      expiresAtEpochSeconds = 1900000000L,
      userId = "user-uuid-1",
    )
    store.saveSession(session)
    assertEquals(session, store.getSession())

    store.clearSession()
    assertNull(store.getSession())
  }

  @Test
  fun corruptedCiphertext_returnsNullInsteadOfCrashing() = runTest {
    val ds = createDataStore()
    val store = TokenStore(ds, reversibleEncryptor, json)
    val badEncryptor = object : StringEncryptor {
      override fun encrypt(plaintext: String): String = "corrupted-blob"
      override fun decrypt(ciphertextBase64: String): String = error("bad key")
    }
    val brokenWriter = TokenStore(ds, badEncryptor, json)
    brokenWriter.saveSession(StoredSession("a", "b", 1L, "u"))

    assertNotEquals("corrupted-blob", "")
    assertNull(store.getSession())
  }
}
