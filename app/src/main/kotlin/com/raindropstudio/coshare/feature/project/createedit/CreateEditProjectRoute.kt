package com.raindropstudio.coshare.feature.project.createedit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.media.ImageCompressor
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CreateEditMediaEntryPoint {
  fun imageCompressor(): ImageCompressor
}

@Composable
fun CreateEditProjectRoute(
  projectId: String?,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  viewModel: CreateEditProjectViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      coroutineScope.launch {
        val compressor = EntryPointAccessors.fromApplication(
          context.applicationContext,
          CreateEditMediaEntryPoint::class.java,
        ).imageCompressor()
        val bytes = compressor.compressUri(uri)
        if (bytes != null) {
          viewModel.onAction(
            CreateEditProjectAction.CoverPhotoPicked(
              uriString = uri.toString(),
              bytes = bytes,
            ),
          )
        }
      }
    }
  }

  LaunchedEffect(projectId) {
    viewModel.init(projectId)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        CreateEditProjectEvent.NavigateBack -> navigator.goBack()
        is CreateEditProjectEvent.NavigateToProject -> {
          if (event.isNewProject) {
            navigator.replaceTop(ProjectDashboardKey(projectId = event.projectId))
          } else {
            navigator.goBack()
          }
        }
        is CreateEditProjectEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
      }
    }
  }

  CreateEditProjectScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    onPickCoverPhoto = {
      photoPickerLauncher.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
      )
    },
    modifier = modifier,
  )
}
