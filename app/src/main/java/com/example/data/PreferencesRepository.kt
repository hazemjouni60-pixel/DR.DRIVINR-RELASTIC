package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CameraMode
import com.example.model.CarSpec
import com.example.model.UserPreferences
import com.example.model.WeatherMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "real_drive_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val USE_MPH = booleanPreferencesKey("use_mph")
        val STEERING_SENSITIVITY = floatPreferencesKey("steering_sensitivity")
        val PREFERRED_WEATHER = stringPreferencesKey("preferred_weather")
        val PREFERRED_CAR = stringPreferencesKey("preferred_car")
        val PREFERRED_CAMERA = stringPreferencesKey("preferred_camera")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            useMph = prefs[Keys.USE_MPH] ?: false,
            steeringSensitivity = (prefs[Keys.STEERING_SENSITIVITY] ?: 1.0f).coerceIn(0.6f, 1.6f),
            preferredWeather = prefs[Keys.PREFERRED_WEATHER]?.let { name ->
                WeatherMode.entries.find { it.name == name }
            } ?: WeatherMode.SUNNY_DAY,
            preferredCar = prefs[Keys.PREFERRED_CAR]?.let { name ->
                CarSpec.entries.find { it.name == name }
            } ?: CarSpec.URBAN_SEDAN,
            preferredCamera = prefs[Keys.PREFERRED_CAMERA]?.let { name ->
                CameraMode.entries.find { it.name == name }
            } ?: CameraMode.COCKPIT
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setUseMph(useMph: Boolean) {
        context.dataStore.edit { it[Keys.USE_MPH] = useMph }
    }

    suspend fun setSteeringSensitivity(value: Float) {
        context.dataStore.edit { it[Keys.STEERING_SENSITIVITY] = value.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setPreferredWeather(weather: WeatherMode) {
        context.dataStore.edit { it[Keys.PREFERRED_WEATHER] = weather.name }
    }

    suspend fun setPreferredCar(car: CarSpec) {
        context.dataStore.edit { it[Keys.PREFERRED_CAR] = car.name }
    }

    suspend fun setPreferredCamera(camera: CameraMode) {
        context.dataStore.edit { it[Keys.PREFERRED_CAMERA] = camera.name }
    }
}
