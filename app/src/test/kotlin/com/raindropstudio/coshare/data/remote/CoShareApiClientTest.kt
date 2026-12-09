package com.raindropstudio.coshare.data.remote

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.raindropstudio.coshare.core.security.StoredSession
import com.raindropstudio.coshare.core.security.StringEncryptor
import com.raindropstudio.coshare.core.security.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import java.io.File
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CoShareApiClientTest {

  @get:Rule
  val tmpFolder = TemporaryFolder()

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val passthroughEncryptor = object : StringEncryptor {
    override fun encrypt(plaintext: String): String = plaintext
    override fun decrypt(ciphertextBase64: String): String = ciphertextBase64
  }

  @Serializable
  private data class EchoRequest(val msg: String)

  @Serializable
  private data class EchoResponse(val ok: Boolean)

  private fun createTokenStore(): TokenStore {
    val ds = PreferenceDataStoreFactory.create {
      File(tmpFolder.newFolder(), "tokens.preferences_pb")
    }
    return TokenStore(ds, passthroughEncryptor, json)
  }

  @Test
  fun refreshesTokenOnceOn401AndRetriesOriginalRequest() = runTest {
    val tokenStore = createTokenStore()
    tokenStore.saveSession(
      StoredSession(
        accessToken = "expired-token",
        refreshToken = "refresh-1",
        expiresAtEpochSeconds = 100L,
        userId = "user-1",
      ),
    )

    val recordedAuthHeaders = mutableListOf<String?>()
    val engine = MockEngine { request ->
      val path = request.url.encodedPath
      when {
        path.endsWith("/v1/auth/refresh") && request.method == HttpMethod.Post -> respond(
          content = """{"access_token":"fresh-token","refresh_token":"refresh-2","expires_in":3600,"user":{"id":"user-1"}}""",
          status = HttpStatusCode.OK,
          headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
        path.endsWith("/v1/test") -> {
          val auth = request.headers[HttpHeaders.Authorization]
          recordedAuthHeaders += auth
          if (auth == "Bearer expired-token") {
            respond(
              content = """{"error":{"code":"unauthorized","message":"Expired"}}""",
              status = HttpStatusCode.Unauthorized,
              headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
          } else {
            respond(
              content = """{"ok":true}""",
              status = HttpStatusCode.OK,
              headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
          }
        }
        else -> respond(
          content = """{"error":{"code":"not_found"}}""",
          status = HttpStatusCode.NotFound,
          headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
      }
    }

    val httpClient = HttpClient(engine) {
      install(ContentNegotiation) { json(json) }
    }
    val apiClient = CoShareApiClient(
      httpClient = httpClient,
      tokenStore = tokenStore,
      json = json,
      baseUrl = "https://api.example.com",
      supabaseAnonKey = "anon-key",
    )

    val response: EchoResponse = apiClient.post("/v1/test", EchoRequest("hello"))
    assertEquals(true, response.ok)
    assertEquals(listOf("Bearer expired-token", "Bearer fresh-token"), recordedAuthHeaders)
    assertEquals("fresh-token", tokenStore.getSession()?.accessToken)
    assertEquals("refresh-2", tokenStore.getSession()?.refreshToken)
  }

  @Test
  fun clearsSessionWhenRefreshFails() = runTest {
    val tokenStore = createTokenStore()
    tokenStore.saveSession(
      StoredSession(
        accessToken = "expired-token",
        refreshToken = "bad-refresh",
        expiresAtEpochSeconds = 100L,
        userId = "user-1",
      ),
    )

    val engine = MockEngine { request ->
      if (request.url.encodedPath.endsWith("/v1/auth/refresh")) {
        respond(
          content = """{"error":{"code":"unauthorized"}}""",
          status = HttpStatusCode.Unauthorized,
          headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
      } else {
        respond(
          content = """{"error":{"code":"unauthorized"}}""",
          status = HttpStatusCode.Unauthorized,
          headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
      }
    }

    val httpClient = HttpClient(engine) {
      install(ContentNegotiation) { json(json) }
    }
    val apiClient = CoShareApiClient(
      httpClient = httpClient,
      tokenStore = tokenStore,
      json = json,
      baseUrl = "https://api.example.com",
      supabaseAnonKey = "",
    )

    val result = safeCall(json) { apiClient.get<EchoResponse>("/v1/test") }
    assertEquals(true, result is com.raindropstudio.coshare.domain.model.AppResult.Error)
    assertNull(tokenStore.getSession())
  }

  @Test
  fun ensureValidAccessTokenReusesFreshTokenWithoutNetworkCall() = runTest {
    val tokenStore = createTokenStore()
    tokenStore.saveSession(
      StoredSession(
        accessToken = "valid-token",
        refreshToken = "refresh-1",
        expiresAtEpochSeconds = 5_000L,
        userId = "user-1",
      ),
    )

    var refreshCalls = 0
    val engine = MockEngine { _ ->
      refreshCalls++
      respond(
        content = """{"error":{"code":"unexpected"}}""",
        status = HttpStatusCode.InternalServerError,
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
      )
    }

    val httpClient = HttpClient(engine) {
      install(ContentNegotiation) { json(json) }
    }
    val apiClient = CoShareApiClient(
      httpClient = httpClient,
      tokenStore = tokenStore,
      json = json,
      baseUrl = "https://api.example.com",
      supabaseAnonKey = "anon-key",
    )

    val token = apiClient.ensureValidAccessToken(minValiditySeconds = 60L, nowEpochSeconds = 4_000L)
    assertEquals("valid-token", token)
    assertEquals(0, refreshCalls)
  }

  @Test
  fun ensureValidAccessTokenRefreshesExpiringTokenAndPersistsNewSession() = runTest {
    val tokenStore = createTokenStore()
    tokenStore.saveSession(
      StoredSession(
        accessToken = "stale-token",
        refreshToken = "refresh-1",
        expiresAtEpochSeconds = 1_050L,
        userId = "user-1",
      ),
    )

    var refreshCalls = 0
    val engine = MockEngine { request ->
      if (request.url.encodedPath.endsWith("/v1/auth/refresh")) {
        refreshCalls++
        respond(
          content = """{"access_token":"fresh-ws-token","refresh_token":"refresh-2","expires_in":3600,"user":{"id":"user-1"}}""",
          status = HttpStatusCode.OK,
          headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
      } else {
        respond(
          content = """{"error":{"code":"not_found"}}""",
          status = HttpStatusCode.NotFound,
          headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
      }
    }

    val httpClient = HttpClient(engine) {
      install(ContentNegotiation) { json(json) }
    }
    val apiClient = CoShareApiClient(
      httpClient = httpClient,
      tokenStore = tokenStore,
      json = json,
      baseUrl = "https://api.example.com",
      supabaseAnonKey = "anon-key",
    )

    val token = apiClient.ensureValidAccessToken(minValiditySeconds = 60L, nowEpochSeconds = 1_000L)
    assertEquals("fresh-ws-token", token)
    assertEquals(1, refreshCalls)
    assertEquals("fresh-ws-token", tokenStore.getSession()?.accessToken)
    assertEquals("refresh-2", tokenStore.getSession()?.refreshToken)
  }

  @Test
  fun keepsSessionWhenRefreshEndpointReturnsServerError() = runTest {
    val tokenStore = createTokenStore()
    tokenStore.saveSession(
      StoredSession(
        accessToken = "stale-token",
        refreshToken = "refresh-1",
        expiresAtEpochSeconds = 100L,
        userId = "user-1",
      ),
    )

    val engine = MockEngine { _ ->
      respond(
        content = """{"error":{"code":"server_error"}}""",
        status = HttpStatusCode.ServiceUnavailable,
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
      )
    }

    val httpClient = HttpClient(engine) {
      install(ContentNegotiation) { json(json) }
    }
    val apiClient = CoShareApiClient(
      httpClient = httpClient,
      tokenStore = tokenStore,
      json = json,
      baseUrl = "https://api.example.com",
      supabaseAnonKey = "anon-key",
    )

    val token = apiClient.ensureValidAccessToken(minValiditySeconds = 60L, nowEpochSeconds = 1_000L)
    assertNull(token)
    assertEquals("refresh-1", tokenStore.getSession()?.refreshToken)
  }
}
