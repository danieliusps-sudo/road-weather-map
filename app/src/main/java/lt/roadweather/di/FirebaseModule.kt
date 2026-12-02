package lt.roadweather.di

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Wraps a possibly-absent [FirebaseAuth].
 *
 * Firebase only initialises when `app/google-services.json` is present, and that
 * file is git-ignored because it carries project-specific identifiers. Rather
 * than crash a fresh clone on startup, the absence is modelled explicitly and
 * the UI reports it as a configuration problem the user can act on.
 */
class FirebaseAuthHolder(val auth: FirebaseAuth?)

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuthHolder(
        @ApplicationContext context: Context,
    ): FirebaseAuthHolder {
        // initializeApp returns null instead of throwing when no configuration
        // resource is available.
        val app = FirebaseApp.initializeApp(context)
            ?: FirebaseApp.getApps(context).firstOrNull()
        return FirebaseAuthHolder(app?.let(FirebaseAuth::getInstance))
    }
}
