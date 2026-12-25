package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun CoShareFieldLabel(
  label: String,
  modifier: Modifier = Modifier,
  isRequired: Boolean = false,
  style: TextStyle = MaterialTheme.typography.labelMedium,
  color: Color = CoShareTheme.colors.textMuted,
) {
  val negativeColor = CoShareTheme.colors.negative
  Text(
    text = buildAnnotatedString {
      append(label)
      if (isRequired) {
        append(" ")
        withStyle(SpanStyle(color = negativeColor)) {
          append("*")
        }
      }
    },
    style = style,
    color = color,
    modifier = modifier,
  )
}

@Composable
fun CoShareTextField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  fieldModifier: Modifier = Modifier,
  placeholder: String? = null,
  errorText: String? = null,
  isRequired: Boolean = false,
  readOnly: Boolean = false,
  singleLine: Boolean = true,
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else 4,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
    androidx.compose.ui.text.input.VisualTransformation.None,
  leadingContent: (@Composable () -> Unit)? = null,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  Column(modifier = modifier) {
    if (label.isNotEmpty()) {
      CoShareFieldLabel(
        label = label,
        isRequired = isRequired,
        style = MaterialTheme.typography.labelMedium,
        color = colors.textMuted,
      )
      Spacer(modifier = Modifier.height(6.dp))
    }

    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      modifier = fieldModifier.fillMaxWidth(),
      readOnly = readOnly,
      singleLine = singleLine,
      minLines = minLines,
      maxLines = maxLines,
      isError = errorText != null,
      textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
      placeholder = placeholder?.let {
        {
          Text(
            text = it,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSubtle,
          )
        }
      },
      leadingIcon = leadingContent,
      trailingIcon = trailingContent,
      keyboardOptions = keyboardOptions,
      keyboardActions = keyboardActions,
      visualTransformation = visualTransformation,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        focusedBorderColor = colors.brandPrimary,
        unfocusedBorderColor = colors.surfaceBorder,
        errorBorderColor = colors.negative,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.brandPrimary,
      ),
    )

    if (errorText != null) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = errorText,
        style = MaterialTheme.typography.labelMedium,
        color = colors.negative,
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun CoShareTextFieldPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      CoShareTextField(
        label = "Short note",
        value = "Bought 4 bags of urea fertilizer",
        onValueChange = {},
        isRequired = true,
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
      )
    }
  }
}
