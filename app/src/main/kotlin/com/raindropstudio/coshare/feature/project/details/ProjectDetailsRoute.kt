package com.raindropstudio.coshare.feature.project.details

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.AuditLogKey
import com.raindropstudio.coshare.core.navigation.CreateEditProjectKey
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.RolesPermissionsKey

@Composable
fun ProjectDetailsRoute(
  projectId: String,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  embedded: Boolean = false,
  viewModel: ProjectDetailsViewModel = hiltViewModel(key = if (embedded) "embedded-details:$projectId" else "details:$projectId"),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current

  LaunchedEffect(projectId) {
    viewModel.load(projectId)
  }

  LaunchedEffect(projectId, embedded) {
    viewModel.events.collect { event ->
      when (event) {
        ProjectDetailsEvent.NavigateBack -> if (!embedded) navigator.goBack()
        ProjectDetailsEvent.NavigateHomeAfterLeave -> navigator.replaceAll(HomeKey)
        is ProjectDetailsEvent.NavigateToEdit -> {
          navigator.navigate(CreateEditProjectKey(projectId = event.projectId))
        }
        is ProjectDetailsEvent.NavigateToRoles -> {
          navigator.navigate(RolesPermissionsKey(projectId = event.projectId))
        }
        is ProjectDetailsEvent.NavigateToAuditLog -> {
          navigator.navigate(AuditLogKey(projectId = event.projectId))
        }
        is ProjectDetailsEvent.CopyToClipboard -> {
          val clipboard = context.getSystemService(ClipboardManager::class.java)
          clipboard?.setPrimaryClip(ClipData.newPlainText("CoShare Invite Code", event.code))
        }
        is ProjectDetailsEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
      }
    }
  }

  ProjectDetailsScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    embedded = embedded,
    modifier = modifier,
  )
}

@Composable
fun InvitePartnersSheetHost(
  projectId: String,
  snackbarHostState: androidx.compose.material3.SnackbarHostState,
  onDismiss: () -> Unit,
  viewModel: ProjectDetailsViewModel = hiltViewModel(key = "invite-sheet:$projectId"),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  LaunchedEffect(projectId) {
    viewModel.load(projectId)
  }

  LaunchedEffect(projectId, viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is ProjectDetailsEvent.CopyToClipboard -> {
          val clipboard = context.getSystemService(ClipboardManager::class.java)
          clipboard?.setPrimaryClip(ClipData.newPlainText("CoShare Invite Code", event.code))
        }
        is ProjectDetailsEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
        ProjectDetailsEvent.NavigateBack -> onDismiss()
        ProjectDetailsEvent.NavigateHomeAfterLeave,
        is ProjectDetailsEvent.NavigateToEdit,
        is ProjectDetailsEvent.NavigateToRoles,
        is ProjectDetailsEvent.NavigateToAuditLog,
        -> Unit
      }
    }
  }

  val details = uiState.details ?: return
  com.raindropstudio.coshare.core.ui.theme.CoShareTheme(accentHex = details.colorHex) {
    InvitePartnersSheet(
      projectName = details.name,
      inviteCode = details.inviteCode,
      inviteCodeExpiresAt = details.inviteCodeExpiresAt,
      copiedCode = uiState.copiedCode,
      inviteEmail = uiState.inviteEmail,
      inviteEmailError = uiState.inviteEmailError?.asString(),
      inviteSentTo = uiState.inviteSentTo,
      invitePendingRegistration = uiState.invitePendingRegistration,
      invitedMembers = uiState.invitedMembers,
      pendingEmailInvites = uiState.pendingEmailInvites,
      canCancelEmailInvites = uiState.canCancelEmailInvites,
      removableMemberIds = uiState.removableMemberIds,
      isSubmitting = uiState.isSubmittingAction,
      onAction = viewModel::onAction,
      onDismiss = onDismiss,
    )

    val confirmDialog = uiState.pendingConfirmDialog
    if (confirmDialog != null &&
      (confirmDialog is ProjectDetailsDialog.RemoveMember || confirmDialog is ProjectDetailsDialog.CancelEmailInvite)
    ) {
      ProjectDetailsConfirmDialog(
        dialog = confirmDialog,
        projectName = details.name,
        onDismiss = { viewModel.onAction(ProjectDetailsAction.DismissDialog) },
        onConfirm = { viewModel.onAction(ProjectDetailsAction.ConfirmDialog) },
      )
    }
  }
}
