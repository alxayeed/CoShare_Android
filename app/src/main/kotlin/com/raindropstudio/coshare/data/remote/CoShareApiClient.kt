package com.raindropstudio.coshare.data.remote

import com.raindropstudio.coshare.core.security.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RefreshTokenRequest(
  @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class RefreshSessionDto(
  @SerialName("access_token") val accessToken: String,
  @SerialName("refresh_token") val refreshToken: String,
  @SerialName("expires_in") val expiresIn: Long = 3600L,
  val user: RefreshUserIdDto,
)

@Serializable
data class RefreshUserIdDto(
  val id: String,
)

@Singleton
class CoShareApiClient @Inject constructor(
  val httpClient: HttpClient,
  val tokenStore: TokenStore,
  val json: Json,
  @param:Named("apiBaseUrl") val baseUrl: String,
  @param:Named("supabaseAnonKey") val supabaseAnonKey: String,
) {
  private val refreshMutex = Mutex()

  fun buildUrl(path: String): String {
    val trimmedBase = baseUrl.trimEnd('/')
    val trimmedPath = if (path.startsWith("/")) path else "/$path"
    return "$trimmedBase$trimmedPath"
  }

  suspend inline fun <reified Res> get(
    path: String,
    noinline configure: HttpRequestBuilder.() -> Unit = {},
  ): Res = executeAuthorized { token ->
    httpClient.get(buildUrl(path)) {
      applyStandardHeaders(token)
      configure()
    }
  }.decodeOrThrow(json)

  suspend inline fun <reified Req, reified Res> post(
    path: String,
    body: Req,
    noinline configure: HttpRequestBuilder.() -> Unit = {},
  ): Res = executeAuthorized { token ->
    httpClient.post(buildUrl(path)) {
      applyStandardHeaders(token)
      contentType(ContentType.Application.Json)
      setBody(body)
      configure()
    }
  }.decodeOrThrow(json)

  suspend inline fun <reified Req, reified Res> postPublic(
    path: String,
    body: Req,
  ): Res = httpClient.post(buildUrl(path)) {
    applyAnonHeader()
    contentType(ContentType.Application.Json)
    setBody(body)
  }.decodeOrThrow(json)

  suspend inline fun <reified Req> postPublicUnit(
    path: String,
    body: Req,
  ) {
    httpClient.post(buildUrl(path)) {
      applyAnonHeader()
      contentType(ContentType.Application.Json)
      setBody(body)
    }.ensureSuccess(json)
  }

  suspend inline fun <reified Res> postEmpty(
    path: String,
  ): Res = executeAuthorized { token ->
    httpClient.post(buildUrl(path)) {
      applyStandardHeaders(token)
    }
  }.decodeOrThrow(json)

  suspend inline fun <reified Req, reified Res> patch(
    path: String,
    body: Req,
  ): Res = executeAuthorized { token ->
    httpClient.patch(buildUrl(path)) {
      applyStandardHeaders(token)
      contentType(ContentType.Application.Json)
      setBody(body)
    }
  }.decodeOrThrow(json)

  suspend inline fun <reified Req> patchUnit(
    path: String,
    body: Req,
  ) {
    executeAuthorized { token ->
      httpClient.patch(buildUrl(path)) {
        applyStandardHeaders(token)
        contentType(ContentType.Application.Json)
        setBody(body)
      }
    }.ensureSuccess(json)
  }

  suspend inline fun <reified Req> putUnit(
    path: String,
    body: Req,
  ) {
    executeAuthorized { token ->
      httpClient.put(buildUrl(path)) {
        applyStandardHeaders(token)
        contentType(ContentType.Application.Json)
        setBody(body)
      }
    }.ensureSuccess(json)
  }

  suspend inline fun <reified Req> postUnit(
    path: String,
    body: Req,
  ) {
    executeAuthorized { token ->
      httpClient.post(buildUrl(path)) {
        applyStandardHeaders(token)
        contentType(ContentType.Application.Json)
        setBody(body)
      }
    }.ensureSuccess(json)
  }

  suspend fun postEmptyUnit(path: String) {
    executeAuthorized { token ->
      httpClient.post(buildUrl(path)) {
        applyStandardHeaders(token)
      }
    }.ensureSuccess(json)
  }

  suspend fun deleteUnit(path: String) {
    executeAuthorized { token ->
      httpClient.delete(buildUrl(path)) {
        applyStandardHeaders(token)
      }
    }.ensureSuccess(json)
  }

  suspend fun putBinary(
    signedUrl: String,
    bytes: ByteArray,
    contentType: ContentType,
  ) {
    httpClient.put(signedUrl) {
      contentType(contentType)
      header("x-upsert", "true")
      setBody(bytes)
    }.ensureSuccess(json)
  }

  suspend fun ensureValidAccessToken(
    minValiditySeconds: Long = 60L,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
  ): String? {
    val session = tokenStore.getSession() ?: return null
    if (session.expiresAtEpochSeconds > (nowEpochSeconds + minValiditySeconds)) {
      return session.accessToken
    }
    return tryRefreshSession(failedToken = session.accessToken)
  }

  suspend fun refreshAccessToken(failedToken: String): String? =
    tryRefreshSession(failedToken = failedToken)

  suspend fun executeAuthorized(
    call: suspend (accessToken: String) -> HttpResponse,
  ): HttpResponse {
    val session = tokenStore.getSession()
      ?: throw CoShareHttpException(401, "unauthorized", "No active session")
    val initialResponse = call(session.accessToken)
    if (initialResponse.status.value != 401) {
      return initialResponse
    }
    val refreshedToken = tryRefreshSession(failedToken = session.accessToken)
      ?: throw CoShareHttpException(401, "unauthorized", "Session expired")
    return call(refreshedToken)
  }

  private suspend fun tryRefreshSession(failedToken: String): String? = refreshMutex.withLock {
    val latest = tokenStore.getSession() ?: return null
    if (latest.accessToken != failedToken) {
      return latest.accessToken
    }
    val response = httpClient.post(buildUrl("/v1/auth/refresh")) {
      applyAnonHeader()
      contentType(ContentType.Application.Json)
      setBody(RefreshTokenRequest(refreshToken = latest.refreshToken))
    }
    if (!response.status.isSuccess()) {
      // Only clear stored credentials when the auth server explicitly rejects the refresh token
      // (400/401/403). Keep the session intact on transient errors like 408/429 so offline outbox
      // entries are not orphaned by a temporary rate limit or gateway timeout.
      if (response.status.value in setOf(400, 401, 403)) {
        tokenStore.clearSession()
      }
      return null
    }
    val dto = response.body<RefreshSessionDto>()
    val updated = latest.copy(
      accessToken = dto.accessToken,
      refreshToken = dto.refreshToken,
      expiresAtEpochSeconds = (System.currentTimeMillis() / 1000L) + dto.expiresIn,
      userId = dto.user.id,
    )
    tokenStore.saveSession(updated)
    return updated.accessToken
  }

  fun HttpRequestBuilder.applyStandardHeaders(accessToken: String) {
    applyAnonHeader()
    header(HttpHeaders.Authorization, "Bearer $accessToken")
  }

  fun HttpRequestBuilder.applyAnonHeader() {
    if (supabaseAnonKey.isNotBlank()) {
      header("apikey", supabaseAnonKey)
    }
  }
}

suspend inline fun <reified Res> HttpResponse.decodeOrThrow(json: Json): Res {
  ensureSuccess(json)
  return body()
}

suspend fun HttpResponse.ensureSuccess(json: Json) {
  if (status.isSuccess()) return
  val raw = runCatching { bodyAsText() }.getOrNull()
  val envelope = raw?.let { runCatching { json.decodeFromString<ApiErrorEnvelope>(it) }.getOrNull() }?.error
  throw CoShareHttpException(
    statusCode = status.value,
    errorCode = envelope?.code ?: "http_${status.value}",
    message = envelope?.message ?: status.description,
  )
}
