package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.RingtonePreset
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
        val RINGTONE_PRESET = stringPreferencesKey("ringtone_preset")
        val SYSTEM_RINGTONE_URI = stringPreferencesKey("system_ringtone_uri")
        val SYSTEM_RINGTONE_NAME = stringPreferencesKey("system_ringtone_name")
    }

    val settings: Flow<TelemetrySettings> = context.linkSettingsDataStore.data.map { prefs ->
        val profileName = prefs[Keys.SOUND_PROFILE] ?: SoundProfile.ORBITAL_PURE.name
        val profile = SoundProfile.entries.firstOrNull { it.name == profileName }
            ?: SoundProfile.ORBITAL_PURE
        val ringtoneName = prefs[Keys.RINGTONE_PRESET] ?: RingtonePreset.CRYSTAL_BEACON.name
        val ringtonePreset = RingtonePreset.entries.firstOrNull { it.name == ringtoneName }
            ?: RingtonePreset.CRYSTAL_BEACON
        TelemetrySettings(
            soundEffectsEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            autoHandoffToDialer = prefs[Keys.AUTO_HANDOFF] ?: true,
            soundProfile = profile,
            ringtonePreset = ringtonePreset,
            systemRingtoneUri = prefs[Keys.SYSTEM_RINGTONE_URI]?.takeIf { it.isNotBlank() },
            systemRingtoneName = prefs[Keys.SYSTEM_RINGTONE_NAME]?.takeIf { it.isNotBlank() },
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

    suspend fun setRingtonePreset(preset: RingtonePreset) {
        context.linkSettingsDataStore.edit { it[Keys.RINGTONE_PRESET] = preset.name }
    }

    suspend fun setSystemRingtone(uri: String?, name: String?) {
        context.linkSettingsDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.SYSTEM_RINGTONE_URI)
            } else {
                prefs[Keys.SYSTEM_RINGTONE_URI] = uri
            }
            if (name.isNullOrBlank()) {
                prefs.remove(Keys.SYSTEM_RINGTONE_NAME)
            } else {
                prefs[Keys.SYSTEM_RINGTONE_NAME] = name
            }
        }
    }
}
