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
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import online.eventeu.app.ads.AdPolicy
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
        lifecycleScope.launch {
            val settings = container.settings.settings.first()
            val adsAllowed = container.adsConsent.canShowAds.value &&
                !AdPolicy.isAdFree(settings.adFreeUntil, System.currentTimeMillis())
            container.appOpenAds.onForeground(this@MainActivity, adsAllowed)
        }
    }
}
