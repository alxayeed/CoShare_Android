package com.raindropstudio.coshare.core.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@ActivityRetainedScoped
class Navigator @Inject constructor(
  startDestination: NavKey,
) {
  val backStack: SnapshotStateList<NavKey> = mutableStateListOf(startDestination)

  fun navigate(destination: NavKey) {
    if (backStack.lastOrNull() == destination) return
    backStack.add(destination)
  }

  fun replaceTop(destination: NavKey) {
    if (backStack.isNotEmpty()) {
      backStack.removeAt(backStack.lastIndex)
    }
    backStack.add(destination)
  }

  fun replaceAll(destination: NavKey) {
    backStack.clear()
    backStack.add(destination)
  }

  fun setBackStack(destinations: List<NavKey>) {
    if (destinations.isEmpty()) return
    backStack.clear()
    backStack.addAll(destinations)
  }

  /** Serialises the app's own destinations so the stack can survive process death. */
  fun encodeBackStack(): String =
    BACK_STACK_JSON.encodeToString(
      ListSerializer(CoShareNavKey.serializer()),
      backStack.filterIsInstance<CoShareNavKey>(),
    )

  /** Restores a stack written by [encodeBackStack]; ignores anything unreadable. */
  fun restoreBackStack(encoded: String?) {
    if (encoded.isNullOrBlank()) return
    val restored = runCatching {
      BACK_STACK_JSON.decodeFromString(ListSerializer(CoShareNavKey.serializer()), encoded)
    }.getOrNull()
    if (!restored.isNullOrEmpty()) setBackStack(restored)
  }

  fun goBack(): Boolean {
    if (backStack.size <= 1) return false
    backStack.removeAt(backStack.lastIndex)
    return true
  }
}

private val BACK_STACK_JSON = Json { ignoreUnknownKeys = true }
