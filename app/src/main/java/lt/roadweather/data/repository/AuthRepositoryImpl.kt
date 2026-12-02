package lt.roadweather.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.suspendCancellableCoroutine
import lt.roadweather.di.FirebaseAuthHolder
import lt.roadweather.domain.repository.AuthError
import lt.roadweather.domain.repository.AuthException
import lt.roadweather.domain.repository.AuthRepository
import lt.roadweather.domain.repository.AuthState
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Firebase-backed authentication.
 *
 * Firebase SDK types stop here: the rest of the app sees [AuthState] and
 * [AuthError] only. That keeps the sign-in provider swappable and, more
 * usefully, keeps raw SDK exception messages (English, technical, occasionally
 * containing the email address) out of the UI.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authHolder: FirebaseAuthHolder,
) : AuthRepository {

    override val isConfigured: Boolean
        get() = authHolder.auth != null

    override val currentUserId: String?
        get() = authHolder.auth?.currentUser?.uid

    override val authState: Flow<AuthState> = callbackFlow {
        val auth = authHolder.auth
        if (auth == null) {
            // No google-services.json: there is no session and never will be
            // one, but the flow stays open so the UI keeps its SignedOut state.
            trySend(AuthState.SignedOut)
            awaitClose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { trySend(it.toAuthState()) }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }
        // Loading is emitted first so the UI can wait instead of briefly
        // rendering the login screen while Firebase restores a cached session.
        .onStart { emit(AuthState.Loading) }
        .distinctUntilChanged()

    override suspend fun signIn(email: String, password: String) {
        val auth = authHolder.auth ?: throw AuthException(AuthError.NOT_CONFIGURED)
        auth.awaitAuthTask { signInWithEmailAndPassword(email.trim(), password) }
    }

    override suspend fun register(email: String, password: String) {
        val auth = authHolder.auth ?: throw AuthException(AuthError.NOT_CONFIGURED)
        auth.awaitAuthTask { createUserWithEmailAndPassword(email.trim(), password) }
    }

    override fun signOut() {
        authHolder.auth?.signOut()
    }

    private fun FirebaseAuth.toAuthState(): AuthState {
        val user = currentUser ?: return AuthState.SignedOut
        return AuthState.SignedIn(userId = user.uid, email = user.email)
    }

    /**
     * Bridges a Play Services [Task] to a coroutine.
     *
     * Written by hand rather than with `kotlinx-coroutines-play-services` to keep
     * the dependency list shorter; the whole bridge is these few lines.
     */
    private suspend fun <T> FirebaseAuth.awaitAuthTask(start: FirebaseAuth.() -> Task<T>) {
        // The type argument is explicit on purpose: in statement position there
        // is no expected type to infer it from, and the result is discarded.
        suspendCancellableCoroutine<Unit> { continuation ->
            start().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    continuation.resume(Unit)
                } else {
                    continuation.resumeWithException(task.exception.toAuthException())
                }
            }
        }
    }

    private fun Throwable?.toAuthException(): AuthException = when (this) {
        is FirebaseAuthWeakPasswordException ->
            AuthException(AuthError.WEAK_PASSWORD, this)

        is FirebaseAuthUserCollisionException ->
            AuthException(AuthError.EMAIL_ALREADY_IN_USE, this)

        is FirebaseAuthInvalidCredentialsException ->
            // This one type covers both a malformed address and a wrong
            // password; only the error code separates them.
            if (errorCode == ERROR_INVALID_EMAIL) {
                AuthException(AuthError.INVALID_EMAIL, this)
            } else {
                AuthException(AuthError.INVALID_CREDENTIALS, this)
            }

        is FirebaseAuthInvalidUserException ->
            AuthException(AuthError.INVALID_CREDENTIALS, this)

        is FirebaseNetworkException ->
            AuthException(AuthError.NETWORK, this)

        else -> AuthException(AuthError.UNKNOWN, this)
    }

    private companion object {
        const val ERROR_INVALID_EMAIL = "ERROR_INVALID_EMAIL"
    }
}
