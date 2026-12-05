package com.raindropstudio.coshare.domain.model

sealed interface AppResult<out T> {
  data class Success<T>(val data: T) : AppResult<T>

  data class Error(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
  data object NetworkUnavailable : AppError

  data object Unauthorized : AppError

  data class Forbidden(val reason: String? = null) : AppError

  data class NotFound(val reason: String? = null) : AppError

  data class Conflict(val reason: String? = null) : AppError

  data class Validation(val message: String) : AppError

  data class Server(val code: Int, val message: String? = null) : AppError

  data object Unknown : AppError
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
  is AppResult.Success -> AppResult.Success(transform(data))
  is AppResult.Error -> this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.data
