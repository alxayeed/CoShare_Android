package com.raindropstudio.coshare.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

/** The public pages for CoShare (hosted on Cloudflare Pages, see site/ in this repo). */
object WebLinks {
  const val PRIVACY_POLICY = "https://apps.alxayeed.com/coshare/privacy-policy/"
  const val DELETE_ACCOUNT = "https://apps.alxayeed.com/coshare/delete-account/"
}

/**
 * Opens a web page in a Chrome Custom Tab: it stays inside the app's window with a close button,
 * follows the phone's dark mode and always shows the current text of the page. Falls back to the
 * default browser when no custom tab provider exists.
 */
fun openWebPage(context: Context, url: String) {
  val uri = Uri.parse(url)
  try {
    CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
  } catch (_: ActivityNotFoundException) {
    try {
      context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
      // No browser installed: nothing more to do.
    }
  }
}
