package online.eventeu.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    /** Discovery scope (spec §18.2): ISO country code, "*" for all countries, null until chosen. */
    val country: String? = null,
    val countryName: String? = null,
    val cityId: String? = null,
    val cityName: String? = null,
    /** Translate listings into the UI language on the device. */
    val autoTranslate: Boolean = true,
    /** Epoch millis until which ads are hidden (earned by watching a rewarded video). */
    val adFreeUntil: Long = 0L,
    /** Selected color theme id (see ui.theme.ColorTheme); only colors change, never content. */
    val colorTheme: String = "teal",
    /** "system", "light" or "dark". */
    val darkMode: String = "system",
    /** First-run language selection is shown once; legacy installs with a saved scope skip it. */
    val onboardingComplete: Boolean = true,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val country = stringPreferencesKey("country")
        val countryName = stringPreferencesKey("country_name")
        val city = stringPreferencesKey("city")
        val cityName = stringPreferencesKey("city_name")
        val autoTranslate = booleanPreferencesKey("auto_translate")
        val adFreeUntil = longPreferencesKey("ad_free_until")
        val colorTheme = stringPreferencesKey("color_theme")
        val darkMode = stringPreferencesKey("dark_mode")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            country = p[Keys.country],
            countryName = p[Keys.countryName],
            cityId = p[Keys.city],
            cityName = p[Keys.cityName],
            autoTranslate = p[Keys.autoTranslate] ?: true,
            adFreeUntil = p[Keys.adFreeUntil] ?: 0L,
            colorTheme = p[Keys.colorTheme] ?: "teal",
            darkMode = p[Keys.darkMode] ?: "system",
            onboardingComplete = p[Keys.onboardingComplete] ?: (p[Keys.country] != null),
        )
    }

    suspend fun setScope(country: String, countryName: String, cityId: String?, cityName: String?) {
        context.dataStore.edit {
            it[Keys.country] = country
            it[Keys.countryName] = countryName
            if (cityId != null && cityName != null) {
                it[Keys.city] = cityId
                it[Keys.cityName] = cityName
            } else {
                it.remove(Keys.city)
                it.remove(Keys.cityName)
            }
        }
    }

    suspend fun setAutoTranslate(enabled: Boolean) {
        context.dataStore.edit { it[Keys.autoTranslate] = enabled }
    }

    suspend fun setAdFreeUntil(epochMillis: Long) {
        context.dataStore.edit { it[Keys.adFreeUntil] = epochMillis }
    }

    suspend fun setColorTheme(id: String) {
        context.dataStore.edit { it[Keys.colorTheme] = id }
    }

    suspend fun setDarkMode(id: String) {
        context.dataStore.edit { it[Keys.darkMode] = id }
    }

    /** Persist the palette and brightness preference atomically after the appearance editor is saved. */
    suspend fun setAppearance(colorThemeId: String, darkModeId: String) {
        context.dataStore.edit {
            it[Keys.colorTheme] = colorThemeId
            it[Keys.darkMode] = darkModeId
        }
    }

    suspend fun setOnboardingComplete() {
        context.dataStore.edit { it[Keys.onboardingComplete] = true }
    }
}
