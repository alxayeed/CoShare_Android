package com.raindropstudio.coshare.core.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject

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

  fun goBack(): Boolean {
    if (backStack.size <= 1) return false
    backStack.removeAt(backStack.lastIndex)
    return true
  }
}
