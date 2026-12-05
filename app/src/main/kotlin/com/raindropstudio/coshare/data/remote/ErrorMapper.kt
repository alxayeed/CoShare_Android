package com.raindropstudio.coshare.data.remote

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.statement.bodyAsText
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ApiErrorEnvelope(
  val error: ApiErrorBody? = null,
)

@Serializable
data class ApiErrorBody(
  val code: String = "unknown",
  val message: String? = null,
)

class CoShareHttpException(
  val statusCode: Int,
  val errorCode: String,
  override val message: String?,
) : Exception(message)

object ErrorMapper {
  fun mapStatusCode(
    statusCode: Int,
    errorCode: String?,
    message: String?,
  ): AppError = when (statusCode) {
    400, 422 -> AppError.Validation(message?.takeIf { it.isNotBlank() } ?: "Invalid input")
    401 -> AppError.Unauthorized
    403 -> AppError.Forbidden(message)
    404 -> AppError.NotFound(message)
    409 -> AppError.Conflict(message)
    in 500..599 -> AppError.Server(statusCode, message)
    else -> when (errorCode) {
      "unauthorized" -> AppError.Unauthorized
      "forbidden" -> AppError.Forbidden(message)
      "not_found" -> AppError.NotFound(message)
      "conflict" -> AppError.Conflict(message)
      "validation_error" -> AppError.Validation(message ?: "Invalid input")
      else -> AppError.Unknown
    }
  }

  suspend fun mapThrowable(throwable: Throwable, json: Json): AppError {
    if (throwable is CancellationException) {
      throw throwable
    }
    return when (throwable) {
      is CoShareHttpException ->
        mapStatusCode(throwable.statusCode, throwable.errorCode, throwable.message)
      is ClientRequestException -> {
        val raw = runCatching { throwable.response.bodyAsText() }.getOrNull()
        val parsed = raw?.let { runCatching { json.decodeFromString<ApiErrorEnvelope>(it) }.getOrNull() }?.error
        mapStatusCode(throwable.response.status.value, parsed?.code, parsed?.message)
      }
      is ServerResponseException -> {
        val raw = runCatching { throwable.response.bodyAsText() }.getOrNull()
        val parsed = raw?.let { runCatching { json.decodeFromString<ApiErrorEnvelope>(it) }.getOrNull() }?.error
        AppError.Server(throwable.response.status.value, parsed?.message)
      }
      is HttpRequestTimeoutException, is IOException -> AppError.NetworkUnavailable
      else -> AppError.Unknown
    }
  }
}

suspend inline fun <T> safeCall(
  json: Json,
  crossinline block: suspend () -> T,
): AppResult<T> = try {
  AppResult.Success(block())
} catch (ce: CancellationException) {
  throw ce
} catch (t: Throwable) {
  AppResult.Error(ErrorMapper.mapThrowable(t, json))
}
