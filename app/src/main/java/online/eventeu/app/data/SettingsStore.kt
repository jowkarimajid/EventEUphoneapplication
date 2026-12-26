package online.eventeu.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    /** Selected color theme id (see ui.theme.ColorTheme); only colors change, never content. */
    val colorTheme: String = "teal",
    /** "system", "light" or "dark". */
    val darkMode: String = "system",
    /** First-run language selection is shown once; legacy installs with a saved scope skip it. */
    val onboardingComplete: Boolean = true,
    /** Rewards earned by watching rewarded ads to the end. Kept on this phone only. */
    val adStars: Int = 0,
) {
    /** The chosen country's ISO code; null for "all countries" and before a choice was made. */
    val countryCode: String? get() = country?.takeUnless { it == ALL_COUNTRIES || it.isBlank() }

    companion object {
        /** Stored in [country] for "all countries". Never a country code the backend knows. */
        const val ALL_COUNTRIES = "*"
    }
}

class SettingsStore(private val context: Context) {
    private object Keys {
        val country = stringPreferencesKey("country")
        val countryName = stringPreferencesKey("country_name")
        val city = stringPreferencesKey("city")
        val cityName = stringPreferencesKey("city_name")
        val autoTranslate = booleanPreferencesKey("auto_translate")
        val colorTheme = stringPreferencesKey("color_theme")
        val darkMode = stringPreferencesKey("dark_mode")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val adStars = intPreferencesKey("ad_stars")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            country = p[Keys.country],
            countryName = p[Keys.countryName],
            cityId = p[Keys.city],
            cityName = p[Keys.cityName],
            autoTranslate = p[Keys.autoTranslate] ?: true,
            colorTheme = p[Keys.colorTheme] ?: "teal",
            darkMode = p[Keys.darkMode] ?: "system",
            onboardingComplete = p[Keys.onboardingComplete] ?: (p[Keys.country] != null),
            adStars = p[Keys.adStars] ?: 0,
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

    suspend fun setColorTheme(id: String) {
        context.dataStore.edit { it[Keys.colorTheme] = id }
    }

    suspend fun setDarkMode(id: String) {
        context.dataStore.edit { it[Keys.darkMode] = id }
    }

    suspend fun addAdStar() {
        context.dataStore.edit { it[Keys.adStars] = (it[Keys.adStars] ?: 0) + 1 }
    }

    suspend fun setOnboardingComplete() {
        context.dataStore.edit { it[Keys.onboardingComplete] = true }
    }
}
