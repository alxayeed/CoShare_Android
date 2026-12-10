package com.raindropstudio.coshare.feature.project.chat

import androidx.compose.material3.SnackbarHostState
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.feature.ledger.entry.LedgerMediaEntryPoint
import dagger.hilt.android.EntryPointAccessors
import java.io.File
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.raindropstudio.coshare.core.notifications.ActiveChat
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

  // While this chat is on screen, its own notifications stay quiet.
  LifecycleResumeEffect(projectId) {
    ActiveChat.projectId = projectId
    onPauseOrDispose {
      if (ActiveChat.projectId == projectId) ActiveChat.projectId = null
    }
  }
  val coroutineScope = rememberCoroutineScope()
  val photoFailedMsg = stringResource(R.string.add_entry_photo_failed)
  val cameraDeniedMsg = stringResource(R.string.add_entry_camera_permission_denied)

  val receiptStorage = remember(context.applicationContext) {
    EntryPointAccessors.fromApplication(
      context.applicationContext,
      LedgerMediaEntryPoint::class.java,
    ).receiptFileStorage()
  }

  // Kept as a path so it survives rotation while the camera app is open.
  var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

  val galleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      coroutineScope.launch {
        val stored = receiptStorage.persistCompressedFromUri(uri)
        if (stored != null) {
          viewModel.onAction(ChatAction.PhotoAttached(stored.filePath))
        } else {
          snackbarHostState.showSnackbar(photoFailedMsg)
        }
      }
    }
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    val captureFile = pendingCameraPath?.let(::File)
    val captureUri = captureFile?.let {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
    }
    pendingCameraPath = null
    if (success && captureUri != null) {
      coroutineScope.launch {
        val stored = receiptStorage.persistCompressedFromUri(captureUri)
        captureFile?.let { runCatching { it.delete() } }
        if (stored != null) {
          viewModel.onAction(ChatAction.PhotoAttached(stored.filePath))
        } else {
          snackbarHostState.showSnackbar(photoFailedMsg)
        }
      }
    } else {
      captureFile?.let { runCatching { it.delete() } }
    }
  }

  val launchCameraFlow = {
    val file = receiptStorage.createCameraCaptureFile()
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    pendingCameraPath = file.absolutePath
    cameraLauncher.launch(uri)
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      launchCameraFlow()
    } else {
      coroutineScope.launch { snackbarHostState.showSnackbar(cameraDeniedMsg) }
    }
  }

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
        ChatEvent.LaunchCamera -> {
          val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
          ) == PackageManager.PERMISSION_GRANTED
          if (hasPermission) launchCameraFlow() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
        ChatEvent.LaunchGallery -> {
          galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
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
