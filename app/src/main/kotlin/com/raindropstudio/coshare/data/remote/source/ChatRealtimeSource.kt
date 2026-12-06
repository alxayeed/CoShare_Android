package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.core.security.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Duration.Companion.milliseconds

interface ChatRealtimeSource {
  fun observeProjectChatEvents(projectId: String): Flow<Unit>
}

@Singleton
class SupabaseChatRealtimeSource @Inject constructor(
  private val httpClient: HttpClient,
  private val tokenStore: TokenStore,
  private val json: Json,
  @param:Named("realtimeUrl") private val realtimeUrl: String,
  @param:Named("supabaseAnonKey") private val supabaseAnonKey: String,
) : ChatRealtimeSource {

  override fun observeProjectChatEvents(projectId: String): Flow<Unit> = flow {
    var backoffMs = 2_000L
    while (currentCoroutineContext().isActive) {
      val session = tokenStore.getSession()
      if (session == null || realtimeUrl.isBlank()) {
        delay(3.seconds)
        continue
      }

      val wsUrl = buildRealtimeWebSocketUrl(
        baseUrl = realtimeUrl,
        anonKey = supabaseAnonKey,
      )
      val topic = "realtime:public:project_messages:project_id=eq.$projectId"
      try {
        httpClient.webSocket(urlString = wsUrl) {
          backoffMs = 2_000L
          var refCounter = 1
          val joinPayload = buildJsonObject {
            put("topic", topic)
            put("event", "phx_join")
            put("ref", (refCounter++).toString())
            putJsonObject("payload") {
              put("access_token", session.accessToken)
              putJsonObject("config") {
                putJsonObject("broadcast") { put("self", false) }
                putJsonObject("presence") { put("key", "") }
                put(
                  "postgres_changes",
                  buildJsonArray {
                    add(
                      buildJsonObject {
                        put("event", "INSERT")
                        put("schema", "public")
                        put("table", "project_messages")
                        put("filter", "project_id=eq.$projectId")
                      },
                    )
                  },
                )
              }
            }
          }
          send(Frame.Text(json.encodeToString(joinPayload)))

          val heartbeatJob = launch {
            while (isActive) {
              delay(25_000L)
              val hb = buildJsonObject {
                put("topic", "phoenix")
                put("event", "heartbeat")
                put("ref", (refCounter++).toString())
                putJsonObject("payload") {}
              }
              runCatching { send(Frame.Text(json.encodeToString(hb))) }
            }
          }

          try {
            for (frame in incoming) {
              if (frame is Frame.Text) {
                val text = frame.readText()
                val eventName = runCatching {
                  json.parseToJsonElement(text).jsonObject["event"]?.jsonPrimitive?.content
                }.getOrNull()
                if (eventName == "postgres_changes") {
                  emit(Unit)
                }
              }
            }
          } finally {
            heartbeatJob.cancel()
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        delay(backoffMs.milliseconds)
        backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
      }
    }
  }

  internal fun buildRealtimeWebSocketUrl(
    baseUrl: String,
    anonKey: String,
  ): String {
    val trimmed = baseUrl.trimEnd('/')
    val wsBase = when {
      trimmed.startsWith("https://", ignoreCase = true) -> "wss://${trimmed.removePrefix("https://")}"
      trimmed.startsWith("http://", ignoreCase = true) -> "ws://${trimmed.removePrefix("http://")}"
      else -> trimmed
    }
    val encodedKey = URLEncoder.encode(anonKey, StandardCharsets.UTF_8.name())
    return "$wsBase/websocket?apikey=$encodedKey&vsn=1.0.0"
  }
}
