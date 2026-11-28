package com.example.data.repository

import android.content.Intent
import com.example.data.local.CallHistoryDao
import com.example.data.local.CallHistoryEntity
import com.example.data.local.PinnedContactDao
import com.example.data.local.PinnedContactEntity
import com.example.data.local.SettingsDataStore
import com.example.data.model.CallAnimationStyle
import com.example.data.model.CallDirection
import com.example.data.model.CallHistoryItem
import com.example.data.model.CarrierStatus
import com.example.data.model.ContactItem
import com.example.data.model.InterfaceColorTheme
import com.example.data.model.RingtonePreset
import com.example.data.model.SoundProfile
import com.example.data.model.TelemetrySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class LinkRepository(
    private val callHistoryDao: CallHistoryDao,
    private val pinnedContactDao: PinnedContactDao,
    private val contactsRepository: ContactsRepository,
    private val settingsDataStore: SettingsDataStore,
) {
    val settings: Flow<TelemetrySettings> = settingsDataStore.settings

    val localCallHistory: Flow<List<CallHistoryItem>> = callHistoryDao.observeAll().map { entities ->
        entities.map { entity ->
            CallHistoryItem(
                id = entity.id,
                contactName = entity.contactName,
                phoneNumber = entity.phoneNumber,
                direction = runCatching { CallDirection.valueOf(entity.direction) }
                    .getOrDefault(CallDirection.OUTGOING),
                statusLabel = entity.statusLabel,
                timestampMillis = entity.timestampMillis,
                durationSeconds = entity.durationSeconds,
                isSystemLog = false,
            )
        }
    }

    val pinnedNumbers: Flow<Set<String>> = pinnedContactDao.observePinned().map { list ->
        list.map { it.normalizedNumber }.toSet()
    }

    val pinnedContacts: Flow<List<ContactItem>> = pinnedContactDao.observePinned().map { list ->
        list.map { pinned ->
            ContactItem(
                id = "pinned_${pinned.normalizedNumber}",
                name = pinned.displayName,
                phoneNumber = pinned.phoneNumber,
                normalizedNumber = pinned.normalizedNumber,
                label = "PINNED",
                isPinned = true,
            )
        }
    }

    fun observeMergedContacts(deviceContactsFlow: Flow<List<ContactItem>>): Flow<List<ContactItem>> {
        return combine(deviceContactsFlow, pinnedNumbers) { deviceList, pinnedSet ->
            deviceList.map { contact ->
                contact.copy(isPinned = pinnedSet.contains(contact.normalizedNumber))
            }
        }
    }

    suspend fun loadDeviceContacts(): List<ContactItem> = contactsRepository.loadDeviceContacts()

    suspend fun loadSystemCallLog(): List<CallHistoryItem> = contactsRepository.loadSystemCallLog()

    fun hasContactsPermission(): Boolean = contactsRepository.hasContactsPermission()

    fun hasPhoneStatePermission(): Boolean = contactsRepository.hasPhoneStatePermission()

    fun hasCallPhonePermission(): Boolean = contactsRepository.hasCallPhonePermission()

    fun hasCallLogPermission(): Boolean = contactsRepository.hasCallLogPermission()

    fun isDefaultDialer(): Boolean = contactsRepository.isDefaultDialer()

    fun createDefaultDialerIntent(): Intent? = contactsRepository.createDefaultDialerIntent()

    fun readCarrierStatus(): CarrierStatus = contactsRepository.readCarrierStatus()

    suspend fun logCall(
        contactName: String?,
        phoneNumber: String,
        direction: CallDirection,
        statusLabel: String,
        durationSeconds: Int = 0,
    ): Long {
        return callHistoryDao.insert(
            CallHistoryEntity(
                contactName = contactName,
                phoneNumber = phoneNumber,
                direction = direction.name,
                statusLabel = statusLabel,
                timestampMillis = System.currentTimeMillis(),
                durationSeconds = durationSeconds,
            )
        )
    }

    suspend fun updateCallStatus(id: Long, durationSeconds: Int, statusLabel: String) {
        callHistoryDao.updateStatus(id, durationSeconds, statusLabel)
    }

    suspend fun deleteHistoryItem(item: CallHistoryItem) {
        if (item.isSystemLog) {
            contactsRepository.deleteSystemCallLogEntry(item.id)
        } else {
            callHistoryDao.deleteById(item.id)
        }
    }

    suspend fun clearHistory() {
        contactsRepository.clearSystemCallLog()
        callHistoryDao.clearAll()
    }

    suspend fun togglePin(contact: ContactItem) {
        if (contact.isPinned) {
            pinnedContactDao.unpin(contact.normalizedNumber)
        } else {
            pinnedContactDao.pin(
                PinnedContactEntity(
                    normalizedNumber = contact.normalizedNumber,
                    displayName = contact.name,
                    phoneNumber = contact.phoneNumber,
                    pinnedAtMillis = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) = settingsDataStore.setSoundEffectsEnabled(enabled)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean) = settingsDataStore.setHapticFeedbackEnabled(enabled)
    suspend fun setAutoHandoffToDialer(enabled: Boolean) = settingsDataStore.setAutoHandoffToDialer(enabled)
    suspend fun setSoundProfile(profile: SoundProfile) = settingsDataStore.setSoundProfile(profile)
    suspend fun setRingtonePreset(preset: RingtonePreset) = settingsDataStore.setRingtonePreset(preset)
    suspend fun setSystemRingtone(uri: String?, name: String?) = settingsDataStore.setSystemRingtone(uri, name)
    suspend fun setOutgoingAnimation(style: CallAnimationStyle) = settingsDataStore.setOutgoingAnimation(style)
    suspend fun setIncomingAnimation(style: CallAnimationStyle) = settingsDataStore.setIncomingAnimation(style)
    suspend fun setInterfaceColorTheme(theme: InterfaceColorTheme) = settingsDataStore.setInterfaceColorTheme(theme)
    suspend fun setCustomAccentArgb(argb: Long) = settingsDataStore.setCustomAccentArgb(argb)
}
