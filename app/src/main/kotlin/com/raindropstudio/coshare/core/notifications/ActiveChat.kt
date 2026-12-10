package com.raindropstudio.coshare.core.notifications

/**
 * The project whose chat is open on screen right now (null otherwise). A chat notification for that same
 * project is not shown while the person is already reading it.
 */
object ActiveChat {
  @Volatile
  var projectId: String? = null
}
