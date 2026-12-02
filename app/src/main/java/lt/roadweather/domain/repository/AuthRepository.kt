package lt.roadweather.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Authentication state.
 *
 * [Loading] exists so the UI can tell "not signed in" apart from "we do not know
 * yet". Firebase restores a cached session asynchronously on cold start, and
 * without this state the login screen flashes for a moment on every launch for
 * an already-signed-in user.
 */
sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val userId: String, val email: String?) : AuthState
}

/** Reason a sign-in or registration attempt failed, mapped away from SDK types. */
enum class AuthError {
    INVALID_EMAIL,
    WEAK_PASSWORD,
    INVALID_CREDENTIALS,
    EMAIL_ALREADY_IN_USE,
    NETWORK,
    NOT_CONFIGURED,
    UNKNOWN,
}

class AuthException(val error: AuthError, cause: Throwable? = null) : Exception(cause)

interface AuthRepository {

    val authState: Flow<AuthState>

    /** True when Firebase initialised, i.e. `google-services.json` was present. */
    val isConfigured: Boolean

    /**
     * Current user id, or `null` when signed out.
     *
     * A plain property rather than a flow because the data layer needs a
     * synchronous answer to the question "may I call the API right now?".
     * Collecting [authState] there would risk reading the initial
     * [AuthState.Loading] value and refusing a legitimate request.
     */
    val currentUserId: String?

    suspend fun signIn(email: String, password: String)

    suspend fun register(email: String, password: String)

    fun signOut()
}
