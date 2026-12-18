package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.ControlMode
import com.example.game.TrackId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_rush_prefs")

data class UserSettings(
    val selectedCarId: String = "apex_gtr",
    val selectedTrackId: String = TrackId.NEON_HIGHWAY.id,
    val controlMode: ControlMode = ControlMode.TOUCH,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SELECTED_CAR_ID = stringPreferencesKey("selected_car_id")
        val SELECTED_TRACK_ID = stringPreferencesKey("selected_track_id")
        val CONTROL_MODE = stringPreferencesKey("control_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            selectedCarId = prefs[Keys.SELECTED_CAR_ID] ?: "apex_gtr",
            selectedTrackId = prefs[Keys.SELECTED_TRACK_ID] ?: TrackId.NEON_HIGHWAY.id,
            controlMode = prefs[Keys.CONTROL_MODE]?.let { raw ->
                ControlMode.entries.firstOrNull { it.name == raw }
            } ?: ControlMode.TOUCH,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        )
    }

    suspend fun setSelectedCarId(carId: String) {
        context.dataStore.edit { it[Keys.SELECTED_CAR_ID] = carId }
    }

    suspend fun setSelectedTrackId(trackId: String) {
        context.dataStore.edit { it[Keys.SELECTED_TRACK_ID] = trackId }
    }

    suspend fun setControlMode(mode: ControlMode) {
        context.dataStore.edit { it[Keys.CONTROL_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }
}
