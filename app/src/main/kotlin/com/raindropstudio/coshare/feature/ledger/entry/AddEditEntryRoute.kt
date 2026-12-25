package com.raindropstudio.coshare.feature.ledger.entry

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.media.MediaEntryPoint
import com.raindropstudio.coshare.core.navigation.EntryDetailKey
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import dagger.hilt.android.EntryPointAccessors
import androidx.compose.material3.SnackbarHostState
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun AddEditEntryRoute(
  projectId: String,
  entryId: String?,
  initialEntryType: String?,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  initialAmount: String? = null,
  initialRoundId: String? = null,
  initialTargetKey: String? = null,
  lockTarget: Boolean = false,
  payDueMode: Boolean = false,
  viewModel: AddEditEntryViewModel = hiltViewModel<AddEditEntryViewModel, AddEditEntryViewModel.Factory>(
    key = "add_edit_entry:$projectId:${entryId.orEmpty()}:${initialEntryType.orEmpty()}:${initialAmount.orEmpty()}:${initialRoundId.orEmpty()}:${initialTargetKey.orEmpty()}:$lockTarget:$payDueMode",
  ) { factory ->
    factory.create(
      projectId = projectId,
      entryId = entryId,
      initialEntryType = initialEntryType,
      initialAmount = initialAmount,
      initialRoundId = initialRoundId,
      initialTargetKey = initialTargetKey,
      lockTarget = lockTarget,
      payDueMode = payDueMode,
    )
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val parentSnackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val photoFailedMsg = stringResource(R.string.add_entry_photo_failed)
  val cameraPermissionDeniedMsg = stringResource(R.string.add_entry_camera_permission_denied)

  val receiptStorage = remember(context.applicationContext) {
    EntryPointAccessors.fromApplication(
      context.applicationContext,
      MediaEntryPoint::class.java,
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
          viewModel.onAction(
            AddEditEntryAction.PhotoAttached(
              filePath = stored.filePath,
              fileName = stored.fileName,
              sizeKb = (stored.byteCount / 1024).coerceAtLeast(1),
            ),
          )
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
          viewModel.onAction(
            AddEditEntryAction.PhotoAttached(
              filePath = stored.filePath,
              fileName = stored.fileName,
              sizeKb = (stored.byteCount / 1024).coerceAtLeast(1),
            ),
          )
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
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
    pendingCameraPath = file.absolutePath
    cameraLauncher.launch(uri)
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      launchCameraFlow()
    } else {
      coroutineScope.launch {
        snackbarHostState.showSnackbar(cameraPermissionDeniedMsg)
      }
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is AddEditEntryEvent.ShowMessage -> {
          val text = event.message.asString(context)
          coroutineScope.launch {
            snackbarHostState.showSnackbar(text)
          }
        }
        AddEditEntryEvent.LaunchCamera -> {
          val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
          ) == PackageManager.PERMISSION_GRANTED
          if (hasPermission) {
            launchCameraFlow()
          } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
          }
        }
        AddEditEntryEvent.LaunchGallery -> {
          galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
        }
        AddEditEntryEvent.NavigateBackAfterSave -> {
          val pending = snackbarHostState.currentSnackbarData?.visuals?.message
          if (pending != null) {
            coroutineScope.launch { parentSnackbarHostState.showSnackbar(pending) }
          }
          navigator.goBack()
        }
        is AddEditEntryEvent.NavigateToEditedEntry -> {
          navigator.goBack()
          val destination = EntryDetailKey(projectId = event.projectId, entryId = event.newEntryId)
          if (navigator.backStack.lastOrNull() is EntryDetailKey) {
            navigator.replaceTop(destination)
          } else {
            navigator.navigate(destination)
          }
        }
      }
    }
  }

  AddEditEntryScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    onCancelClick = { navigator.goBack() },
    snackbarHostState = snackbarHostState,
    modifier = modifier,
  )
}
