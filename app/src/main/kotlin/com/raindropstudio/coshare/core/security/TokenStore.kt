package com.raindropstudio.coshare.core.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class StoredSession(
  val accessToken: String,
  val refreshToken: String,
  val expiresAtEpochSeconds: Long,
  val userId: String,
  val cachedUserJson: String? = null,
)

@Singleton
class TokenStore @Inject constructor(
  @param:Named("secureAuthStore") private val dataStore: DataStore<Preferences>,
  private val encryptor: StringEncryptor,
  private val json: Json,
) {
  val sessionFlow: Flow<StoredSession?> =
    dataStore.data.map { prefs ->
      val encrypted = prefs[KEY_ENCRYPTED_SESSION] ?: return@map null
      runCatching {
        val raw = encryptor.decrypt(encrypted)
        json.decodeFromString<StoredSession>(raw)
      }.getOrNull()
    }

  suspend fun getSession(): StoredSession? = sessionFlow.first()

  suspend fun saveSession(session: StoredSession) {
    val serialized = json.encodeToString(StoredSession.serializer(), session)
    val encrypted = encryptor.encrypt(serialized)
    dataStore.edit { prefs ->
      prefs[KEY_ENCRYPTED_SESSION] = encrypted
    }
  }

  suspend fun updateCachedUserJson(userJson: String) {
    val current = getSession() ?: return
    saveSession(current.copy(cachedUserJson = userJson))
  }

  suspend fun clearSession() {
    dataStore.edit { prefs ->
      prefs.remove(KEY_ENCRYPTED_SESSION)
    }
  }

  private companion object {
    val KEY_ENCRYPTED_SESSION = stringPreferencesKey("encrypted_session_v1")
  }
}
