package com.raindropstudio.coshare.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.BuildConfig
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.repository.AuthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.multibindings.IntoSet
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class HomeSessionViewModel @Inject constructor(
  private val authRepository: AuthRepository,
) : ViewModel() {
  val authState: StateFlow<AuthState> = authRepository.authState

  fun signOut() {
    viewModelScope.launch {
      authRepository.signOut()
    }
  }
}

@Module
@InstallIn(ActivityRetainedComponent::class)
object HomePlaceholderModule {

  @IntoSet
  @Provides
  fun provideHomeEntry(): EntryProviderInstaller = {
    entry<HomeKey> {
      HomeSessionPlaceholderRoute()
    }
  }
}

@Composable
private fun HomeSessionPlaceholderRoute(
  viewModel: HomeSessionViewModel = hiltViewModel(),
) {
  val authState by viewModel.authState.collectAsStateWithLifecycle()
  val user = (authState as? AuthState.Authenticated)?.user
  val colors = CoShareTheme.colors

  CoShareAdaptiveContainer {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = colors.textPrimary,
      )

      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.home_signed_in_as),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
          Text(
            text = user?.fullName ?: "",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
          )
          if (!user?.email.isNullOrBlank()) {
            Text(
              text = user?.email.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${BuildConfig.COSHARE_TARGET.uppercase()} · ${BuildConfig.API_BASE_URL}",
            style = CoShareTextStyles.monoCode,
            color = colors.brandPrimary,
          )
        }
      }

      CoShareOutlinedButton(
        onClick = viewModel::signOut,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(R.string.home_sign_out),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
