package com.raindropstudio.coshare.data.di

import com.raindropstudio.coshare.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

  @Provides
  @Singleton
  @Named("apiBaseUrl")
  fun provideApiBaseUrl(): String = BuildConfig.API_BASE_URL

  @Provides
  @Singleton
  @Named("realtimeUrl")
  fun provideRealtimeUrl(): String = BuildConfig.REALTIME_URL

  @Provides
  @Singleton
  @Named("supabaseAnonKey")
  fun provideSupabaseAnonKey(): String = BuildConfig.SUPABASE_ANON_KEY

  @Provides
  @Singleton
  fun provideHttpClient(json: Json): HttpClient = HttpClient(OkHttp) {
    engine {
      config {
        connectTimeout(15, TimeUnit.SECONDS)
        readTimeout(60, TimeUnit.SECONDS)
        writeTimeout(120, TimeUnit.SECONDS)
      }
    }
    install(ContentNegotiation) {
      json(json)
    }
    install(WebSockets)
    install(HttpTimeout) {
      requestTimeoutMillis = 120_000L
      connectTimeoutMillis = 15_000L
    }
    if (BuildConfig.DEBUG) {
      install(Logging) {
        logger = object : Logger {
          override fun log(message: String) {
            val sanitized = message
              .replace(Regex("([?&](?:apikey|token)=)[^&\\s]+", RegexOption.IGNORE_CASE), "$1<redacted>")
            android.util.Log.d("CoShareHttp", sanitized)
          }
        }
        level = LogLevel.HEADERS
        sanitizeHeader { header ->
          header.equals(HttpHeaders.Authorization, ignoreCase = true) ||
            header.equals("apikey", ignoreCase = true)
        }
      }
    }
  }
}
