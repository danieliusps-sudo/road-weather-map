package lt.roadweather.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import lt.roadweather.core.AppLocaleManager
import lt.roadweather.domain.repository.AuthRepository
import lt.roadweather.domain.repository.AuthState
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val localeManager: AppLocaleManager,
    authRepository: AuthRepository,
) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = AuthState.Loading,
        )

    private val _selectedLanguageTag = MutableStateFlow(localeManager.currentLanguageTag())

    /** `null` means "follow the system language". */
    val selectedLanguageTag: StateFlow<String?> = _selectedLanguageTag.asStateFlow()

    val availableLanguageTags: List<String> = AppLocaleManager.SUPPORTED_LANGUAGE_TAGS

    fun selectLanguage(languageTag: String?) {
        localeManager.setLanguage(languageTag)
        _selectedLanguageTag.value = languageTag
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
