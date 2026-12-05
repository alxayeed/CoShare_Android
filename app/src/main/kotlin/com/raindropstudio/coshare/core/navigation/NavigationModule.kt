package com.raindropstudio.coshare.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.raindropstudio.coshare.BuildConfig
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.LocalWindowSizeClass
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object NavigationModule {

  @Provides
  fun provideStartDestination(): NavKey = AuthKey

  @IntoSet
  @Provides
  fun provideFoundationBootstrapEntry(): EntryProviderInstaller = {
    entry<AuthKey> {
      FoundationBootstrapShell()
    }
  }
}

@Composable
private fun FoundationBootstrapShell() {
  val colors = CoShareTheme.colors
  val widthClass = LocalWindowSizeClass.current.widthSizeClass

  CoShareAdaptiveContainer {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .background(brush = colors.brandGradient, shape = RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_coshare_logo),
          contentDescription = stringResource(R.string.app_name),
          tint = Color.White,
          modifier = Modifier.size(36.dp),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = colors.textPrimary,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "Shared venture accounting · ${widthClass.toString().substringAfterLast('.')}",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )

      Spacer(modifier = Modifier.height(24.dp))

      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Target Environment",
              style = MaterialTheme.typography.labelMedium,
              color = colors.textMuted,
            )
            Text(
              text = BuildConfig.COSHARE_TARGET.uppercase(),
              style = CoShareTextStyles.monoCode,
              color = colors.brandPrimary,
            )
          }
          CoShareDivider()
          Text(
            text = BuildConfig.API_BASE_URL,
            style = CoShareTextStyles.monoCode,
            color = colors.textPrimary,
          )
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun FoundationBootstrapShellPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      FoundationBootstrapShell()
    }
  }
}
