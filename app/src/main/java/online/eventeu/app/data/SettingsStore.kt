package online.eventeu.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    /** Offline/discovery scope (spec §18.2). Null until the user chooses. */
    val country: String? = null,
    val countryName: String? = null,
    val cityId: String? = null,
    val cityName: String? = null,
    /** Translate listings into the UI language on the device. */
    val autoTranslate: Boolean = true,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val country = stringPreferencesKey("country")
        val countryName = stringPreferencesKey("country_name")
        val city = stringPreferencesKey("city")
        val cityName = stringPreferencesKey("city_name")
        val autoTranslate = booleanPreferencesKey("auto_translate")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            country = p[Keys.country],
            countryName = p[Keys.countryName],
            cityId = p[Keys.city],
            cityName = p[Keys.cityName],
            autoTranslate = p[Keys.autoTranslate] ?: true,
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
}
