package com.raindropstudio.coshare.feature.project.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator

@Composable
fun AuditLogRoute(
  projectId: String,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  viewModel: AuditLogViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current

  LaunchedEffect(projectId) {
    viewModel.load(projectId)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        AuditLogEvent.NavigateBack -> navigator.goBack()
        is AuditLogEvent.ShowError -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
      }
    }
  }

  AuditLogScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    modifier = modifier,
  )
}
