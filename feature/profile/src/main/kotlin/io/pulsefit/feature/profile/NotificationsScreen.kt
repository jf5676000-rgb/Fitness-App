package io.pulsefit.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.PermissionRationale
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.PfDivider
import io.pulsefit.designsystem.components.SecondaryButton
import io.pulsefit.designsystem.components.ToggleRow
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType
import io.pulsefit.domain.repository.NotificationKey

/**
 * Écran 12 — Notifications.
 * Four switches, adjustable silence hours, an explicit POST_NOTIFICATIONS rationale
 * (requested here, on user action — never at cold launch) and "Tout marquer comme
 * lu" as a SecondaryButton.
 */
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.notifications_title), onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PfThemeTokens.spacing.l),
            verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
        ) {
            if (state.showPermissionRationale) {
                PermissionRationale(
                    title = stringResource(R.string.notifications_permission_title),
                    message = stringResource(R.string.notifications_permission_message),
                    primaryLabel = stringResource(R.string.notifications_permission_action),
                    onPrimary = {
                        viewModel.requestPermission(onRequestNotificationPermission)
                    },
                    secondaryLabel = stringResource(R.string.notifications_open_settings),
                    onSecondary = { },
                )
            }
            PfCard(contentPadding = 0.dp) {
                ToggleRow(
                    title = stringResource(R.string.notifications_activity),
                    subtitle = stringResource(R.string.notifications_activity_sub),
                    checked = state.preferences.notifyActivityReminders,
                    onCheckedChange = { viewModel.setToggle(NotificationKey.ActivityReminders, it) },
                )
                PfDivider()
                ToggleRow(
                    title = stringResource(R.string.notifications_goals),
                    subtitle = stringResource(R.string.notifications_goals_sub),
                    checked = state.preferences.notifyGoals,
                    onCheckedChange = { viewModel.setToggle(NotificationKey.Goals, it) },
                )
                PfDivider()
                ToggleRow(
                    title = stringResource(R.string.notifications_heart),
                    subtitle = stringResource(
                        R.string.notifications_threshold,
                        state.preferences.heartRateAlertThreshold,
                    ),
                    checked = state.preferences.notifyHeartRateAlerts,
                    onCheckedChange = { viewModel.setToggle(NotificationKey.HeartRateAlerts, it) },
                )
                PfDivider()
                ToggleRow(
                    title = stringResource(R.string.notifications_sleep),
                    subtitle = stringResource(R.string.notifications_sleep_sub),
                    checked = state.preferences.notifySleepReports,
                    onCheckedChange = { viewModel.setToggle(NotificationKey.SleepReports, it) },
                )
            }
            PfCard {
                Text(
                    text = stringResource(
                        R.string.notifications_silence,
                        state.preferences.silenceStartHour,
                        state.preferences.silenceEndHour,
                    ),
                    style = PfType.body,
                    color = PfColors.TextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.notifications_silence_sub),
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                )
            }
            SecondaryButton(
                text = stringResource(R.string.notifications_mark_read),
                onClick = viewModel::markAllRead,
            )
            if (state.markedAllRead) {
                Text(
                    text = stringResource(R.string.notifications_marked),
                    style = PfType.caption,
                    color = PfColors.Success,
                )
            }
            Spacer(Modifier.height(PfThemeTokens.spacing.xl))
        }
    }
}

/** Silence hours picker kept as its own composable for reuse in tests. */
@Composable
fun SilenceHoursRow(start: Int, end: Int, onChange: (Int, Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(PfColors.Surface, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.notifications_silence, start, end),
            style = PfType.label,
            color = PfColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = stringResource(R.string.notifications_silence_action),
            onClick = { onChange(if (start >= 23) 0 else start + 1, end) },
            modifier = Modifier.fillMaxWidth(0.4f),
        )
    }
}
