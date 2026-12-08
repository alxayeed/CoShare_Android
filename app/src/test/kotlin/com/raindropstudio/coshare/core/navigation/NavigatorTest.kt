package com.raindropstudio.coshare.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigatorTest {

  @Test
  fun navigateAndGoBackMaintainsRootDestination() {
    val navigator = Navigator(startDestination = HomeKey)

    navigator.navigate(ProjectDashboardKey("proj-1"))
    navigator.navigate(ProjectDashboardKey("proj-1"))
    assertEquals(listOf(HomeKey, ProjectDashboardKey("proj-1")), navigator.backStack.toList())

    assertTrue(navigator.goBack())
    assertEquals(listOf(HomeKey), navigator.backStack.toList())

    assertFalse(navigator.goBack())
    assertEquals(listOf(HomeKey), navigator.backStack.toList())
  }

  @Test
  fun replaceAllAndSetBackStackSwapRoutesCleanly() {
    val navigator = Navigator(startDestination = AuthKey)

    navigator.replaceAll(HomeKey)
    assertEquals(listOf(HomeKey), navigator.backStack.toList())

    navigator.setBackStack(
      listOf(
        HomeKey,
        ProjectDashboardKey("proj-1"),
        ProjectChatKey("proj-1"),
      ),
    )
    assertEquals(
      listOf(HomeKey, ProjectDashboardKey("proj-1"), ProjectChatKey("proj-1")),
      navigator.backStack.toList(),
    )
  }
}
