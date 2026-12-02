package lt.roadweather

import android.app.Application
import com.google.android.gms.maps.MapsInitializer
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RoadWeatherApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialising the Maps SDK up front means BitmapDescriptorFactory is
        // ready by the time the map screen builds its marker icons; calling it
        // before initialisation throws.
        MapsInitializer.initialize(this, MapsInitializer.Renderer.LATEST) { }
    }
}
