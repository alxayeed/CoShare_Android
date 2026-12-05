package com.raindropstudio.coshare.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.navigation.CreateEditProjectKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.InvitePreviewKey
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey
import com.raindropstudio.coshare.core.navigation.ProjectDetailsKey
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.MoneyText
import com.raindropstudio.coshare.core.ui.component.MoneyTone
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.feature.home.invite.InvitePreviewRoute
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.multibindings.IntoSet
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

@Module
@InstallIn(ActivityRetainedComponent::class)
object HomeNavigationModule {

  @IntoSet
  @Provides
  fun provideHomeEntries(navigator: Navigator): EntryProviderInstaller = {
    entry<HomeKey> {
      HomeRoute(navigator = navigator)
    }

    entry<InvitePreviewKey> { key ->
      InvitePreviewRoute(
        inviteCode = key.code,
        projectId = key.projectId,
        navigator = navigator,
      )
    }

    entry<ProjectDashboardKey> { key ->
      ProjectOverviewBridgeRoute(
        projectId = key.projectId,
        navigator = navigator,
      )
    }
  }
}

@HiltViewModel
class ProjectOverviewBridgeViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
) : ViewModel() {
  fun observeProject(projectId: String): Flow<ProjectOverview?> =
    projectRepository.observeProjectOverview(projectId)
}

@Composable
private fun ProjectOverviewBridgeRoute(
  projectId: String,
  navigator: Navigator,
  viewModel: ProjectOverviewBridgeViewModel = hiltViewModel(),
) {
  val project by viewModel.observeProject(projectId).collectAsStateWithLifecycle(initialValue = null)

  CoShareTheme(accentHex = project?.colorHex) {
    val colors = CoShareTheme.colors
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(colors.canvas),
    ) {
      CoShareTopAppBar(
        title = project?.name ?: stringResource(R.string.app_name),
        subtitle = project?.let {
          "${stringResource(R.string.home_partners_count, it.memberCount)} · ${it.roleName}"
        },
        onBackClick = { navigator.goBack() },
        backLabel = stringResource(R.string.common_back),
      )

      CoShareAdaptiveContainer(
        maxContentWidth = 680.dp,
        modifier = Modifier.weight(1f),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (project != null) {
            val activeProject = project!!
            CoShareCard(modifier = Modifier.fillMaxWidth()) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = stringResource(R.string.home_vault_balance),
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.textMuted,
                )
                MoneyText(
                  amount = activeProject.vaultBalance,
                  currencyCode = activeProject.currency,
                  style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                  text = stringResource(R.string.home_your_net_share),
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.textMuted,
                )
                MoneyText(
                  amount = activeProject.myNetPosition,
                  currencyCode = activeProject.currency,
                  tone = MoneyTone.PROJECT_ACCENT,
                  style = MaterialTheme.typography.titleMedium,
                )
              }
            }

            CoSharePrimaryButton(
              text = stringResource(R.string.details_open_settings),
              onClick = { navigator.navigate(ProjectDetailsKey(projectId = projectId)) },
              useProjectAccent = true,
              modifier = Modifier.fillMaxWidth(),
            )

            CoShareOutlinedButton(
              onClick = { navigator.navigate(CreateEditProjectKey(projectId = projectId)) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = stringResource(R.string.create_project_title_edit),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}
