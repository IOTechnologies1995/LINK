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

enum class CallAnimationStyle(val label: String, val description: String) {
    ORBITAL_SATELLITE("Orbital Satellite", "Hovering satellite craft with telemetry signal beam"),
    RADAR_SWEEP("Radar Sweep", "Rotating tactical sonar sweep with pulsing target blips"),
    QUANTUM_CORE("Quantum Core", "Multi-axis gyroscope rings orbiting a plasma nucleus"),
    WAVE_MATRIX("Wave Matrix", "Harmonic carrier waveforms & live frequency spectrum"),
    HEX_GRID_PULSE("Hex Lattice", "Geometric hexagonal shield radiating energy shockwaves"),
    HYPERSPACE_TUNNEL("Warp Tunnel", "Concentric deep-space vector warp conduits"),
}

enum class InterfaceColorTheme(val label: String, val defaultArgb: Long) {
    CYBER_CYAN("Cyber Cyan", 0xFF00F0FFL),
    EMERALD_MATRIX("Emerald", 0xFF00E676L),
    SOLAR_AMBER("Solar Amber", 0xFFFFB300L),
    CRIMSON_PULSE("Crimson", 0xFFFF3B5CL),
    ULTRAVIOLET("Ultraviolet", 0xFFB366FFL),
    COBALT_ION("Cobalt Ion", 0xFF3D8BFFL),
    ICE_TITANIUM("Titanium", 0xFFE2F1FFL),
    CUSTOM("Custom", 0xFF00F0FFL),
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
    val outgoingAnimation: CallAnimationStyle = CallAnimationStyle.ORBITAL_SATELLITE,
    val incomingAnimation: CallAnimationStyle = CallAnimationStyle.ORBITAL_SATELLITE,
    val interfaceColorTheme: InterfaceColorTheme = InterfaceColorTheme.CYBER_CYAN,
    val customAccentArgb: Long = 0xFF00F0FFL,
) {
    val activeAccentArgb: Long
        get() = if (interfaceColorTheme == InterfaceColorTheme.CUSTOM) {
            customAccentArgb
        } else {
            interfaceColorTheme.defaultArgb
        }
}

data class CarrierStatus(
    val operatorName: String,
    val isSimReady: Boolean,
)

enum class CellularCallState {
    IDLE,
    RINGING,
    OFFHOOK,
}
