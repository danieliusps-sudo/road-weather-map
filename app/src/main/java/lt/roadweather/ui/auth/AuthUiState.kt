package lt.roadweather.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

/**
 * Credential form state.
 *
 * [errorRes] is a resource id, never a resolved message: this state outlives a
 * language change (the activity is recreated, the ViewModel is not), so a
 * resolved string would stay stuck in the previous language.
 */
@Immutable
data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    @StringRes val errorRes: Int? = null,
    val isFirebaseConfigured: Boolean = true,
) {
    val canSubmit: Boolean
        get() = !isSubmitting && email.isNotBlank() && password.isNotBlank() && isFirebaseConfigured
}
