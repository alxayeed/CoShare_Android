package com.raindropstudio.coshare.core.ui.error

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.domain.model.AppError

sealed interface UiText {
  data class DynamicString(val value: String) : UiText

  class StringResource(
    @param:StringRes val resId: Int,
    vararg val args: Any,
  ) : UiText

  @Composable
  fun asString(): String = when (this) {
    is DynamicString -> value
    is StringResource -> stringResource(resId, *args)
  }

  fun asString(context: Context): String = when (this) {
    is DynamicString -> value
    is StringResource -> context.getString(resId, *args)
  }
}

fun AppError.toUiText(): UiText = when (this) {
  AppError.NetworkUnavailable -> UiText.StringResource(R.string.error_network_unavailable)
  AppError.Unauthorized -> UiText.StringResource(R.string.error_unauthorized)
  is AppError.Forbidden -> {
    val clean = reason?.takeIf { it.isNotBlank() }
    if (clean != null) {
      UiText.StringResource(R.string.error_forbidden_with_reason, clean)
    } else {
      UiText.StringResource(R.string.error_forbidden)
    }
  }
  is AppError.NotFound -> {
    val clean = reason?.takeIf { it.isNotBlank() }
    if (clean != null) UiText.DynamicString(clean) else UiText.StringResource(R.string.error_not_found)
  }
  is AppError.Conflict -> {
    val clean = reason?.takeIf { it.isNotBlank() }
    if (clean != null) UiText.DynamicString(clean) else UiText.StringResource(R.string.error_conflict)
  }
  is AppError.Validation -> {
    val clean = message.takeIf { it.isNotBlank() }
    if (clean != null) UiText.DynamicString(clean) else UiText.StringResource(R.string.error_validation_default)
  }
  is AppError.Server -> {
    val clean = message?.takeIf { it.isNotBlank() }
    if (clean != null) UiText.DynamicString(clean) else UiText.StringResource(R.string.error_server_default, code)
  }
  AppError.Unknown -> UiText.StringResource(R.string.error_unknown)
}
