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
import com.raindropstudio.coshare.core.navigation.EntryDetailKey
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator

@Composable
fun ChatTabRoute(
  projectId: String,
  initialReferencedEntryId: String?,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  snackbarHostState: SnackbarHostState = LocalSnackbarHostState.current,
  viewModel: ChatViewModel = hiltViewModel<ChatViewModel, ChatViewModel.Factory>(
    key = "chat:$projectId",
  ) { factory ->
    factory.create(
      projectId = projectId,
      initialReferencedEntryId = initialReferencedEntryId,
    )
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  LaunchedEffect(initialReferencedEntryId) {
    if (!initialReferencedEntryId.isNullOrBlank()) {
      viewModel.applyExternalReferencedEntry(initialReferencedEntryId)
    }
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAction(ChatAction.ScreenResumed)
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is ChatEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
        is ChatEvent.NavigateToEntryDetail -> {
          navigator.navigate(
            EntryDetailKey(
              projectId = event.projectId,
              entryId = event.entryId,
            ),
          )
        }
      }
    }
  }

  ChatTabScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    onBackClick = { navigator.goBack() },
    modifier = modifier,
  )
}
