package com.raindropstudio.coshare.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatLinksTest {

  @Test
  fun extractSpans_findsHttpHttpsAndWwwLinksTrimmingTrailingPunctuation() {
    val spans = ChatLinks.extractSpans(
      "Check https://coshare.app/docs/q4.pdf, and also www.example.com/path?a=1!",
    )
    assertEquals(2, spans.size)
    assertEquals("https://coshare.app/docs/q4.pdf", spans[0].url)
    assertEquals("coshare.app", spans[0].displayHost)
    assertEquals("https://www.example.com/path?a=1", spans[1].url)
    assertEquals("example.com", spans[1].displayHost)
  }

  @Test
  fun formatFileSize_formatsBytesKilobytesAndMegabytes() {
    assertEquals("512 B", ChatLinks.formatFileSize(512L))
    assertEquals("2.0 KB", ChatLinks.formatFileSize(2048L))
    assertEquals("25 KB", ChatLinks.formatFileSize(25L * 1024L))
    assertEquals("2.5 MB", ChatLinks.formatFileSize((2.5 * 1024 * 1024).toLong()))
  }
}
