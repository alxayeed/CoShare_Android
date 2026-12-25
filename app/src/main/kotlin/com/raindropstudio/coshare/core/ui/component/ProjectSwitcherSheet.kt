package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.buildProjectColorScheme
import com.raindropstudio.coshare.core.ui.theme.tabular

@Immutable
data class ProjectSwitcherItem(
  val id: String,
  val name: String,
  val accentHex: String?,
  val coverPhotoUrl: String? = null,
  val partnerCount: Int = 1,
  val roleLabel: String = "",
  val balanceFormatted: String = "",
  val isSelected: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSwitcherSheet(
  projects: List<ProjectSwitcherItem>,
  onSelectProject: (String) -> Unit,
  onOpenProjectDetails: () -> Unit,
  onCreateProject: () -> Unit,
  onDismiss: () -> Unit,
  showAllProjectsOption: Boolean = false,
  isAllProjectsSelected: Boolean = false,
  allProjectsSubtitle: String? = null,
  onSelectAllProjects: (() -> Unit)? = null,
  subtitleOverride: String? = null,
  showDetailsButton: Boolean = true,
) {
  val colors = CoShareTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.canvas,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 10.dp, bottom = 8.dp)
          .width(38.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(colors.textSubtle.copy(alpha = 0.35f)),
      )
    },
  ) {
    CoShareInheritFontScale {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp)
          .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.dashboard_switcher_title),
              style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
              ),
              color = colors.textPrimary,
            )
            Text(
              text = subtitleOverride ?: pluralStringResource(
                R.plurals.home_active_projects_count,
                projects.size,
                projects.size,
              ),
              style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
              color = colors.textMuted,
            )
          }
          CoShareCircleIconButton(
            onClick = onDismiss,
            contentDescription = stringResource(R.string.common_close),
            iconRes = R.drawable.ic_v2_x,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (showAllProjectsOption && onSelectAllProjects != null) {
            Surface(
              onClick = onSelectAllProjects,
              shape = RoundedCornerShape(20.dp),
              color = if (isAllProjectsSelected) colors.brandSoft else colors.card,
              border = BorderStroke(
                width = 1.dp,
                color = if (isAllProjectsSelected) colors.brandPrimary.copy(alpha = 0.4f) else colors.cardBorder,
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
              ) {
                Box(
                  modifier = Modifier
                    .width(46.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.brandGradient),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    painter = painterResource(R.drawable.ic_v2_home),
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.all_projects_label),
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontSize = 13.5.sp,
                      fontWeight = if (isAllProjectsSelected) FontWeight.ExtraBold else FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = allProjectsSubtitle ?: stringResource(R.string.all_projects_switcher_sub),
                    style = MaterialTheme.typography.bodyMedium.tabular().copy(fontSize = 11.sp),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (isAllProjectsSelected) {
                  Icon(
                    painter = painterResource(R.drawable.ic_v2_check),
                    contentDescription = null,
                    tint = colors.brandPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                } else {
                  Icon(
                    painter = painterResource(R.drawable.ic_v2_chev_right),
                    contentDescription = null,
                    tint = colors.textSubtle,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }

          projects.forEach { item ->
            val scheme = buildProjectColorScheme(item.accentHex, colors.isDark)
            Surface(
              onClick = { onSelectProject(item.id) },
              shape = RoundedCornerShape(20.dp),
              color = if (item.isSelected) scheme.primarySoft else colors.card,
              border = BorderStroke(
                width = 1.dp,
                color = if (item.isSelected) scheme.primaryBorder else colors.cardBorder,
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
              ) {
                Box(
                  modifier = Modifier
                    .width(46.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(scheme.heroGradient),
                ) {
                  CoShareTheme(accentHex = item.accentHex) {
                    ProjectCoverArtwork(
                      photoModel = item.coverPhotoUrl,
                      modifier = Modifier
                        .width(46.dp)
                        .height(36.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontSize = 13.5.sp,
                      fontWeight = if (item.isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = listOfNotNull(
                      item.balanceFormatted.takeIf { it.isNotBlank() },
                      pluralStringResource(
                        R.plurals.common_partners_count,
                        item.partnerCount,
                        item.partnerCount,
                      ),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium.tabular().copy(fontSize = 11.sp),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (item.isSelected) {
                  Icon(
                    painter = painterResource(R.drawable.ic_v2_check),
                    contentDescription = null,
                    tint = scheme.primaryText,
                    modifier = Modifier.size(16.dp),
                  )
                } else {
                  Icon(
                    painter = painterResource(R.drawable.ic_v2_chev_right),
                    contentDescription = null,
                    tint = colors.textSubtle,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }
        }

        CoShareDivider(modifier = Modifier.padding(top = 4.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (showDetailsButton) {
            CoShareSoftButton(
              text = stringResource(R.string.dashboard_switcher_details),
              onClick = {
                onDismiss()
                onOpenProjectDetails()
              },
              modifier = Modifier.weight(1f),
            )
          }
          CoSharePrimaryButton(
            text = stringResource(R.string.dashboard_switcher_new),
            onClick = {
              onDismiss()
              onCreateProject()
            },
            useProjectAccent = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
fun ProjectSwitcherTrigger(
  projectName: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 4.dp, vertical = 2.dp),
    horizontalAlignment = Alignment.Start,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(15.dp)
          .background(colors.project.primarySoft, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(9.dp)
            .background(colors.project.primary, CircleShape),
        )
      }
      Text(
        text = projectName,
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 14.5.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (-0.02).em,
        ),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      Icon(
        painter = painterResource(R.drawable.ic_v2_chev_down),
        contentDescription = stringResource(R.string.dashboard_switcher_title),
        tint = colors.textSubtle,
        modifier = Modifier.size(12.dp),
      )
    }
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
      ),
      color = colors.textMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(start = 21.dp),
    )
  }
}

@Composable
fun ProfileAvatarButton(
  name: String,
  avatarUrl: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val label = stringResource(R.string.settings_title)
  Box(
    modifier = modifier
      .clip(CircleShape)
      .clickable(role = Role.Button, onClick = onClick)
      .semantics { contentDescription = label },
  ) {
    PartnerAvatar(
      name = name,
      avatarUrl = avatarUrl,
      size = 36.dp,
      backgroundBrush = CoShareTheme.colors.brandGradient,
    )
  }
}
