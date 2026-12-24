package com.raindropstudio.coshare.feature.ledger.detail

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.AddEditEntryKey
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectChatKey
import kotlinx.coroutines.launch

@Composable
fun EntryDetailRoute(
  projectId: String,
  entryId: String,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  viewModel: EntryDetailViewModel = hiltViewModel<EntryDetailViewModel, EntryDetailViewModel.Factory>(
    key = "entry_detail:$projectId:$entryId",
  ) { factory ->
    factory.create(projectId = projectId, entryId = entryId)
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val parentSnackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAction(EntryDetailAction.ScreenResumed)
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is EntryDetailEvent.ShowMessage -> {
          val text = event.message.asString(context)
          coroutineScope.launch { snackbarHostState.showSnackbar(text) }
        }
        is EntryDetailEvent.NavigateToEdit -> {
          navigator.navigate(
            AddEditEntryKey(
              projectId = event.projectId,
              entryId = event.entryId,
            ),
          )
        }
        is EntryDetailEvent.NavigateToChat -> {
          navigator.navigate(
            ProjectChatKey(
              projectId = event.projectId,
              discussEntryId = event.entryId,
            ),
          )
        }
        EntryDetailEvent.NavigateBackAfterReverse -> {
          val pending = snackbarHostState.currentSnackbarData?.visuals?.message
          if (pending != null) {
            coroutineScope.launch { parentSnackbarHostState.showSnackbar(pending) }
          }
          navigator.goBack()
        }
      }
    }
  }

  EntryDetailScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    onBackClick = { navigator.goBack() },
    snackbarHostState = snackbarHostState,
    modifier = modifier,
  )
}
