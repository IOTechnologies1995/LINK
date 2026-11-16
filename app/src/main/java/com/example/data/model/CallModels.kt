package com.example.data.model

enum class CallDirection {
    OUTGOING,
    INCOMING,
    MISSED,
}

enum class HistoryFilter {
    ALL,
    OUTGOING,
    INCOMING,
    MISSED,
}

enum class SoundProfile(val label: String, val description: String) {
    ORBITAL_PURE("Crystal Pure", "Clear quartz glass chimes & pure harmonic tails"),
    CYBER_PULSE("Quartz Shimmer", "Bright multi-overtone crystal resonance"),
    STEALTH_LOW("Deep Crystal", "Warm low-octave translucent glass tones"),
}

enum class RingtonePreset(val label: String, val description: String) {
    CRYSTAL_BEACON("Crystal Beacon", "Classic rising 3-note C-Lydian downlink chime"),
    ORBITAL_AURORA("Orbital Aurora", "Floating 5-note ambient glass cascade"),
    QUANTUM_PULSE("Quantum Pulse", "Crisp rhythmic dual-harmonic telemetry ping"),
    SOLAR_WIND("Solar Wind", "Warm low-mid harmonic swells & velvety bell tail"),
    NEBULA_CHIME("Nebula Chime", "Starry pentatonic arpeggio with glassy shimmer"),
    ECLIPSE_SIGNAL("Eclipse Signal", "Minimalist deep-space radar ping & echo"),
    SYSTEM_RINGTONE("Device Ringtone", "Choose any ringtone from your phone's library"),
}

enum class TransmissionPhase {
    ACQUIRING_SATELLITE,
    UPLINK_LOCKED,
    INCOMING_RINGING,
    CARRIER_ACTIVE,
}

data class SatelliteTransmissionState(
    val phase: TransmissionPhase,
    val direction: CallDirection,
    val targetName: String?,
    val phoneNumber: String,
    val isPreview: Boolean = false,
    val isLiveTelecomCall: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false,
    val startedAtMillis: Long = System.currentTimeMillis(),
)

data class ContactItem(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val label: String = "MOBILE",
    val isPinned: Boolean = false,
)

data class CallHistoryItem(
    val id: Long,
    val contactName: String?,
    val phoneNumber: String,
    val direction: CallDirection,
    val statusLabel: String,
    val timestampMillis: Long,
    val durationSeconds: Int,
    val isSystemLog: Boolean = false,
)

data class TelemetrySettings(
    val soundEffectsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val autoHandoffToDialer: Boolean = true,
    val soundProfile: SoundProfile = SoundProfile.ORBITAL_PURE,
    val ringtonePreset: RingtonePreset = RingtonePreset.CRYSTAL_BEACON,
    val systemRingtoneUri: String? = null,
    val systemRingtoneName: String? = null,
)

data class CarrierStatus(
    val operatorName: String,
    val isSimReady: Boolean,
)

enum class CellularCallState {
    IDLE,
    RINGING,
    OFFHOOK,
}
