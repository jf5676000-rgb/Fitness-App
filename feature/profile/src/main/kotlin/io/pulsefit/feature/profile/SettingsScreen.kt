package io.pulsefit.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.designsystem.components.DestructiveButton
import io.pulsefit.designsystem.components.ListRow
import io.pulsefit.designsystem.components.PfBadge
import io.pulsefit.designsystem.components.PfConfirmDialog
import io.pulsefit.designsystem.components.PfDivider
import io.pulsefit.designsystem.components.SectionHeader
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType
import io.pulsefit.domain.model.UnitSystem

/**
 * Écran 6 — Réglages.
 * Avatar, name and Premium badge (text ≥ 12sp), then the rows, then a red-outlined
 * DestructiveButton with a confirmation dialog. "Se déconnecter" is red, never
 * orange as in the mock. Account deletion lives in the same destructive area.
 */
@Composable
fun SettingsScreen(
    onOpenNotifications: () -> Unit,
    onOpenAccount: () -> Unit,
    onSignedOut: () -> Unit,
    onAccountDeleted: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxWidth().background(PfColors.Background),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
    ) {
        item("title") {
            Text(
                text = stringResource(R.string.settings_title).uppercase(),
                style = PfType.overline,
                color = PfColors.TextSecondary,
                modifier = Modifier.padding(horizontal = PfThemeTokens.spacing.l),
            )
        }
        item("profile") { ProfileHeader(state) }
        item("rows-account") {
            Column(
                Modifier
                    .padding(horizontal = PfThemeTokens.spacing.l)
                    .background(PfColors.Surface, RoundedCornerShape(16.dp)),
            ) {
                ListRow(
                    title = stringResource(R.string.settings_account),
                    subtitle = state.profile.email ?: stringResource(R.string.settings_account_anonymous),
                    icon = PfIcons.Shield,
                    onClick = onOpenAccount,
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_notifications),
                    icon = PfIcons.Bell,
                    onClick = onOpenNotifications,
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_units),
                    subtitle = if (state.preferences.units == UnitSystem.Metric) {
                        stringResource(R.string.settings_metric)
                    } else {
                        stringResource(R.string.settings_imperial)
                    },
                    icon = PfIcons.Ruler,
                    onClick = {
                        viewModel.setUnits(
                            if (state.preferences.units == UnitSystem.Metric) UnitSystem.Imperial else UnitSystem.Metric,
                        )
                    },
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_appearance),
                    subtitle = stringResource(R.string.settings_appearance_value),
                    icon = PfIcons.Palette,
                    showChevron = false,
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_privacy),
                    icon = PfIcons.Shield,
                    onClick = viewModel::openPrivacyPolicy,
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_language),
                    subtitle = if (state.preferences.language == "en") {
                        stringResource(R.string.settings_language_en)
                    } else {
                        stringResource(R.string.settings_language_fr)
                    },
                    icon = PfIcons.Globe,
                    onClick = {
                        viewModel.setLanguage(if (state.preferences.language == "en") "fr" else "en")
                    },
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_devices),
                    subtitle = if (state.preferences.healthConnectConnected) {
                        stringResource(R.string.settings_devices_connected)
                    } else {
                        stringResource(R.string.settings_devices_missing)
                    },
                    icon = PfIcons.Watch,
                    onClick = viewModel::openSystemHealthConnectSettings,
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_data),
                    subtitle = stringResource(R.string.settings_data_value),
                    icon = PfIcons.Download,
                    onClick = viewModel::openPrivacyPolicy,
                )
                PfDivider()
                ListRow(
                    title = stringResource(R.string.settings_about),
                    subtitle = stringResource(R.string.settings_about_value, state.appVersion),
                    icon = PfIcons.Info,
                    showChevron = false,
                )
            }
        }
        item("danger") {
            Column(
                Modifier.padding(horizontal = PfThemeTokens.spacing.l),
                verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s),
            ) {
                SectionHeader(title = stringResource(R.string.settings_privacy))
                DestructiveButton(
                    text = stringResource(R.string.settings_sign_out),
                    onClick = viewModel::requestSignOut,
                    icon = PfIcons.Logout,
                )
                DestructiveButton(
                    text = stringResource(R.string.settings_delete_account),
                    onClick = viewModel::requestDeleteAccount,
                )
            }
        }
        item("spacer") { Spacer(Modifier.height(PfThemeTokens.spacing.xl)) }
    }

    if (state.showSignOutDialog) {
        PfConfirmDialog(
            title = stringResource(R.string.settings_sign_out_title),
            message = stringResource(R.string.settings_sign_out_message),
            confirmLabel = stringResource(R.string.settings_sign_out_confirm),
            dismissLabel = stringResource(R.string.settings_cancel),
            onConfirm = {
                viewModel.confirmSignOut()
                onSignedOut()
            },
            onDismiss = viewModel::dismissSignOut,
        )
    }
    if (state.showDeleteAccountDialog) {
        PfConfirmDialog(
            title = stringResource(R.string.settings_delete_title),
            message = stringResource(R.string.settings_delete_message),
            confirmLabel = stringResource(R.string.settings_delete_confirm),
            dismissLabel = stringResource(R.string.settings_cancel),
            onConfirm = { viewModel.confirmDeleteAccount(onAccountDeleted) },
            onDismiss = viewModel::dismissDeleteAccount,
        )
    }
}

@Composable
private fun ProfileHeader(state: SettingsUiState) {
    Row(
        modifier = Modifier
            .padding(horizontal = PfThemeTokens.spacing.l)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(PfColors.SurfaceElevated)
                .semantics { contentDescription = "Avatar de ${state.profile.displayName}" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = state.profile.initials,
                style = PfType.title,
                color = PfColors.TextPrimary,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = state.profile.displayName,
                style = PfType.title,
                color = PfColors.TextPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.profile.premium) {
                    PfBadge(text = stringResource(R.string.settings_premium), color = PfColors.Accent)
                } else {
                    PfBadge(
                        text = stringResource(R.string.settings_premium),
                        color = PfColors.SurfaceElevated,
                        contentColor = PfColors.TextSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = state.profile.email.orEmpty(),
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
