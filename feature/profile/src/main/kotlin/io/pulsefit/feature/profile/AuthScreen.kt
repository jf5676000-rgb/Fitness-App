package io.pulsefit.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.PrimaryButton
import io.pulsefit.designsystem.components.SecondaryButton
import io.pulsefit.designsystem.components.SegmentedControl
import io.pulsefit.designsystem.components.pfClickable
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Connexion / création de compte.
 *
 * The form is the only place in the app that is not offline-first, so it is also the
 * only one that shows network errors inline. Validation runs on focus loss, never on
 * every keystroke, and each field carries a permanent label plus a description for
 * TalkBack. The primary action is disabled until the form is valid, and both
 * destructive paths (sign out, delete) stay reachable from Réglages.
 */
@Composable
fun AuthScreen(
    onBack: () -> Unit,
    onAuthenticated: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The session is written to DataStore as soon as it is persisted, so we can
    // react to a successful sign-in without a second round trip.
    androidx.compose.runtime.LaunchedEffect(state.message, state.isError) {
        if (!state.isError && state.message == "Connecté.") onAuthenticated()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PfColors.Background)
            .padding(contentPadding),
    ) {
        AppTopBar(title = stringResource(R.string.auth_title), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PfThemeTokens.spacing.l)
                .padding(bottom = PfThemeTokens.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
        ) {
            Text(
                text = stringResource(R.string.auth_lead),
                style = PfType.body,
                color = PfColors.TextSecondary,
                modifier = Modifier.padding(top = PfThemeTokens.spacing.s),
            )

            SegmentedControl(
                options = listOf(
                    stringResource(R.string.auth_mode_sign_in),
                    stringResource(R.string.auth_mode_sign_up),
                ),
                selectedIndex = if (state.mode == AuthMode.SignIn) 0 else 1,
                onSelect = { index ->
                    viewModel.setMode(if (index == 0) AuthMode.SignIn else AuthMode.SignUp)
                },
            )

            if (state.mode == AuthMode.SignUp) {
                AuthField(
                    label = stringResource(R.string.auth_name_label),
                    value = state.displayName,
                    onValueChange = viewModel::setDisplayName,
                    onFocusLost = viewModel::validateDisplayName,
                    error = state.nameError,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                    description = stringResource(R.string.auth_name_description),
                )
            }

            AuthField(
                label = stringResource(R.string.auth_email_label),
                value = state.email,
                onValueChange = viewModel::setEmail,
                onFocusLost = viewModel::validateEmail,
                error = state.emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                description = stringResource(R.string.auth_email_description),
            )

            AuthField(
                label = stringResource(R.string.auth_password_label),
                value = state.password,
                onValueChange = viewModel::setPassword,
                onFocusLost = viewModel::validatePassword,
                error = state.passwordError,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                description = if (state.mode == AuthMode.SignUp) {
                    stringResource(R.string.auth_password_description_sign_up)
                } else {
                    stringResource(R.string.auth_password_description)
                },
                isPassword = true,
            )

            state.message?.let { message ->
                PfCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (state.isError) PfColors.SurfaceElevated else PfColors.Surface,
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = if (state.isError) PfIcons.Alert else PfIcons.CheckCircle,
                            contentDescription = null,
                            tint = if (state.isError) PfColors.Danger else PfColors.Success,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(PfThemeTokens.spacing.s))
                        Text(
                            text = message,
                            style = PfType.body,
                            color = if (state.isError) PfColors.TextPrimary else PfColors.TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            PrimaryButton(
                text = if (state.mode == AuthMode.SignIn) {
                    stringResource(R.string.auth_submit_sign_in)
                } else {
                    stringResource(R.string.auth_submit_sign_up)
                },
                onClick = viewModel::submit,
                enabled = state.canSubmit,
                icon = if (state.busy) null else PfIcons.ChevronRight,
            )

            if (state.busy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = PfColors.Accent,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.size(PfThemeTokens.spacing.s))
                    Text(
                        text = stringResource(R.string.auth_busy),
                        style = PfType.caption,
                        color = PfColors.TextSecondary,
                    )
                }
            }

            if (state.mode == AuthMode.SignIn) {
                Text(
                    text = stringResource(R.string.auth_forgot_password),
                    style = PfType.label,
                    color = PfColors.Accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .pfClickable(onClickLabel = stringResource(R.string.auth_forgot_password)) {
                            viewModel.sendResetLink()
                        }
                        .padding(vertical = PfThemeTokens.spacing.m),
                )
            }

            SecondaryButton(
                text = stringResource(R.string.auth_offline_note_action),
                onClick = onBack,
            )

            Text(
                text = stringResource(R.string.auth_legal_note),
                style = PfType.caption,
                color = PfColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onFocusLost: () -> Unit,
    error: String?,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    description: String,
    isPassword: Boolean = false,
) {
    var wasFocused by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focus ->
                if (focus.isFocused) {
                    wasFocused = true
                } else if (wasFocused) {
                    onFocusLost()
                }
            },
        label = { Text(label, style = PfType.label) },
        singleLine = true,
        isError = error != null,
        supportingText = {
            Text(
                text = error ?: description,
                style = PfType.caption,
                color = if (error != null) PfColors.Danger else PfColors.TextSecondary,
            )
        },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        shape = RoundedCornerShape(PfThemeTokens.radii.button),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PfColors.Accent,
            unfocusedBorderColor = PfColors.Outline,
            errorBorderColor = PfColors.Danger,
            focusedContainerColor = PfColors.Surface,
            unfocusedContainerColor = PfColors.Surface,
            errorContainerColor = PfColors.Surface,
            focusedTextColor = PfColors.TextPrimary,
            unfocusedTextColor = PfColors.TextPrimary,
            focusedLabelColor = PfColors.Accent,
            unfocusedLabelColor = PfColors.TextSecondary,
            cursorColor = PfColors.Accent,
        ),
    )
}
