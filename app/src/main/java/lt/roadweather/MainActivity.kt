package lt.roadweather

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import dagger.hilt.android.AndroidEntryPoint
import lt.roadweather.ui.navigation.AppRoot
import lt.roadweather.ui.theme.RoadWeatherMapTheme

/**
 * Single activity host.
 *
 * Extends [AppCompatActivity] rather than `ComponentActivity` because the
 * per-app language switcher relies on `AppCompatDelegate`, whose backport below
 * API 33 requires an AppCompat host. The XML theme is an AppCompat theme for the
 * same reason; Compose draws everything the user actually sees.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoadWeatherMapTheme {
                AppRoot()
            }
        }
    }
}
