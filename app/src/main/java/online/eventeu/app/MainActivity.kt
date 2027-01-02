package online.eventeu.app

import android.os.Bundle
import android.graphics.Color as AndroidColor
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.eventeu.app.ui.EventEuNavHost
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode
import online.eventeu.app.ui.theme.EventEuTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as EventEuApp).container
        container.adsConsent.gather(this)
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val saved = settings ?: return@setContent
            val darkMode = DarkMode.fromId(saved.darkMode)
            val dark = darkMode.isDark(isSystemInDarkTheme())
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            EventEuTheme(colorTheme = ColorTheme.fromId(saved.colorTheme), darkMode = darkMode) {
                EventEuNavHost(startWithLanguagePicker = !saved.onboardingComplete)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val container = (application as EventEuApp).container
        // Ads first, then the events; neither waits for the other.
        if (container.adsConsent.canShowAds.value) container.preloadAds()
        container.sync.onAppOpened()
        container.appOpenAds.onForeground(this, container.adsConsent.canShowAds.value)
    }
}
