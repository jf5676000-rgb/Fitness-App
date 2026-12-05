package io.pulsefit.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.domain.repository.ProfileRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which form the account screen shows. */
enum class AuthMode { SignIn, SignUp }

/**
 * Account screen state. Validation lives here, not in the composable, so it is
 * unit-tested without an emulator and so the same rules drive the inline errors
 * and the enabled state of the primary button.
 */
data class AuthUiState(
    val mode: AuthMode = AuthMode.SignIn,
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val nameError: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    val resetLinkSent: Boolean = false,
) {
    val canSubmit: Boolean
        get() = !busy &&
            emailError == null &&
            passwordError == null &&
            email.isNotBlank() &&
            password.isNotBlank() &&
            (mode == AuthMode.SignIn || nameError == null)
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val profile: ProfileRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun setMode(mode: AuthMode) {
        _state.update {
            it.copy(
                mode = mode,
                password = "",
                passwordError = null,
                nameError = null,
                message = null,
                isError = false,
                resetLinkSent = false,
            )
        }
    }

    fun setEmail(value: String) {
        _state.update { it.copy(email = value, emailError = null, message = null) }
    }

    fun setPassword(value: String) {
        _state.update { it.copy(password = value, passwordError = null, message = null) }
    }

    fun setDisplayName(value: String) {
        _state.update { it.copy(displayName = value, nameError = null, message = null) }
    }

    /** Validates on blur so the user is not scolded while typing. */
    fun validateEmail() = _state.update { it.copy(emailError = emailError(it.email)) }

    fun validatePassword() = _state.update { it.copy(passwordError = passwordError(it.password, it.mode)) }

    fun validateDisplayName() = _state.update { it.copy(nameError = nameError(it.displayName, it.mode)) }

    fun submit() {
        val current = _state.value
        val emailError = emailError(current.email)
        val passwordError = passwordError(current.password, current.mode)
        val nameError = nameError(current.displayName, current.mode)
        if (emailError != null || passwordError != null || nameError != null) {
            _state.update {
                it.copy(emailError = emailError, passwordError = passwordError, nameError = nameError)
            }
            return
        }
        _state.update { it.copy(busy = true, message = null, isError = false) }
        viewModelScope.launch {
            val result = when (current.mode) {
                AuthMode.SignIn -> profile.signIn(current.email.trim(), current.password)
                AuthMode.SignUp -> profile.signUp(current.email.trim(), current.password, current.displayName.trim())
            }
            if (result.isSuccess) {
                _state.update {
                    it.copy(
                        busy = false,
                        message = if (current.mode == AuthMode.SignUp) {
                            "Compte créé. Vérifiez votre boîte mail si une confirmation est demandée."
                        } else {
                            "Connecté."
                        },
                        isError = false,
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        busy = false,
                        message = result.exceptionOrNull()?.message ?: "Connexion impossible. Réessayez.",
                        isError = true,
                    )
                }
            }
        }
    }

    fun sendResetLink() {
        val email = _state.value.email.trim()
        val error = emailError(email)
        if (error != null) {
            _state.update { it.copy(emailError = error) }
            return
        }
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val result = profile.resetPassword(email)
            _state.update {
                it.copy(
                    busy = false,
                    resetLinkSent = result.isSuccess,
                    isError = result.isFailure,
                    message = if (result.isSuccess) {
                        "Lien de réinitialisation envoyé à $email."
                    } else {
                        result.exceptionOrNull()?.message ?: "Envoi impossible. Réessayez."
                    },
                )
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null, isError = false) }

    private fun emailError(email: String): String? = when {
        email.isBlank() -> "Indiquez votre adresse e-mail."
        !EMAIL.matches(email.trim()) -> "Cette adresse e-mail n'est pas valide."
        else -> null
    }

    private fun passwordError(password: String, mode: AuthMode): String? = when {
        password.isBlank() -> "Indiquez votre mot de passe."
        mode == AuthMode.SignUp && password.length < 8 -> "Au moins 8 caractères."
        mode == AuthMode.SignUp && password.none { it.isDigit() } -> "Ajoutez au moins un chiffre."
        else -> null
    }

    private fun nameError(name: String, mode: AuthMode): String? = when {
        mode == AuthMode.SignIn -> null
        name.isBlank() -> "Indiquez votre prénom."
        name.trim().length < 2 -> "Au moins 2 caractères."
        else -> null
    }

    private companion object {
        val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
