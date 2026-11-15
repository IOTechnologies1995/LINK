package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.ContactsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
