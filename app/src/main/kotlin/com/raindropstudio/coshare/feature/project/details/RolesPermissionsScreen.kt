package com.raindropstudio.coshare.feature.project.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareSegmentedControl
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.SegmentItem
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.PermissionInfo
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectRole

@Composable
fun RolesPermissionsScreen(
  uiState: RolesPermissionsUiState,
  onAction: (RolesPermissionsAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors
    val selectedRole = uiState.selectedRole

    Column(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas),
    ) {
      CoShareTopAppBar(
        title = stringResource(R.string.roles_title),
        onBackClick = { onAction(RolesPermissionsAction.Back) },
        backLabel = stringResource(R.string.common_back),
      )

      CoShareAdaptiveContainer(
        maxContentWidth = 680.dp,
        modifier = Modifier.weight(1f),
      ) {
        when {
          uiState.isLoading && uiState.roles.isEmpty() -> {
            RolesSkeleton(
              modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            )
          }

          uiState.errorMessage != null && uiState.roles.isEmpty() -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            ) {
              EmptyStateView(
                title = stringResource(R.string.roles_title),
                message = uiState.errorMessage.asString(),
                actionLabel = stringResource(R.string.common_retry),
                onAction = { onAction(RolesPermissionsAction.Retry) },
                useProjectAccent = true,
              )
            }
          }

          selectedRole != null -> {
            val segmentItems = uiState.roles.map { role ->
              SegmentItem(key = role.id, label = role.name)
            }
            val roleDescription = when {
              selectedRole.name.equals("Organizer", ignoreCase = true) -> {
                stringResource(R.string.roles_desc_organizer)
              }
              selectedRole.name.equals("Partner", ignoreCase = true) -> {
                stringResource(R.string.roles_desc_partner)
              }
              else -> stringResource(R.string.roles_desc_custom, selectedRole.name)
            }

            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              if (segmentItems.size > 1) {
                CoShareSegmentedControl(
                  items = segmentItems,
                  selectedKey = selectedRole.id,
                  onSelect = { roleId -> onAction(RolesPermissionsAction.SelectRole(roleId)) },
                  useProjectAccent = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }

              Text(
                text = roleDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
              )

              CoShareCard(modifier = Modifier.fillMaxWidth()) {
                uiState.allPermissions.forEachIndexed { index, perm ->
                  if (index > 0) CoShareDivider()
                  val enabled = perm.key in selectedRole.permissions
                  PermissionRow(permission = perm, enabled = enabled)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionRow(
  permission: PermissionInfo,
  enabled: Boolean,
) {
  val colors = CoShareTheme.colors
  CoShareAdaptiveSpaceBetween(
    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    verticalSpacing = 6.dp,
    alignTrailingToEndWhenWrapped = true,
    leading = {
      Column {
        Text(
          text = permission.description,
          style = MaterialTheme.typography.labelLarge,
          color = colors.textPrimary,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = permission.key,
          style = CoShareTextStyles.monoCode,
          color = colors.textSubtle,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    trailing = {
      Surface(
        shape = RoundedCornerShape(50),
        color = if (enabled) colors.project.primarySoft else colors.surfaceSoft,
      ) {
        Text(
          text = stringResource(
            if (enabled) R.string.roles_badge_allowed else R.string.roles_badge_restricted,
          ),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = if (enabled) colors.project.primaryText else colors.textSubtle,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    },
  )
}

@Composable
private fun RolesSkeleton(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    ShimmerBox(modifier = Modifier.fillMaxWidth().height(42.dp))
    ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(16.dp))
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        repeat(6) {
          ShimmerBox(modifier = Modifier.fillMaxWidth().height(32.dp))
        }
      }
    }
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

@PreviewLightDark
@Composable
private fun RolesPermissionsScreenPreview() {
  val allPermissions = listOf(
    PermissionInfo(ProjectPermissionKey.ENTRY_CREATE_VAULT, "Post Vault Expenses & Deposits", "ledger"),
    PermissionInfo(ProjectPermissionKey.ENTRY_CREATE_PERSONAL, "Post Out-of-Pocket & Held Cash", "ledger"),
    PermissionInfo(ProjectPermissionKey.ENTRY_REVERSE_OWN, "Reverse Own Entries", "ledger"),
    PermissionInfo(ProjectPermissionKey.CHAT_SEND, "Project Chat & Audit View", "chat"),
    PermissionInfo(ProjectPermissionKey.MEMBER_INVITE, "Invite & Approve Partners", "member"),
    PermissionInfo(ProjectPermissionKey.CAPITAL_CALL_MANAGE, "Create / Close Collection Rounds", "ledger"),
    PermissionInfo(ProjectPermissionKey.ENTRY_DISTRIBUTE, "Distribute Profit from Vault", "ledger"),
    PermissionInfo(ProjectPermissionKey.PROJECT_UPDATE, "Edit Theme, Cover & Archive", "project"),
  )
  val roles = listOf(
    ProjectRole(
      id = "r-org",
      name = "Organizer",
      isSystemDefault = true,
      permissions = allPermissions.map { it.key }.toSet(),
    ),
    ProjectRole(
      id = "r-part",
      name = "Partner",
      isSystemDefault = true,
      permissions = setOf(
        ProjectPermissionKey.ENTRY_CREATE_VAULT,
        ProjectPermissionKey.ENTRY_CREATE_PERSONAL,
        ProjectPermissionKey.ENTRY_REVERSE_OWN,
        ProjectPermissionKey.CHAT_SEND,
      ),
    ),
  )
  CoShareTheme {
    RolesPermissionsScreen(
      uiState = RolesPermissionsUiState(
        isLoading = false,
        colorHex = "#0891B2",
        roles = roles,
        allPermissions = allPermissions,
        selectedRoleId = "r-part",
      ),
      onAction = {},
    )
  }
}
