package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.data.remote.CoShareApiClient
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

interface ChatRealtimeSource {
  fun observeProjectChatEvents(projectId: String): Flow<Unit>
}

internal enum class RealtimeFrameAction {
  POSTGRES_CHANGES,
  JOIN_OK,
  CHANNEL_ERROR,
  IGNORE,
}

@Singleton
class SupabaseChatRealtimeSource @Inject constructor(
  private val httpClient: HttpClient,
  private val apiClient: CoShareApiClient,
  private val json: Json,
  @param:Named("realtimeUrl") private val realtimeUrl: String,
  @param:Named("supabaseAnonKey") private val supabaseAnonKey: String,
) : ChatRealtimeSource {

  override fun observeProjectChatEvents(projectId: String): Flow<Unit> = flow {
    var backoffMs = 2_000L
    var hasJoinedOnce = false
    while (currentCoroutineContext().isActive) {
      if (realtimeUrl.isBlank()) {
        delay(3.seconds)
        continue
      }
      val accessToken = try {
        apiClient.ensureValidAccessToken()
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        delay(backoffMs.milliseconds)
        backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
        continue
      }
      if (accessToken.isNullOrBlank()) {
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
          var activeToken = accessToken
          val refCounter = AtomicInteger(1)
          val joinPayload = buildJoinPayload(
            topic = topic,
            accessToken = activeToken,
            projectId = projectId,
            ref = refCounter.getAndIncrement().toString(),
          )
          send(Frame.Text(json.encodeToString(joinPayload)))

          val heartbeatJob = launch {
            while (isActive) {
              delay(25.seconds)
              val hb = buildJsonObject {
                put("topic", "phoenix")
                put("event", "heartbeat")
                put("ref", refCounter.getAndIncrement().toString())
                putJsonObject("payload") {}
              }
              runCatching { send(Frame.Text(json.encodeToString(hb))) }

              val freshToken = runCatching { apiClient.ensureValidAccessToken() }.getOrNull()
              if ((!freshToken.isNullOrBlank()) && (freshToken != activeToken)) {
                activeToken = freshToken
                val tokenUpdate = buildAccessTokenPayload(
                  topic = topic,
                  accessToken = freshToken,
                  ref = refCounter.getAndIncrement().toString(),
                )
                runCatching { send(Frame.Text(json.encodeToString(tokenUpdate))) }
              }
            }
          }

          try {
            for (frame in incoming) {
              if (frame !is Frame.Text) continue
              when (parseRealtimeFrame(frame.readText(), expectedTopic = topic)) {
                  RealtimeFrameAction.POSTGRES_CHANGES -> emit(Unit)
                  RealtimeFrameAction.JOIN_OK -> {
                    backoffMs = 2_000L
                    if (hasJoinedOnce) {
                      emit(Unit)
                    }
                    hasJoinedOnce = true
                  }
                  RealtimeFrameAction.CHANNEL_ERROR -> {
                    runCatching { apiClient.refreshAccessToken(failedToken = activeToken) }
                    throw IllegalStateException("Realtime channel join/subscription error")
                  }
                  RealtimeFrameAction.IGNORE -> Unit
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

  internal fun buildJoinPayload(
    topic: String,
    accessToken: String,
    projectId: String,
    ref: String,
  ) = buildJsonObject {
    put("topic", topic)
    put("event", "phx_join")
    put("ref", ref)
    putJsonObject("payload") {
      put("access_token", accessToken)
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
            // Seen/Delivered receipts live on project_members.last_*_message_id.
            add(
              buildJsonObject {
                put("event", "UPDATE")
                put("schema", "public")
                put("table", "project_members")
                put("filter", "project_id=eq.$projectId")
              },
            )
          },
        )
      }
    }
  }

  internal fun buildAccessTokenPayload(
    topic: String,
    accessToken: String,
    ref: String,
  ) = buildJsonObject {
    put("topic", topic)
    put("event", "access_token")
    put("ref", ref)
    putJsonObject("payload") {
      put("access_token", accessToken)
    }
  }

  internal fun parseRealtimeFrame(
    text: String,
    expectedTopic: String,
  ): RealtimeFrameAction {
    val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
      ?: return RealtimeFrameAction.IGNORE
    val eventName = root["event"]?.jsonPrimitive?.contentOrNull
    val frameTopic = root["topic"]?.jsonPrimitive?.contentOrNull
    return when (eventName) {
      "postgres_changes" -> RealtimeFrameAction.POSTGRES_CHANGES
      "phx_error", "phx_close" -> {
        if (frameTopic == null || frameTopic == expectedTopic) {
          RealtimeFrameAction.CHANNEL_ERROR
        } else {
          RealtimeFrameAction.IGNORE
        }
      }
      "phx_reply" -> {
        if (frameTopic != expectedTopic) {
          RealtimeFrameAction.IGNORE
        } else {
          when (root["payload"]?.jsonObject?.get("status")?.jsonPrimitive?.contentOrNull) {
            "ok" -> RealtimeFrameAction.JOIN_OK
            "error" -> RealtimeFrameAction.CHANNEL_ERROR
            else -> RealtimeFrameAction.IGNORE
          }
        }
      }
      else -> RealtimeFrameAction.IGNORE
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
