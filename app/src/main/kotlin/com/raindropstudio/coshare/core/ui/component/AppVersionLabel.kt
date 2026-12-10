package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.raindropstudio.coshare.BuildConfig
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

/** "Version 0.1.0 (build 3)": small and quiet, so testers can say exactly which build they are on. */
@Composable
fun AppVersionLabel(modifier: Modifier = Modifier) {
  Text(
    text = stringResource(R.string.app_version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
    style = MaterialTheme.typography.labelSmall,
    color = CoShareTheme.colors.textSubtle,
    textAlign = TextAlign.Center,
    modifier = modifier.fillMaxWidth(),
  )
}
