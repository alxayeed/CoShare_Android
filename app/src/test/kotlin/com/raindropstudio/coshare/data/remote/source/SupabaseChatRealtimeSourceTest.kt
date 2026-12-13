package com.raindropstudio.coshare.data.remote.source

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.raindropstudio.coshare.core.security.StringEncryptor
import com.raindropstudio.coshare.core.security.TokenStore
import com.raindropstudio.coshare.data.remote.CoShareApiClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SupabaseChatRealtimeSourceTest {

  @get:Rule
  val tmpFolder = TemporaryFolder()

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private fun createSource(): SupabaseChatRealtimeSource {
    val ds = PreferenceDataStoreFactory.create {
      File(tmpFolder.newFolder(), "tokens.preferences_pb")
    }
    val encryptor = object : StringEncryptor {
      override fun encrypt(plaintext: String): String = plaintext
      override fun decrypt(ciphertextBase64: String): String = ciphertextBase64
    }
    val httpClient = HttpClient(MockEngine { respond("", HttpStatusCode.OK) })
    val apiClient = CoShareApiClient(
      httpClient = httpClient,
      tokenStore = TokenStore(ds, encryptor, json),
      json = json,
      baseUrl = "https://example.supabase.co/functions/v1/api",
      supabaseAnonKey = "anon-key",
    )
    return SupabaseChatRealtimeSource(
      httpClient = httpClient,
      apiClient = apiClient,
      json = json,
      realtimeUrl = "https://example.supabase.co/realtime/v1",
      supabaseAnonKey = "anon-key+plus",
    )
  }

  @Test
  fun buildsWebSocketUrlWithEncodedAnonKey() {
    val source = createSource()
    val url = source.buildRealtimeWebSocketUrl(
      baseUrl = "https://example.supabase.co/realtime/v1/",
      anonKey = "abc+123=",
    )
    assertEquals(
      "wss://example.supabase.co/realtime/v1/websocket?apikey=abc%2B123%3D&vsn=1.0.0",
      url,
    )
  }

  @Test
  fun buildsJoinAndAccessTokenPayloads() {
    val source = createSource()
    val topic = "realtime:public:project_messages:project_id=eq.proj-1"
    val join = source.buildJoinPayload(
      topic = topic,
      accessToken = "jwt-1",
      projectId = "proj-1",
      ref = "1",
    )
    assertEquals("phx_join", join["event"]?.jsonPrimitive?.content)
    assertEquals("jwt-1", join["payload"]?.jsonObject?.get("access_token")?.jsonPrimitive?.content)
    val changes = join["payload"]?.jsonObject?.get("config")?.jsonObject
      ?.get("postgres_changes")?.jsonArray
    assertEquals(4, changes?.size)

    val pgChanges = changes?.get(0)?.jsonObject
    assertEquals("INSERT", pgChanges?.get("event")?.jsonPrimitive?.content)
    assertEquals("project_messages", pgChanges?.get("table")?.jsonPrimitive?.content)
    assertEquals("project_id=eq.proj-1", pgChanges?.get("filter")?.jsonPrimitive?.content)

    val pinChanges = changes?.get(1)?.jsonObject
    assertEquals("UPDATE", pinChanges?.get("event")?.jsonPrimitive?.content)
    assertEquals("project_messages", pinChanges?.get("table")?.jsonPrimitive?.content)

    val receiptChanges = changes?.get(2)?.jsonObject
    assertEquals("UPDATE", receiptChanges?.get("event")?.jsonPrimitive?.content)
    assertEquals("project_members", receiptChanges?.get("table")?.jsonPrimitive?.content)
    assertEquals("project_id=eq.proj-1", receiptChanges?.get("filter")?.jsonPrimitive?.content)

    val reactionChanges = changes?.get(3)?.jsonObject
    assertEquals("*", reactionChanges?.get("event")?.jsonPrimitive?.content)
    assertEquals("chat_message_reactions", reactionChanges?.get("table")?.jsonPrimitive?.content)

    val tokenFrame = source.buildAccessTokenPayload(topic = topic, accessToken = "jwt-2", ref = "2")
    assertEquals("access_token", tokenFrame["event"]?.jsonPrimitive?.content)
    assertEquals("jwt-2", tokenFrame["payload"]?.jsonObject?.get("access_token")?.jsonPrimitive?.content)
  }

  @Test
  fun parsesTypingBroadcastFrames() {
    val source = createSource()
    val topic = "realtime:public:project_messages:project_id=eq.proj-1"
    val parsed = source.parseRealtimeFrameDetailed(
      """{"topic":"$topic","event":"broadcast","payload":{"event":"typing","payload":{"user_id":"u-2","user_name":"Nadia","is_typing":true}}}""",
      topic,
    )
    assertEquals(RealtimeFrameAction.BROADCAST_TYPING, parsed.action)
    assertEquals("u-2", parsed.typing?.userId)
    assertEquals("Nadia", parsed.typing?.userName)
    assertEquals(true, parsed.typing?.isTyping)
  }

  @Test
  fun parsesRealtimeFramesCorrectly() {
    val source = createSource()
    val topic = "realtime:public:project_messages:project_id=eq.proj-1"

    assertEquals(
      RealtimeFrameAction.POSTGRES_CHANGES,
      source.parseRealtimeFrame("""{"topic":"$topic","event":"postgres_changes","payload":{}}""", topic),
    )
    assertEquals(
      RealtimeFrameAction.JOIN_OK,
      source.parseRealtimeFrame(
        """{"topic":"$topic","event":"phx_reply","payload":{"status":"ok","response":{}}}""",
        topic,
      ),
    )
    assertEquals(
      RealtimeFrameAction.CHANNEL_ERROR,
      source.parseRealtimeFrame(
        """{"topic":"$topic","event":"phx_reply","payload":{"status":"error","response":{"reason":"expired"}}}""",
        topic,
      ),
    )
    assertEquals(
      RealtimeFrameAction.IGNORE,
      source.parseRealtimeFrame(
        """{"topic":"phoenix","event":"phx_reply","payload":{"status":"ok"}}""",
        topic,
      ),
    )
    assertEquals(
      RealtimeFrameAction.CHANNEL_ERROR,
      source.parseRealtimeFrame("""{"topic":"$topic","event":"phx_error","payload":{}}""", topic),
    )
    assertEquals(
      RealtimeFrameAction.IGNORE,
      source.parseRealtimeFrame("not-json", topic),
    )
  }
}
