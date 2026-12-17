package online.eventeu.app

import android.os.Bundle
import android.graphics.Color as AndroidColor
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.eventeu.app.ui.EventEuNavHost
import online.eventeu.app.ui.onboarding.OnboardingLanguageScreen
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode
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
            // Wait for the saved theme (a few ms) so the app never flashes the default colors first.
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val saved = settings ?: return@setContent
            val darkMode = DarkMode.fromId(saved.darkMode)
            val dark = darkMode.isDark(isSystemInDarkTheme())
            // Status/navigation bar icons follow the chosen mode, not only the phone's setting.
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            EventEuTheme(colorTheme = ColorTheme.fromId(saved.colorTheme), darkMode = darkMode) {
                if (saved.onboardingComplete) {
                    EventEuNavHost()
                } else {
                    OnboardingLanguageScreen { languageTag ->
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
                        lifecycleScope.launch { container.settings.setOnboardingComplete() }
                    }
                }
            }
        }
    }
}
