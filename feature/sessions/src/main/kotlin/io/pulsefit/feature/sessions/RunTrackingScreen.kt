package io.pulsefit.feature.sessions

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.PfConfirmDialog
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.components.pfClickable
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Écran 8 — Course en cours.
 * GPS state, huge chrono, distance / pace / heart rate / calories, a 72dp round
 * Pause/Resume in the centre, a 56dp Stop with a confirmation dialog and a 56dp
 * screen-lock button. No dimension annotation is ever rendered (the mock showed
 * "72px"/"56px"). The screen stays awake for the whole session.
 */
@Composable
fun RunTrackingScreen(
    onBack: () -> Unit,
    onFinished: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RunTrackingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val view = LocalView.current

    // Keep the screen on for the entire session, release as soon as we leave.
    DisposableEffect(Unit) {
        val window = (view.context as? android.app.Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(Unit) { viewModel.start() }

    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.run_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 5)
            is LoadState.Error -> SkeletonLoader(lines = 2)
            is LoadState.Ready, is LoadState.Empty -> {
                val ui = (current as? LoadState.Ready)?.data
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = PfThemeTokens.spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GpsBadge(ui?.gps ?: GpsQuality.Searching)
                    Spacer(Modifier.height(PfThemeTokens.spacing.l))
                    Text(ui?.elapsed ?: "0:00:00", style = PfType.display, color = PfColors.TextPrimary, maxLines = 1)
                    Spacer(Modifier.height(PfThemeTokens.spacing.l))
                    Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
                        RunMetric(stringResource(R.string.run_distance), ui?.distance ?: "0 m", Modifier.weight(1f))
                        RunMetric(stringResource(R.string.run_pace), ui?.pace ?: "—", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(PfThemeTokens.spacing.s))
                    Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
                        RunMetric(stringResource(R.string.run_heart), ui?.heartRate ?: "—", Modifier.weight(1f))
                        RunMetric(stringResource(R.string.run_calories), ui?.calories ?: "0 kcal", Modifier.weight(1f))
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.xl),
                    ) {
                        LockButton(locked = ui?.screenLocked == true) { viewModel.toggleLock() }
                        Box(
                            Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(PfColors.Accent)
                                .pfClickable(
                                    onClickLabel = if (ui?.paused == true) {
                                        stringResource(R.string.run_resume)
                                    } else {
                                        stringResource(R.string.run_pause)
                                    },
                                    onClick = viewModel::togglePause,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (ui?.paused == true) PfIcons.Play else PfIcons.Pause,
                                contentDescription = if (ui?.paused == true) {
                                    stringResource(R.string.run_resume)
                                } else {
                                    stringResource(R.string.run_pause)
                                },
                                tint = PfColors.OnAccent,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        StopButton(onClick = viewModel::requestStop)
                    }
                    Spacer(Modifier.height(PfThemeTokens.spacing.xxl))
                }
                if (ui?.showStopConfirmation == true) {
                    PfConfirmDialog(
                        title = stringResource(R.string.run_stop_title),
                        message = stringResource(R.string.run_stop_message),
                        confirmLabel = stringResource(R.string.run_stop_confirm),
                        dismissLabel = stringResource(R.string.run_stop_cancel),
                        onConfirm = { viewModel.confirmStop(onFinished) },
                        onDismiss = viewModel::dismissStop,
                    )
                }
            }
        }
    }
}

@Composable
private fun GpsBadge(quality: GpsQuality) {
    val (label, color) = when (quality) {
        GpsQuality.Searching -> stringResource(R.string.run_gps_searching) to PfColors.Warning
        GpsQuality.Weak -> stringResource(R.string.run_gps_weak) to PfColors.Warning
        GpsQuality.Good -> stringResource(R.string.run_gps_good) to PfColors.Accent
        GpsQuality.Locked -> stringResource(R.string.run_gps_locked) to PfColors.Success
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(PfColors.SurfaceElevated)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(PfIcons.Gps, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = PfType.caption, color = PfColors.TextSecondary, maxLines = 1)
    }
}

@Composable
private fun RunMetric(label: String, value: String, modifier: Modifier = Modifier) {
    PfCard(modifier = modifier, contentPadding = 14.dp) {
        Text(label.uppercase(), style = PfType.caption, color = PfColors.TextSecondary, maxLines = 1)
        Text(value, style = PfType.title, color = PfColors.TextPrimary, maxLines = 1)
    }
}

/** 56 dp lock toggle: locked means the touch surface is frozen, so it stays tappable here. */
@Composable
private fun LockButton(locked: Boolean, onClick: () -> Unit) {
    val label = if (locked) {
        stringResource(R.string.run_unlock)
    } else {
        stringResource(R.string.run_lock)
    }
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(PfColors.SurfaceElevated)
            .pfClickable(onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (locked) PfIcons.Eyes else PfIcons.Lock,
            contentDescription = null,
            tint = if (locked) PfColors.Accent else PfColors.TextSecondary,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** 56 dp stop control; it only opens the confirmation dialog, it never stops silently. */
@Composable
private fun StopButton(onClick: () -> Unit) {
    val label = stringResource(R.string.run_stop_confirm)
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(PfColors.SurfaceElevated)
            .border(1.dp, PfColors.Danger, CircleShape)
            .pfClickable(onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = PfIcons.Stop,
            contentDescription = null,
            tint = PfColors.Danger,
            modifier = Modifier.size(20.dp),
        )
    }
}
