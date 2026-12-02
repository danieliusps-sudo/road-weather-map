package lt.roadweather.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lt.roadweather.R

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AuthForm(
        state = state,
        titleRes = R.string.login_title,
        subtitleRes = R.string.login_subtitle,
        submitLabelRes = R.string.action_sign_in,
        alternativeLabelRes = R.string.action_go_to_register,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::signIn,
        onAlternative = {
            // Clear credentials when switching forms so a half-typed password
            // does not carry over to registration.
            viewModel.resetForm()
            onNavigateToRegister()
        },
    )
}
