package com.raindropstudio.coshare.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> {
  error("LocalSnackbarHostState not provided")
}

@Composable
fun AppNavigation(
  navigator: Navigator,
  entryInstallers: Set<EntryProviderInstaller>,
  modifier: Modifier = Modifier,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val dialogSceneStrategy = remember { DialogSceneStrategy<NavKey>() }

  CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
    Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = CoShareTheme.colors.canvas,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.navigationBarsPadding(),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        NavDisplay(
          backStack = navigator.backStack,
          onBack = { navigator.goBack() },
          sceneStrategy = dialogSceneStrategy,
          transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
          popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
          predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
          entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
          ),
          entryProvider = entryProvider {
            entryInstallers.forEach { installer -> installer() }
          },
        )
      }
    }
  }
}
