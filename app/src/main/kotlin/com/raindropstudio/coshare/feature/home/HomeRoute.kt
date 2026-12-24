package com.raindropstudio.coshare.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.AddEditEntryKey
import com.raindropstudio.coshare.core.navigation.ChatInboxKey
import com.raindropstudio.coshare.core.navigation.CreateEditProjectKey
import com.raindropstudio.coshare.core.navigation.InvitePreviewKey
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey
import com.raindropstudio.coshare.core.navigation.SettingsKey

@Composable
fun HomeRoute(
  navigator: Navigator,
  modifier: Modifier = Modifier,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAction(HomeAction.ScreenResumed)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is HomeEvent.NavigateToInviteByProject -> {
          navigator.navigate(InvitePreviewKey(projectId = event.projectId))
        }
        is HomeEvent.NavigateToInviteByCode -> {
          navigator.navigate(InvitePreviewKey(code = event.code))
        }
        is HomeEvent.NavigateToProject -> {
          navigator.navigate(
            ProjectDashboardKey(
              projectId = event.projectId,
              initialTab = event.initialTab,
            ),
          )
        }
        is HomeEvent.NavigateToAddEntry -> {
          navigator.navigate(AddEditEntryKey(projectId = event.projectId))
        }
        HomeEvent.NavigateToChatInbox -> {
          navigator.navigate(ChatInboxKey)
        }
        HomeEvent.NavigateToCreateProject -> {
          navigator.navigate(CreateEditProjectKey(projectId = null))
        }
        HomeEvent.NavigateToSettings -> {
          navigator.navigate(SettingsKey)
        }
        is HomeEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
      }
    }
  }

  HomeScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    modifier = modifier,
  )
}
