package lt.roadweather.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = RoadBlue40,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = RoadBlue80,
    secondary = Slate40,
    tertiary = Amber40,
)

private val DarkColors = darkColorScheme(
    primary = RoadBlue80,
    onPrimary = Slate40,
    primaryContainer = RoadBlue40,
    secondary = Slate80,
    tertiary = Amber80,
)

@Composable
fun RoadWeatherMapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
