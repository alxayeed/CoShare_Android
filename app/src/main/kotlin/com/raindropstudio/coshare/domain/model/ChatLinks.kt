package com.raindropstudio.coshare.domain.model

import java.net.URI

data class ChatLinkSpan(
  val url: String,
  val displayHost: String,
  val start: Int,
  val end: Int,
)

object ChatLinks {
  private val urlRegex = Regex(
    pattern = """(?i)\b((?:https?://|www\.)[^\s<>"'`]+)""",
  )
  private val trailingPunctuation = setOf('.', ',', ';', ':', '!', '?', ')', ']', '}')

  fun extractSpans(text: String): List<ChatLinkSpan> {
    if (text.isBlank()) return emptyList()
    return urlRegex.findAll(text).mapNotNull { match ->
      var end = match.range.last + 1
      while (end > match.range.first && text[end - 1] in trailingPunctuation) {
        end--
      }
      val raw = text.substring(match.range.first, end)
      if (raw.length < 4) return@mapNotNull null
      val normalized = if (raw.startsWith("http://", ignoreCase = true) ||
        raw.startsWith("https://", ignoreCase = true)
      ) {
        raw
      } else {
        "https://$raw"
      }
      val host = runCatching {
        URI(normalized).host?.removePrefix("www.").orEmpty()
      }.getOrDefault("").ifBlank { raw }
      ChatLinkSpan(
        url = normalized,
        displayHost = host,
        start = match.range.first,
        end = end,
      )
    }.toList()
  }

  fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0L) return ""
    return when {
      bytes < 1024L -> "$bytes B"
      bytes < 1024L * 1024L -> "${(bytes / 1024.0).let { if (it < 10) "%.1f".format(it) else "%.0f".format(it) }} KB"
      else -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
    }
  }
}
