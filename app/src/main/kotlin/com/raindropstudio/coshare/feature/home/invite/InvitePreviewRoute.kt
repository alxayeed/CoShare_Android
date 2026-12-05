package com.raindropstudio.coshare.feature.home.invite

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey

@Composable
fun InvitePreviewRoute(
  inviteCode: String?,
  projectId: String?,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  viewModel: InvitePreviewViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current

  LaunchedEffect(inviteCode, projectId) {
    viewModel.load(inviteCode = inviteCode, projectId = projectId)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        InvitePreviewEvent.NavigateBack -> navigator.goBack()
        is InvitePreviewEvent.NavigateToProject -> {
          navigator.replaceTop(ProjectDashboardKey(projectId = event.projectId))
        }
        is InvitePreviewEvent.ShowMessageAndClose -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
          navigator.goBack()
        }
        is InvitePreviewEvent.ShowError -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
      }
    }
  }

  InvitePreviewScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    modifier = modifier,
  )
}
