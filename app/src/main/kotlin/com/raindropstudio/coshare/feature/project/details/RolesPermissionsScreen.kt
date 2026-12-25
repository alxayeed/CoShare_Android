package com.raindropstudio.coshare.feature.project.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDangerButton
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareSegmentedControl
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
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
        trailingContent = {
          if (uiState.canManageRoles) {
            Text(
              text = stringResource(R.string.roles_new_role_cta),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = colors.project.primaryText,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                  enabled = !uiState.isSaving,
                  role = Role.Button,
                  onClick = { onAction(RolesPermissionsAction.OpenCreateDialog(true)) },
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        },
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
            val isOrganizerRole = selectedRole.name.equals("Organizer", ignoreCase = true)
            val canEditSelectedRole = uiState.canManageRoles && !isOrganizerRole
            val roleDescription = when {
              isOrganizerRole -> {
                stringResource(R.string.roles_desc_organizer)
              }
              selectedRole.name.equals("Partner", ignoreCase = true) -> {
                stringResource(R.string.roles_desc_partner)
              }
              selectedRole.name.equals("Viewer", ignoreCase = true) -> {
                stringResource(R.string.roles_desc_viewer)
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

              CoShareCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                  modifier = Modifier.padding(15.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = selectedRole.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.ExtraBold,
                      color = colors.textPrimary,
                    )
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = if (isOrganizerRole) colors.project.primarySoft else colors.surfaceSoft,
                    ) {
                      Text(
                        text = if (isOrganizerRole) "Full access" else "Everyday access",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isOrganizerRole) colors.project.primaryText else colors.textMuted,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                      )
                    }
                  }
                  Text(
                    text = roleDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                  )
                  if (uiState.canManageRoles && isOrganizerRole) {
                    Text(
                      text = stringResource(R.string.roles_locked_notice),
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.textSubtle,
                    )
                  }
                }
              }

              CoShareCard(modifier = Modifier.fillMaxWidth()) {
                uiState.allPermissions.forEachIndexed { index, perm ->
                  if (index > 0) CoShareDivider()
                  val enabled = perm.key in selectedRole.permissions
                  val editable = canEditSelectedRole && perm.key != ProjectPermissionKey.PROJECT_TRANSFER_OWNERSHIP
                  PermissionRow(
                    permission = perm,
                    enabled = enabled,
                    editable = editable,
                    isSaving = uiState.isSaving,
                    onToggle = { next ->
                      onAction(RolesPermissionsAction.TogglePermission(perm.key, next))
                    },
                  )
                }
              }

              if (canEditSelectedRole && !selectedRole.isSystemDefault) {
                CoShareDangerButton(
                  text = stringResource(R.string.roles_delete_cta),
                  onClick = { onAction(RolesPermissionsAction.OpenDeleteConfirm(true)) },
                  enabled = !uiState.isSaving,
                  modifier = Modifier.fillMaxWidth(),
                )
              }

              if (uiState.canManageRoles) {
                Text(
                  text = "Every role change is logged in Activity History.",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.textSubtle,
                  textAlign = TextAlign.Center,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 6.dp),
                )
              }
            }
          }
        }
      }
    }
    if (uiState.showCreateDialog) {
      AlertDialog(
        onDismissRequest = { onAction(RolesPermissionsAction.OpenCreateDialog(false)) },
        containerColor = colors.card,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textMuted,
        title = {
          Text(
            text = stringResource(R.string.roles_new_dialog_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          CoShareTextField(
            label = stringResource(R.string.roles_new_name_label),
            value = uiState.newRoleName,
            onValueChange = { onAction(RolesPermissionsAction.UpdateNewRoleName(it)) },
            placeholder = stringResource(R.string.roles_new_name_placeholder),
            errorText = uiState.newRoleError?.asString(),
            isRequired = true,
          )
        },
        confirmButton = {
          CoSharePrimaryButton(
            text = stringResource(R.string.roles_create_confirm),
            onClick = { onAction(RolesPermissionsAction.SubmitCreateRole) },
            useProjectAccent = true,
            isLoading = uiState.isSaving,
          )
        },
        dismissButton = {
          TextButton(onClick = { onAction(RolesPermissionsAction.OpenCreateDialog(false)) }) {
            Text(
              text = stringResource(R.string.common_cancel),
              style = MaterialTheme.typography.labelLarge,
              color = colors.textMuted,
            )
          }
        },
      )
    }

    if (uiState.showDeleteConfirm && selectedRole != null) {
      AlertDialog(
        onDismissRequest = { onAction(RolesPermissionsAction.OpenDeleteConfirm(false)) },
        containerColor = colors.card,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textMuted,
        title = {
          Text(
            text = stringResource(R.string.roles_delete_title, selectedRole.name),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          Text(
            text = stringResource(R.string.roles_delete_body),
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        confirmButton = {
          CoShareDangerButton(
            text = stringResource(R.string.summary_round_delete_confirm),
            onClick = { onAction(RolesPermissionsAction.ConfirmDeleteRole) },
            enabled = !uiState.isSaving,
          )
        },
        dismissButton = {
          TextButton(onClick = { onAction(RolesPermissionsAction.OpenDeleteConfirm(false)) }) {
            Text(
              text = stringResource(R.string.common_cancel),
              style = MaterialTheme.typography.labelLarge,
              color = colors.textMuted,
            )
          }
        },
      )
    }
  }
}

@Composable
private fun PermissionRow(
  permission: PermissionInfo,
  enabled: Boolean,
  editable: Boolean = false,
  isSaving: Boolean = false,
  onToggle: (Boolean) -> Unit = {},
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
      if (editable) {
        Switch(
          checked = enabled,
          onCheckedChange = onToggle,
          enabled = !isSaving,
          colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = colors.project.primary,
            uncheckedThumbColor = colors.textMuted,
            uncheckedTrackColor = colors.surfaceSoft,
            uncheckedBorderColor = colors.surfaceBorder,
          ),
        )
      } else {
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
