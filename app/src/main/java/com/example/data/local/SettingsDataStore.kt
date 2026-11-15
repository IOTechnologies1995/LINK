package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SoundProfile
import com.example.data.model.TelemetrySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.linkSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "link_telemetry_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val AUTO_HANDOFF = booleanPreferencesKey("auto_handoff_to_dialer")
        val SOUND_PROFILE = stringPreferencesKey("sound_profile")
    }

    val settings: Flow<TelemetrySettings> = context.linkSettingsDataStore.data.map { prefs ->
        val profileName = prefs[Keys.SOUND_PROFILE] ?: SoundProfile.ORBITAL_PURE.name
        val profile = SoundProfile.entries.firstOrNull { it.name == profileName }
            ?: SoundProfile.ORBITAL_PURE
        TelemetrySettings(
            soundEffectsEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            autoHandoffToDialer = prefs[Keys.AUTO_HANDOFF] ?: true,
            soundProfile = profile,
        )
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.linkSettingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.linkSettingsDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setAutoHandoffToDialer(enabled: Boolean) {
        context.linkSettingsDataStore.edit { it[Keys.AUTO_HANDOFF] = enabled }
    }

    suspend fun setSoundProfile(profile: SoundProfile) {
        context.linkSettingsDataStore.edit { it[Keys.SOUND_PROFILE] = profile.name }
    }
}
