package lt.roadweather.di

import javax.inject.Qualifier

/**
 * Dispatchers are injected rather than referenced as `Dispatchers.IO` directly,
 * so unit tests can substitute a test dispatcher.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
