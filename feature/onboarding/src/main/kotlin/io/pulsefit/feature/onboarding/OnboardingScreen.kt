package io.pulsefit.feature.onboarding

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.designsystem.components.PrimaryButton
import io.pulsefit.designsystem.components.SecondaryButton
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Onboarding in three screens: promise → Health Connect (explained) → location and
 * notification permissions announced for the right moment. Nothing is requested at
 * cold launch; the permission prompts happen when a session starts.
 */
@Composable
fun OnboardingScreen(
    onHealthConnectRequested: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier
            .fillMaxSize()
            .background(PfColors.Background)
            .padding(PfThemeTokens.spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(PfThemeTokens.spacing.xxl))
        StepIndicator(current = state.step.ordinal)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(PfColors.AccentSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (state.step) {
                    OnboardingStep.Promise -> PfIcons.Activity
                    OnboardingStep.HealthConnect -> PfIcons.Watch
                    else -> PfIcons.Gps
                },
                contentDescription = null,
                tint = PfColors.Accent,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(Modifier.height(PfThemeTokens.spacing.xl))
        Text(
            text = when (state.step) {
                OnboardingStep.Promise -> stringResource(R.string.onboarding_promise_title)
                OnboardingStep.HealthConnect -> stringResource(R.string.onboarding_health_title)
                else -> stringResource(R.string.onboarding_permissions_title)
            },
            style = PfType.headline,
            color = PfColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(PfThemeTokens.spacing.m))
        Text(
            text = when (state.step) {
                OnboardingStep.Promise -> stringResource(R.string.onboarding_promise_message)
                OnboardingStep.HealthConnect -> stringResource(R.string.onboarding_health_message)
                else -> stringResource(R.string.onboarding_permissions_message)
            },
            style = PfType.body,
            color = PfColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        state.error?.let {
            Spacer(Modifier.height(PfThemeTokens.spacing.m))
            Text(it, style = PfType.caption, color = PfColors.Warning, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.weight(1f))
        when (state.step) {
            OnboardingStep.Promise -> PrimaryButton(
                text = stringResource(R.string.onboarding_continue),
                onClick = viewModel::next,
            )
            OnboardingStep.HealthConnect -> Column {
                PrimaryButton(
                    text = stringResource(R.string.onboarding_health_action),
                    onClick = onHealthConnectRequested,
                    enabled = state.healthConnectAvailable,
                )
                Spacer(Modifier.height(PfThemeTokens.spacing.s))
                SecondaryButton(
                    text = stringResource(R.string.onboarding_health_skip),
                    onClick = { viewModel.onHealthConnectResult(false) },
                )
            }
            else -> PrimaryButton(
                text = stringResource(R.string.onboarding_finish),
                onClick = {
                    viewModel.onPermissionsResult(true, true)
                    viewModel.finish(onFinished)
                },
                enabled = !state.busy,
            )
        }
        Spacer(Modifier.height(PfThemeTokens.spacing.l))
    }
}

@Composable
private fun StepIndicator(current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { index ->
            Box(
                Modifier
                    .height(4.dp)
                    .size(width = 28.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (index <= current) PfColors.Accent else PfColors.Outline),
            )
        }
    }
}
