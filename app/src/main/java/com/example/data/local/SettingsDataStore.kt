package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CallAnimationStyle
import com.example.data.model.InterfaceColorTheme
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
        val OUTGOING_ANIMATION = stringPreferencesKey("outgoing_animation")
        val INCOMING_ANIMATION = stringPreferencesKey("incoming_animation")
        val INTERFACE_COLOR_THEME = stringPreferencesKey("interface_color_theme")
        val CUSTOM_ACCENT_ARGB = longPreferencesKey("custom_accent_argb")
    }

    val settings: Flow<TelemetrySettings> = context.linkSettingsDataStore.data.map { prefs ->
        val profileName = prefs[Keys.SOUND_PROFILE] ?: SoundProfile.ORBITAL_PURE.name
        val profile = SoundProfile.entries.firstOrNull { it.name == profileName }
            ?: SoundProfile.ORBITAL_PURE
        val ringtoneName = prefs[Keys.RINGTONE_PRESET] ?: RingtonePreset.CRYSTAL_BEACON.name
        val ringtonePreset = RingtonePreset.entries.firstOrNull { it.name == ringtoneName }
            ?: RingtonePreset.CRYSTAL_BEACON
        val outAnimName = prefs[Keys.OUTGOING_ANIMATION] ?: CallAnimationStyle.ORBITAL_SATELLITE.name
        val outgoingAnim = CallAnimationStyle.entries.firstOrNull { it.name == outAnimName }
            ?: CallAnimationStyle.ORBITAL_SATELLITE
        val inAnimName = prefs[Keys.INCOMING_ANIMATION] ?: CallAnimationStyle.ORBITAL_SATELLITE.name
        val incomingAnim = CallAnimationStyle.entries.firstOrNull { it.name == inAnimName }
            ?: CallAnimationStyle.ORBITAL_SATELLITE
        val themeName = prefs[Keys.INTERFACE_COLOR_THEME] ?: InterfaceColorTheme.CYBER_CYAN.name
        val colorTheme = InterfaceColorTheme.entries.firstOrNull { it.name == themeName }
            ?: InterfaceColorTheme.CYBER_CYAN
        val customAccent = prefs[Keys.CUSTOM_ACCENT_ARGB] ?: InterfaceColorTheme.CYBER_CYAN.defaultArgb

        TelemetrySettings(
            soundEffectsEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            autoHandoffToDialer = prefs[Keys.AUTO_HANDOFF] ?: true,
            soundProfile = profile,
            ringtonePreset = ringtonePreset,
            systemRingtoneUri = prefs[Keys.SYSTEM_RINGTONE_URI]?.takeIf { it.isNotBlank() },
            systemRingtoneName = prefs[Keys.SYSTEM_RINGTONE_NAME]?.takeIf { it.isNotBlank() },
            outgoingAnimation = outgoingAnim,
            incomingAnimation = incomingAnim,
            interfaceColorTheme = colorTheme,
            customAccentArgb = customAccent,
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

    suspend fun setImportedRingtone(uri: String, name: String) {
        context.linkSettingsDataStore.edit {
            it[Keys.SYSTEM_RINGTONE_URI] = uri
            it[Keys.SYSTEM_RINGTONE_NAME] = name
            it[Keys.RINGTONE_PRESET] = RingtonePreset.SYSTEM_RINGTONE.name
        }
    }

    suspend fun setOutgoingAnimation(style: CallAnimationStyle) {
        context.linkSettingsDataStore.edit { it[Keys.OUTGOING_ANIMATION] = style.name }
    }

    suspend fun setIncomingAnimation(style: CallAnimationStyle) {
        context.linkSettingsDataStore.edit { it[Keys.INCOMING_ANIMATION] = style.name }
    }

    suspend fun setInterfaceColorTheme(theme: InterfaceColorTheme) {
        context.linkSettingsDataStore.edit { it[Keys.INTERFACE_COLOR_THEME] = theme.name }
    }

    suspend fun setCustomAccentArgb(argb: Long) {
        context.linkSettingsDataStore.edit {
            it[Keys.CUSTOM_ACCENT_ARGB] = argb
            it[Keys.INTERFACE_COLOR_THEME] = InterfaceColorTheme.CUSTOM.name
        }
    }
}
