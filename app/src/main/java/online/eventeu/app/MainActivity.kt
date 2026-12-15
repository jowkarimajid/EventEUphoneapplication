package online.eventeu.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import online.eventeu.app.ui.EventEuNavHost
import online.eventeu.app.ui.theme.EventEuTheme

/** AppCompatActivity so that per-app language selection also works on Android 12 and older. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as EventEuApp).container
        // UMP consent first; ads are requested only once consent allows it.
        container.adsConsent.gather(this)
        setContent {
            EventEuTheme {
                EventEuNavHost()
            }
        }
    }
}
