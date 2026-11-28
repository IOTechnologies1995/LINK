package com.example

import android.app.Application
import android.content.Context
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CallAnimationStyle
import com.example.data.model.InterfaceColorTheme
import com.example.data.model.RingtonePreset
import com.example.data.model.TelemetrySettings
import com.example.data.repository.ContactsRepository
import com.example.telephony.ActiveTelecomCallSnapshot
import com.example.telephony.CallController
import com.example.ui.LinkViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name and tagline from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("LINK", context.getString(R.string.app_name))
        assertEquals("SL8 Cellular", context.getString(R.string.app_tagline))
    }

    @Test
    fun `phone number normalization and matching`() {
        assertEquals("+18005550199", ContactsRepository.normalizeNumber("+1 (800) 555-0199"))
        assertTrue(ContactsRepository.numbersMatch("+1 (800) 555-0199", "8005550199"))
        assertFalse(ContactsRepository.numbersMatch("5550199", "5550100"))
    }

    @Test
    fun `rejectOrHangup clears active call and emits call ended event`() = runBlocking {
        val eventDeferred = async(kotlinx.coroutines.Dispatchers.Unconfined) {
            withTimeout(2000L) {
                CallController.callEndedEvents.first()
            }
        }
        CallController.rejectOrHangup()
        assertNull(CallController.activeCall.value)
        eventDeferred.await()
    }

    @Test
    fun `ending call clears manual transmission overlay`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LinkViewModel(app)
        vm.previewOutgoingSatellite()
        vm.rejectOrEndLiveCall()
        assertNull(vm.uiState.value.transmissionState)
    }

    @Test
    fun `ringtone presets include multiple choices and default to crystal beacon`() {
        assertEquals(7, RingtonePreset.entries.size)
        assertEquals(RingtonePreset.CRYSTAL_BEACON, TelemetrySettings().ringtonePreset)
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
    fun `custom animations and interface colors resolve accurately`() {
        assertEquals(6, CallAnimationStyle.entries.size)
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
