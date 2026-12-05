package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.SyncStatus

@Composable
fun SyncStatusBadge(
  status: SyncStatus,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val (label, bg, fg) = when (status) {
    SyncStatus.QUEUED -> Triple(
      stringResource(R.string.sync_status_queued),
      colors.warningSoft,
      colors.warning,
    )
    SyncStatus.UPLOADING_PHOTO -> Triple(
      stringResource(R.string.sync_status_uploading_photo),
      colors.project.primarySoft,
      colors.project.primaryText,
    )
    SyncStatus.SYNCING -> Triple(
      stringResource(R.string.sync_status_syncing),
      colors.positiveSoft,
      colors.positive,
    )
    SyncStatus.HELD_FOR_APPROVAL -> Triple(
      stringResource(R.string.sync_status_held),
      colors.warningSoft,
      colors.warning,
    )
    SyncStatus.FAILED -> Triple(
      stringResource(R.string.sync_status_failed),
      colors.negativeSoft,
      colors.negative,
    )
    SyncStatus.SYNCED -> return
  }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@PreviewLightDark
@Composable
private fun SyncStatusBadgePreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      Row(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SyncStatusBadge(SyncStatus.QUEUED)
        SyncStatusBadge(SyncStatus.UPLOADING_PHOTO)
        SyncStatusBadge(SyncStatus.HELD_FOR_APPROVAL)
      }
    }
  }
}
