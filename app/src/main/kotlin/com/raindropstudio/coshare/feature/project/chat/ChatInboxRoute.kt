package com.raindropstudio.coshare.feature.project.chat

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectChatKey

@Composable
fun ChatInboxRoute(
  navigator: Navigator,
  modifier: Modifier = Modifier,
  snackbarHostState: SnackbarHostState = LocalSnackbarHostState.current,
  viewModel: ChatInboxViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAction(ChatInboxAction.ScreenResumed)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is ChatInboxEvent.NavigateToProjectChat -> {
          navigator.navigate(ProjectChatKey(projectId = event.projectId))
        }
        is ChatInboxEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
      }
    }
  }

  ChatInboxScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    onBackClick = navigator::goBack,
    modifier = modifier,
  )
}
