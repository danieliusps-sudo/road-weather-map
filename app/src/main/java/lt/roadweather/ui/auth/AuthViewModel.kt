package lt.roadweather.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lt.roadweather.R
import lt.roadweather.domain.repository.AuthError
import lt.roadweather.domain.repository.AuthException
import lt.roadweather.domain.repository.AuthRepository
import lt.roadweather.domain.repository.AuthState
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AuthState.Loading,
        )

    private val _uiState = MutableStateFlow(
        AuthUiState(isFirebaseConfigured = authRepository.isConfigured)
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorRes = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorRes = null) }
    }

    /** Clears the form so a password is not left in memory across screens. */
    fun resetForm() {
        _uiState.update {
            AuthUiState(isFirebaseConfigured = authRepository.isConfigured)
        }
    }

    fun signIn() = submit { email, password -> authRepository.signIn(email, password) }

    fun register() = submit { email, password -> authRepository.register(email, password) }

    fun signOut() {
        authRepository.signOut()
        resetForm()
    }

    /**
     * Shared submit path for sign-in and registration.
     *
     * Validates locally first: a blank or obviously malformed address does not
     * need a network round trip to be rejected, and the local message is more
     * specific than the SDK's.
     */
    private fun submit(action: suspend (String, String) -> Unit) {
        val current = _uiState.value
        val email = current.email.trim()
        val password = current.password

        validate(email, password)?.let { errorRes ->
            _uiState.update { it.copy(errorRes = errorRes) }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, errorRes = null) }
        viewModelScope.launch {
            try {
                action(email, password)
                // No success branch is needed: the auth state flow emits
                // SignedIn and AppRoot swaps the navigation graph.
                _uiState.update { it.copy(isSubmitting = false) }
            } catch (e: AuthException) {
                _uiState.update {
                    it.copy(isSubmitting = false, errorRes = e.error.toMessageRes())
                }
            }
        }
    }

    private fun validate(email: String, password: String): Int? = when {
        email.isEmpty() -> R.string.error_email_required
        !EMAIL_PATTERN.matches(email) -> R.string.error_email_invalid
        password.isEmpty() -> R.string.error_password_required
        password.length < MIN_PASSWORD_LENGTH -> R.string.error_password_too_short
        else -> null
    }

    private fun AuthError.toMessageRes(): Int = when (this) {
        AuthError.INVALID_EMAIL -> R.string.error_email_invalid
        AuthError.WEAK_PASSWORD -> R.string.error_password_too_short
        AuthError.INVALID_CREDENTIALS -> R.string.error_invalid_credentials
        AuthError.EMAIL_ALREADY_IN_USE -> R.string.error_email_in_use
        AuthError.NETWORK -> R.string.error_network
        AuthError.NOT_CONFIGURED -> R.string.error_firebase_not_configured
        AuthError.UNKNOWN -> R.string.error_auth_unknown
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 6

        /**
         * Deliberately permissive. Full RFC 5322 validation rejects addresses
         * that work in practice; the authoritative check is the server's.
         */
        private val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
