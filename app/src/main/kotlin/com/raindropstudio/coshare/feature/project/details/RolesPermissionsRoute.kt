package com.raindropstudio.coshare.feature.project.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.Navigator

@Composable
fun RolesPermissionsRoute(
  projectId: String,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  viewModel: RolesPermissionsViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  val snackbar = com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState.current
  val context = androidx.compose.ui.platform.LocalContext.current

  LaunchedEffect(projectId) {
    viewModel.load(projectId)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        RolesPermissionsEvent.NavigateBack -> navigator.goBack()
        is RolesPermissionsEvent.ShowMessage -> snackbar.showSnackbar(event.message.asString(context))
      }
    }
  }

  RolesPermissionsScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    modifier = modifier,
  )
}
