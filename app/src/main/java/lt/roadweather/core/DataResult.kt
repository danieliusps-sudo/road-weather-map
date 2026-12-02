package lt.roadweather.core

import androidx.annotation.StringRes

/**
 * Outcome of a data operation.
 *
 * [Error] deliberately carries a string *resource id* rather than a message
 * string: the error may be produced in a ViewModel or repository, while the
 * language is decided by the composable that renders it. Resolving text away
 * from the UI layer would freeze it in whatever locale was active at the time.
 */
sealed interface DataResult<out T> {

    data object Loading : DataResult<Nothing>

    data class Success<out T>(val data: T) : DataResult<T>

    data class Error(
        @StringRes val messageRes: Int,
        val cause: Throwable? = null,
    ) : DataResult<Nothing>
}
