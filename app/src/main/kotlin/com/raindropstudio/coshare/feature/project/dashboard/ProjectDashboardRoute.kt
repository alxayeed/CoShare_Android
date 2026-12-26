package com.raindropstudio.coshare.feature.project.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.AddEditEntryKey
import com.raindropstudio.coshare.core.navigation.CreateEditProjectKey
import com.raindropstudio.coshare.core.navigation.EntryDetailKey
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectChatKey
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey
import com.raindropstudio.coshare.core.navigation.ProjectDetailsKey
import com.raindropstudio.coshare.core.navigation.SettingsKey
import com.raindropstudio.coshare.feature.project.details.InvitePartnersSheetHost

@Composable
fun ProjectDashboardRoute(
  projectId: String,
  initialTab: String,
  navigator: Navigator,
  modifier: Modifier = Modifier,
  viewModel: ProjectDashboardViewModel = hiltViewModel<ProjectDashboardViewModel, ProjectDashboardViewModel.Factory>(
    key = "dashboard:$projectId",
  ) { factory ->
    factory.create(projectId = projectId, initialTab = initialTab)
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current
  var appliedInitialTab by rememberSaveable(projectId) { mutableStateOf(initialTab) }
  var showInvitePartnersSheet by rememberSaveable(projectId) { mutableStateOf(false) }

  LaunchedEffect(initialTab) {
    if (initialTab != appliedInitialTab) {
      appliedInitialTab = initialTab
      val targetTab = DashboardTab.fromKey(initialTab)
      if (targetTab == DashboardTab.PEOPLE) {
        viewModel.onAction(ProjectDashboardAction.SelectPeopleTab(PeopleTab.fromDashboardKey(initialTab)))
      }
      viewModel.onAction(ProjectDashboardAction.SelectTab(targetTab))
    }
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAction(ProjectDashboardAction.ScreenResumed)
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is ProjectDashboardEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
        is ProjectDashboardEvent.NavigateToSettings -> {
          navigator.navigate(ProjectDetailsKey(projectId = event.projectId))
        }
        is ProjectDashboardEvent.NavigateToInvitePartners -> {
          showInvitePartnersSheet = true
        }
        ProjectDashboardEvent.NavigateToUserSettings -> {
          navigator.navigate(SettingsKey)
        }
        is ProjectDashboardEvent.NavigateToEditProject -> {
          navigator.navigate(CreateEditProjectKey(projectId = event.projectId))
        }
        is ProjectDashboardEvent.NavigateToProject -> {
          navigator.replaceTop(
            ProjectDashboardKey(
              projectId = event.projectId,
              initialTab = event.initialTab,
            ),
          )
        }
        ProjectDashboardEvent.NavigateToAllProjects -> {
          navigator.replaceAll(HomeKey)
        }
        ProjectDashboardEvent.NavigateToCreateProject -> {
          navigator.navigate(CreateEditProjectKey())
        }
        is ProjectDashboardEvent.NavigateToChat -> {
          navigator.navigate(ProjectChatKey(projectId = event.projectId))
        }
        is ProjectDashboardEvent.NavigateToAddEntry -> {
          navigator.navigate(
            AddEditEntryKey(
              projectId = event.projectId,
              initialEntryType = event.initialType,
              initialAmount = event.initialAmount,
              initialRoundId = event.initialRoundId,
              initialTargetKey = event.initialTargetKey,
              lockTarget = event.lockTarget,
              payDueMode = event.payDueMode,
            ),
          )
        }
        is ProjectDashboardEvent.NavigateToEntryDetail -> {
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

  val handleBack: () -> Unit = {
    if (uiState.roundDetailsId != null) {
      viewModel.onAction(ProjectDashboardAction.DismissRoundDetails)
    } else if (uiState.activeTab != DashboardTab.SUMMARY) {
      viewModel.onAction(ProjectDashboardAction.SelectTab(DashboardTab.SUMMARY))
    } else {
      navigator.goBack()
    }
  }

  BackHandler(enabled = uiState.roundDetailsId != null || uiState.activeTab != DashboardTab.SUMMARY) {
    if (uiState.roundDetailsId != null) {
      viewModel.onAction(ProjectDashboardAction.DismissRoundDetails)
    } else {
      viewModel.onAction(ProjectDashboardAction.SelectTab(DashboardTab.SUMMARY))
    }
  }

  ProjectDashboardScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    onBackClick = handleBack,
    snackbarHostState = snackbarHostState,
    modifier = modifier,
  )

  if (showInvitePartnersSheet) {
    InvitePartnersSheetHost(
      projectId = projectId,
      snackbarHostState = snackbarHostState,
      onDismiss = { showInvitePartnersSheet = false },
    )
  }
}
