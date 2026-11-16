package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.RingtonePreset
import com.example.data.model.TelemetrySettings
import com.example.data.repository.ContactsRepository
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
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LINK", appName)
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
}
