package lt.roadweather.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lt.roadweather.R

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // The form is shared with the login screen, so leaving by the system back
    // gesture must clear it too, not just the on-screen button.
    BackHandler {
        viewModel.resetForm()
        onNavigateBack()
    }

    AuthForm(
        state = state,
        titleRes = R.string.register_title,
        subtitleRes = R.string.register_subtitle,
        submitLabelRes = R.string.action_register,
        alternativeLabelRes = R.string.action_go_to_login,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::register,
        onAlternative = {
            viewModel.resetForm()
            onNavigateBack()
        },
    )
}
