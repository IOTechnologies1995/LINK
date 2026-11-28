package com.example

import android.telecom.Call
import android.telecom.CallAudioState
import com.example.data.model.CallAnimationStyle
import com.example.data.model.InterfaceColorTheme
import com.example.data.model.RingtonePreset
import com.example.data.model.TelemetrySettings
import com.example.data.repository.ContactsRepository
import com.example.telephony.ActiveTelecomCallSnapshot
import com.example.telephony.CallController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkLogicUnitTest {

    @Test
    fun `phone number normalization and matching`() {
        assertEquals("+18005550199", ContactsRepository.normalizeNumber("+1 (800) 555-0199"))
        assertTrue(ContactsRepository.numbersMatch("+1 (800) 555-0199", "8005550199"))
        assertFalse(ContactsRepository.numbersMatch("5550199", "5550100"))
    }

    @Suppress("DEPRECATION")
    @Test
    fun `proximity lock engages on active earpiece calls and disengages on speaker or ringing`() {
        val activeEarpiece = ActiveTelecomCallSnapshot(
            state = Call.STATE_ACTIVE,
            isIncoming = false,
            phoneNumber = "5550100",
            callerDisplayName = null,
            connectTimeMillis = 0L,
            isMuted = false,
            isSpeakerOn = false,
            audioRoute = CallAudioState.ROUTE_EARPIECE,
            canHold = true,
        )
        assertTrue(CallController.shouldEngageProximityLock(activeEarpiece))
        assertTrue(CallController.shouldEngageProximityLock(activeEarpiece.copy(state = Call.STATE_DIALING)))
        assertFalse(CallController.shouldEngageProximityLock(activeEarpiece.copy(state = Call.STATE_RINGING)))
        assertFalse(CallController.shouldEngageProximityLock(activeEarpiece.copy(isSpeakerOn = true, audioRoute = CallAudioState.ROUTE_SPEAKER)))
        assertFalse(CallController.shouldEngageProximityLock(activeEarpiece.copy(audioRoute = CallAudioState.ROUTE_BLUETOOTH)))
        assertFalse(CallController.shouldEngageProximityLock(null))
    }

    @Test
    fun `custom animations ringtones and interface colors resolve accurately`() {
        assertEquals(6, CallAnimationStyle.entries.size)
        assertEquals(7, RingtonePreset.entries.size)
        val settings = TelemetrySettings(
            outgoingAnimation = CallAnimationStyle.HYPERSPACE_TUNNEL,
            incomingAnimation = CallAnimationStyle.RADAR_SWEEP,
            interfaceColorTheme = InterfaceColorTheme.CUSTOM,
            customAccentArgb = 0xFFFF6600L,
        )
        assertEquals(CallAnimationStyle.HYPERSPACE_TUNNEL, settings.outgoingAnimation)
        assertEquals(CallAnimationStyle.RADAR_SWEEP, settings.incomingAnimation)
        assertEquals(0xFFFF6600L, settings.activeAccentArgb)
    }
}
