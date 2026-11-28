package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.Call
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.local.LinkDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.CallAnimationStyle
import com.example.data.model.CallDirection
import com.example.data.model.CallHistoryItem
import com.example.data.model.CarrierStatus
import com.example.data.model.CellularCallState
import com.example.data.model.ContactItem
import com.example.data.model.HistoryFilter
import com.example.data.model.InterfaceColorTheme
import com.example.data.model.RingtonePreset
import com.example.data.model.SatelliteTransmissionState
import com.example.data.model.SoundProfile
import com.example.data.model.TelemetrySettings
import com.example.data.model.TransmissionPhase
import com.example.data.repository.ContactsRepository
import com.example.data.repository.LinkRepository
import com.example.telephony.CallController
import com.example.telephony.CallStateMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CallLaunchRequest {
    data class DirectPlaceCall(val phoneNumber: String) : CallLaunchRequest
    data class SystemDialerFallback(val phoneNumber: String) : CallLaunchRequest
}

data class LinkUiState(
    val dialedNumber: String = "",
    val matchedContact: ContactItem? = null,
    val contacts: List<ContactItem> = emptyList(),
    val pinnedContacts: List<ContactItem> = emptyList(),
    val contactsSearchQuery: String = "",
    val historyItems: List<CallHistoryItem> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val hasContactsPermission: Boolean = false,
    val hasPhoneStatePermission: Boolean = false,
    val hasCallPhonePermission: Boolean = false,
    val hasCallLogPermission: Boolean = false,
    val isDefaultDialer: Boolean = false,
    val isLoadingContacts: Boolean = false,
    val carrierStatus: CarrierStatus = CarrierStatus("CELLULAR NODE", false),
    val settings: TelemetrySettings = TelemetrySettings(),
    val transmissionState: SatelliteTransmissionState? = null,
    val isSettingsSheetOpen: Boolean = false,
    val previewingRingtone: RingtonePreset? = null,
)

class LinkViewModel(application: Application) : AndroidViewModel(application) {
    private val database = LinkDatabase.getInstance(application)
    private val contactsRepository = ContactsRepository(application)
    private val settingsDataStore = SettingsDataStore(application)
    private val repository = LinkRepository(
        callHistoryDao = database.callHistoryDao(),
        pinnedContactDao = database.pinnedContactDao(),
        contactsRepository = contactsRepository,
        settingsDataStore = settingsDataStore,
    )
    private val soundEngine = SoundEngine()
    private val callStateMonitor = CallStateMonitor(application)

    private val _dialedNumber = MutableStateFlow("")
    private val _contactsSearchQuery = MutableStateFlow("")
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val _deviceContacts = MutableStateFlow<List<ContactItem>>(emptyList())
    private val _systemCallLog = MutableStateFlow<List<CallHistoryItem>>(emptyList())
    private val _hasContactsPermission = MutableStateFlow(repository.hasContactsPermission())
    private val _hasPhoneStatePermission = MutableStateFlow(repository.hasPhoneStatePermission())
    private val _hasCallPhonePermission = MutableStateFlow(repository.hasCallPhonePermission())
    private val _hasCallLogPermission = MutableStateFlow(repository.hasCallLogPermission())
    private val _isDefaultDialer = MutableStateFlow(repository.isDefaultDialer())
    private val _isLoadingContacts = MutableStateFlow(false)
    private val _carrierStatus = MutableStateFlow(repository.readCarrierStatus())
    private val _manualTransmissionState = MutableStateFlow<SatelliteTransmissionState?>(null)
    private val _isSettingsSheetOpen = MutableStateFlow(false)
    private val _previewingRingtone = MutableStateFlow<RingtonePreset?>(null)

    private val _callLaunchEvents = MutableSharedFlow<CallLaunchRequest>(extraBufferCapacity = 1)
    val callLaunchEvents: SharedFlow<CallLaunchRequest> = _callLaunchEvents.asSharedFlow()

    private var uplinkJob: Job? = null
    private var activeCallHistoryId: Long? = null
    private var lastObservedCallState = CellularCallState.IDLE
    private var lastTelecomState: Int? = null

    private val mergedContacts = repository.observeMergedContacts(_deviceContacts)

    private data class PermissionsSnapshot(
        val contacts: Boolean,
        val phoneState: Boolean,
        val callPhone: Boolean,
        val callLog: Boolean,
        val defaultDialer: Boolean,
        val loading: Boolean,
        val carrier: CarrierStatus,
    )

    private val permissionsFlow = combine(
        _hasContactsPermission,
        _hasPhoneStatePermission,
        _hasCallPhonePermission,
        _hasCallLogPermission,
        _isDefaultDialer,
        _isLoadingContacts,
        _carrierStatus,
    ) { arr ->
        PermissionsSnapshot(
            contacts = arr[0] as Boolean,
            phoneState = arr[1] as Boolean,
            callPhone = arr[2] as Boolean,
            callLog = arr[3] as Boolean,
            defaultDialer = arr[4] as Boolean,
            loading = arr[5] as Boolean,
            carrier = arr[6] as CarrierStatus,
        )
    }

    val uiState: StateFlow<LinkUiState> = combine(
        _dialedNumber,
        mergedContacts,
        repository.pinnedContacts,
        _contactsSearchQuery,
        _systemCallLog,
        repository.localCallHistory,
        _historyFilter,
        permissionsFlow,
        repository.settings,
        _manualTransmissionState,
        CallController.activeCall,
        _isSettingsSheetOpen,
        _previewingRingtone,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val number = values[0] as String
        @Suppress("UNCHECKED_CAST")
        val contacts = values[1] as List<ContactItem>
        @Suppress("UNCHECKED_CAST")
        val pinned = values[2] as List<ContactItem>
        val search = values[3] as String
        @Suppress("UNCHECKED_CAST")
        val systemLogs = values[4] as List<CallHistoryItem>
        @Suppress("UNCHECKED_CAST")
        val localLogs = values[5] as List<CallHistoryItem>
        val filter = values[6] as HistoryFilter
        val perms = values[7] as PermissionsSnapshot
        val settings = values[8] as TelemetrySettings
        val manualTx = values[9] as SatelliteTransmissionState?
        val liveTelecom = values[10] as com.example.telephony.ActiveTelecomCallSnapshot?
        val sheetOpen = values[11] as Boolean
        val previewingRingtone = values[12] as RingtonePreset?

        val matched = if (number.length >= 3) {
            (contacts + pinned).firstOrNull {
                ContactsRepository.numbersMatch(it.phoneNumber, number)
            }
        } else null

        val filteredContacts = if (search.isBlank()) {
            contacts
        } else {
            val q = search.trim()
            contacts.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.phoneNumber.contains(q, ignoreCase = true)
            }
        }

        val combinedHistory = if (perms.callLog) systemLogs else localLogs
        val filteredHistory = when (filter) {
            HistoryFilter.ALL -> combinedHistory
            HistoryFilter.OUTGOING -> combinedHistory.filter { it.direction == CallDirection.OUTGOING }
            HistoryFilter.INCOMING -> combinedHistory.filter { it.direction == CallDirection.INCOMING }
            HistoryFilter.MISSED -> combinedHistory.filter { it.direction == CallDirection.MISSED }
        }

        val effectiveTransmission = if (liveTelecom != null) {
            val resolvedName = liveTelecom.callerDisplayName ?: (contacts + pinned).firstOrNull {
                ContactsRepository.numbersMatch(it.phoneNumber, liveTelecom.phoneNumber)
            }?.name
            val phase = when (liveTelecom.state) {
                Call.STATE_RINGING -> TransmissionPhase.INCOMING_RINGING
                Call.STATE_DIALING, Call.STATE_CONNECTING -> TransmissionPhase.ACQUIRING_SATELLITE
                Call.STATE_ACTIVE, Call.STATE_HOLDING -> TransmissionPhase.CARRIER_ACTIVE
                else -> TransmissionPhase.UPLINK_LOCKED
            }
            SatelliteTransmissionState(
                phase = phase,
                direction = if (liveTelecom.isIncoming) CallDirection.INCOMING else CallDirection.OUTGOING,
                targetName = resolvedName,
                phoneNumber = liveTelecom.phoneNumber,
                isPreview = false,
                isLiveTelecomCall = true,
                isMuted = liveTelecom.isMuted,
                isSpeakerOn = liveTelecom.isSpeakerOn,
                isOnHold = liveTelecom.state == Call.STATE_HOLDING,
                startedAtMillis = liveTelecom.connectTimeMillis,
            )
        } else {
            manualTx
        }

        LinkUiState(
            dialedNumber = number,
            matchedContact = matched,
            contacts = filteredContacts,
            pinnedContacts = pinned,
            contactsSearchQuery = search,
            historyItems = filteredHistory,
            historyFilter = filter,
            hasContactsPermission = perms.contacts,
            hasPhoneStatePermission = perms.phoneState,
            hasCallPhonePermission = perms.callPhone,
            hasCallLogPermission = perms.callLog,
            isDefaultDialer = perms.defaultDialer,
            isLoadingContacts = perms.loading,
            carrierStatus = perms.carrier,
            settings = settings,
            transmissionState = effectiveTransmission,
            isSettingsSheetOpen = sheetOpen,
            previewingRingtone = previewingRingtone,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LinkUiState(),
    )

    init {
        viewModelScope.launch {
            CallController.callEndedEvents.collect {
                soundEngine.stopBeacon()
                val settings = uiState.value.settings
                soundEngine.playTerminate(settings.soundProfile, settings.soundEffectsEnabled)
                _manualTransmissionState.value = null
                delay(450L)
                refreshCallLog()
            }
        }
        refreshPermissionsAndData()
        observeTelecomLiveCallAudio()
        observeCellularCallStates()
    }

    fun createDefaultDialerIntent(): Intent? = repository.createDefaultDialerIntent()

    fun refreshPermissionsAndData() {
        val contactsOk = repository.hasContactsPermission()
        val phoneOk = repository.hasPhoneStatePermission()
        val callPhoneOk = repository.hasCallPhonePermission()
        val callLogOk = repository.hasCallLogPermission()
        val defaultDialer = repository.isDefaultDialer()

        _hasContactsPermission.value = contactsOk
        _hasPhoneStatePermission.value = phoneOk
        _hasCallPhonePermission.value = callPhoneOk
        _hasCallLogPermission.value = callLogOk
        _isDefaultDialer.value = defaultDialer
        _carrierStatus.value = repository.readCarrierStatus()

        if (CallController.activeCall.value == null && _manualTransmissionState.value?.isPreview == false) {
            _manualTransmissionState.value = null
        }

        if (phoneOk && !defaultDialer) {
            callStateMonitor.startIfPermitted()
        } else if (defaultDialer) {
            callStateMonitor.stop()
        }
        if (contactsOk) {
            loadContacts()
        }
        if (callLogOk) {
            refreshCallLog()
        }
    }

    private fun loadContacts() {
        viewModelScope.launch {
            _isLoadingContacts.value = true
            _deviceContacts.value = repository.loadDeviceContacts()
            _isLoadingContacts.value = false
        }
    }

    private fun refreshCallLog() {
        viewModelScope.launch {
            if (repository.hasCallLogPermission()) {
                _systemCallLog.value = repository.loadSystemCallLog()
            }
        }
    }

    private fun observeTelecomLiveCallAudio() {
        viewModelScope.launch {
            CallController.activeCall.collect { snapshot ->
                val settings = uiState.value.settings
                if (snapshot != null && _manualTransmissionState.value?.isPreview == false) {
                    _manualTransmissionState.value = null
                }
                val newState = snapshot?.state
                if (newState == lastTelecomState) return@collect
                lastTelecomState = newState

                when (newState) {
                    Call.STATE_RINGING -> {
                        _previewingRingtone.value = null
                        soundEngine.startIncomingBeacon(
                            context = getApplication(),
                            ringtone = settings.ringtonePreset,
                            systemRingtoneUri = settings.systemRingtoneUri,
                            profile = settings.soundProfile,
                            enabled = settings.soundEffectsEnabled,
                            isLiveSystemCall = true,
                        )
                        pulseHaptic(45L)
                    }
                    Call.STATE_ACTIVE -> {
                        soundEngine.stopBeacon()
                        _manualTransmissionState.value = null
                    }
                    Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED, null -> {
                        soundEngine.stopBeacon()
                        if (_manualTransmissionState.value?.isPreview == false) {
                            _manualTransmissionState.value = null
                        }
                    }
                    else -> {
                        soundEngine.stopBeacon()
                    }
                }
            }
        }
    }

    private fun observeCellularCallStates() {
        viewModelScope.launch {
            callStateMonitor.callState.collect { newState ->
                if (repository.isDefaultDialer() || CallController.activeCall.value != null) {
                    return@collect
                }
                if (newState == lastObservedCallState) return@collect
                val previous = lastObservedCallState
                lastObservedCallState = newState
                val currentSettings = uiState.value.settings

                when (newState) {
                    CellularCallState.RINGING -> {
                        _previewingRingtone.value = null
                        soundEngine.startIncomingBeacon(
                            context = getApplication(),
                            ringtone = currentSettings.ringtonePreset,
                            systemRingtoneUri = currentSettings.systemRingtoneUri,
                            profile = currentSettings.soundProfile,
                            enabled = currentSettings.soundEffectsEnabled,
                            isLiveSystemCall = true,
                        )
                        pulseHaptic(45L)
                        activeCallHistoryId = repository.logCall(
                            contactName = "INCOMING TRANSMISSION",
                            phoneNumber = "CARRIER LINE",
                            direction = CallDirection.INCOMING,
                            statusLabel = "RINGING DETECTED",
                        )
                        _manualTransmissionState.value = SatelliteTransmissionState(
                            phase = TransmissionPhase.INCOMING_RINGING,
                            direction = CallDirection.INCOMING,
                            targetName = "INCOMING CELLULAR",
                            phoneNumber = "CARRIER LINE",
                            isPreview = false,
                        )
                    }

                    CellularCallState.OFFHOOK -> {
                        soundEngine.stopBeacon()
                        val currentTx = _manualTransmissionState.value
                        if (currentTx != null && !currentTx.isPreview) {
                            _manualTransmissionState.value = currentTx.copy(
                                phase = TransmissionPhase.CARRIER_ACTIVE,
                            )
                        }
                        activeCallHistoryId?.let { id ->
                            repository.updateCallStatus(id, 0, "ACTIVE CALL")
                        }
                    }

                    CellularCallState.IDLE -> {
                        soundEngine.stopBeacon()
                        if (previous == CellularCallState.OFFHOOK || previous == CellularCallState.RINGING) {
                            val tx = _manualTransmissionState.value
                            if (tx != null && !tx.isPreview) {
                                val elapsedSec = ((System.currentTimeMillis() - tx.startedAtMillis) / 1000L)
                                    .toInt()
                                    .coerceAtLeast(0)
                                activeCallHistoryId?.let { id ->
                                    val label = if (previous == CellularCallState.RINGING) "MISSED / ENDED" else "COMPLETED"
                                    repository.updateCallStatus(id, elapsedSec, label)
                                }
                                activeCallHistoryId = null
                                _manualTransmissionState.value = null
                                soundEngine.playTerminate(
                                    profile = currentSettings.soundProfile,
                                    enabled = currentSettings.soundEffectsEnabled,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun onExternalDialNumber(rawNumber: String) {
        val cleaned = rawNumber.filter { it.isDigit() || it in setOf('+', '*', '#') }.take(24)
        if (cleaned.isNotEmpty()) {
            _dialedNumber.value = cleaned
        }
    }

    fun onDialKeyPressed(symbol: Char) {
        if (_dialedNumber.value.length >= 24) return
        _dialedNumber.value += symbol
        val settings = uiState.value.settings
        soundEngine.playDialKey(symbol, settings.soundProfile, settings.soundEffectsEnabled)
        pulseHaptic(18L)
    }

    fun onLongPressZero() {
        if (_dialedNumber.value.length >= 24) return
        _dialedNumber.value += '+'
        val settings = uiState.value.settings
        soundEngine.playDialKey('+', settings.soundProfile, settings.soundEffectsEnabled)
        pulseHaptic(28L)
    }

    fun onBackspace() {
        val current = _dialedNumber.value
        if (current.isNotEmpty()) {
            _dialedNumber.value = current.dropLast(1)
            val settings = uiState.value.settings
            soundEngine.playBackspace(settings.soundProfile, settings.soundEffectsEnabled)
            pulseHaptic(15L)
        }
    }

    fun onClearNumber() {
        if (_dialedNumber.value.isNotEmpty()) {
            _dialedNumber.value = ""
            val settings = uiState.value.settings
            soundEngine.playBackspace(settings.soundProfile, settings.soundEffectsEnabled)
            pulseHaptic(24L)
        }
    }

    fun onPasteNumber(raw: String) {
        val cleaned = raw.filter { it.isDigit() || it in setOf('+', '*', '#') }.take(24)
        if (cleaned.isNotEmpty()) {
            _dialedNumber.value = cleaned
            playUiClick()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _contactsSearchQuery.value = query
    }

    fun onHistoryFilterChanged(filter: HistoryFilter) {
        _historyFilter.value = filter
        playUiClick()
    }

    fun initiateCall(phoneNumber: String, contactName: String? = null) {
        val sanitized = phoneNumber.trim()
        if (sanitized.isBlank()) return

        val resolvedName = contactName ?: uiState.value.matchedContact?.name
        val settings = uiState.value.settings
        uplinkJob?.cancel()
        soundEngine.stopBeacon()
        soundEngine.playUplinkSequence(settings.soundProfile, settings.soundEffectsEnabled)
        pulseHaptic(40L)

        val isDefault = repository.isDefaultDialer()
        val canPlaceDirectly = isDefault || repository.hasCallPhonePermission()

        _manualTransmissionState.value = SatelliteTransmissionState(
            phase = TransmissionPhase.ACQUIRING_SATELLITE,
            direction = CallDirection.OUTGOING,
            targetName = resolvedName,
            phoneNumber = sanitized,
            isPreview = false,
            isLiveTelecomCall = canPlaceDirectly,
        )

        uplinkJob = viewModelScope.launch {
            if (!repository.hasCallLogPermission()) {
                activeCallHistoryId = repository.logCall(
                    contactName = resolvedName,
                    phoneNumber = sanitized,
                    direction = CallDirection.OUTGOING,
                    statusLabel = if (canPlaceDirectly) "CELLULAR CALL" else "CARRIER HANDOFF",
                )
            }
            if (canPlaceDirectly) {
                delay(350L)
                _callLaunchEvents.tryEmit(CallLaunchRequest.DirectPlaceCall(sanitized))
                delay(800L)
                if (CallController.activeCall.value == null) {
                    if (isDefault) {
                        _manualTransmissionState.value = _manualTransmissionState.value?.copy(
                            phase = TransmissionPhase.UPLINK_LOCKED,
                        )
                        // Safety clear if Telecom never attached a call (e.g., invalid number / airplane mode)
                        delay(3000L)
                        if (CallController.activeCall.value == null && _manualTransmissionState.value?.isPreview == false) {
                            _manualTransmissionState.value = null
                        }
                    } else {
                        // System dialer took over because LINK is not default dialer
                        delay(600L)
                        if (_manualTransmissionState.value?.isPreview == false) {
                            _manualTransmissionState.value = null
                        }
                    }
                }
            } else {
                delay(1150L)
                val current = _manualTransmissionState.value ?: return@launch
                _manualTransmissionState.value = current.copy(phase = TransmissionPhase.UPLINK_LOCKED)
                if (settings.autoHandoffToDialer) {
                    delay(450L)
                    _callLaunchEvents.tryEmit(CallLaunchRequest.SystemDialerFallback(sanitized))
                    _manualTransmissionState.value = null
                }
            }
        }
    }

    fun handoffToDialerNow() {
        val tx = _manualTransmissionState.value ?: return
        if (tx.isPreview) {
            dismissTransmissionOverlay()
            return
        }
        uplinkJob?.cancel()
        playUiClick()
        if (repository.isDefaultDialer() || repository.hasCallPhonePermission()) {
            _callLaunchEvents.tryEmit(CallLaunchRequest.DirectPlaceCall(tx.phoneNumber))
        } else {
            _callLaunchEvents.tryEmit(CallLaunchRequest.SystemDialerFallback(tx.phoneNumber))
        }
        _manualTransmissionState.value = null
    }

    fun answerLiveCall() {
        soundEngine.stopBeacon()
        playUiClick()
        CallController.answerCall()
    }

    fun rejectOrEndLiveCall() {
        uplinkJob?.cancel()
        _manualTransmissionState.value = null
        if (CallController.activeCall.value != null) {
            CallController.rejectOrHangup()
        } else {
            val settings = uiState.value.settings
            soundEngine.playTerminate(settings.soundProfile, settings.soundEffectsEnabled)
            pulseHaptic(30L)
        }
    }

    fun toggleMute() {
        playUiClick()
        CallController.toggleMute()
    }

    fun toggleSpeaker() {
        playUiClick()
        CallController.toggleSpeaker(getApplication())
    }

    fun toggleHold() {
        playUiClick()
        CallController.toggleHold()
    }

    fun sendInCallDtmf(digit: Char) {
        val settings = uiState.value.settings
        soundEngine.playDialKey(digit, settings.soundProfile, settings.soundEffectsEnabled)
        pulseHaptic(16L)
        CallController.playDtmf(digit)
    }

    fun dismissTransmissionOverlay() {
        uplinkJob?.cancel()
        val settings = uiState.value.settings
        soundEngine.playTerminate(settings.soundProfile, settings.soundEffectsEnabled)
        pulseHaptic(30L)
        _manualTransmissionState.value = null
    }

    fun previewOutgoingSatellite() {
        _isSettingsSheetOpen.value = false
        uplinkJob?.cancel()
        val settings = uiState.value.settings
        soundEngine.playUplinkSequence(settings.soundProfile, settings.soundEffectsEnabled)
        pulseHaptic(35L)
        _manualTransmissionState.value = SatelliteTransmissionState(
            phase = TransmissionPhase.ACQUIRING_SATELLITE,
            direction = CallDirection.OUTGOING,
            targetName = "UPLINK PREVIEW",
            phoneNumber = "+1 (800) 555-0199",
            isPreview = true,
        )
        uplinkJob = viewModelScope.launch {
            delay(1300L)
            _manualTransmissionState.value?.let {
                _manualTransmissionState.value = it.copy(phase = TransmissionPhase.UPLINK_LOCKED)
            }
        }
    }

    fun previewIncomingSatellite() {
        _isSettingsSheetOpen.value = false
        _previewingRingtone.value = null
        uplinkJob?.cancel()
        val settings = uiState.value.settings
        soundEngine.startIncomingBeacon(
            context = getApplication(),
            ringtone = settings.ringtonePreset,
            systemRingtoneUri = settings.systemRingtoneUri,
            profile = settings.soundProfile,
            enabled = settings.soundEffectsEnabled,
            isLiveSystemCall = false,
        )
        pulseHaptic(45L)
        _manualTransmissionState.value = SatelliteTransmissionState(
            phase = TransmissionPhase.INCOMING_RINGING,
            direction = CallDirection.INCOMING,
            targetName = "DOWNLINK PREVIEW",
            phoneNumber = "+1 (800) 555-0142",
            isPreview = true,
        )
    }

    fun togglePinContact(contact: ContactItem) {
        viewModelScope.launch {
            repository.togglePin(contact)
            playUiClick()
        }
    }

    fun deleteHistoryItem(item: CallHistoryItem) {
        viewModelScope.launch {
            repository.deleteHistoryItem(item)
            if (item.isSystemLog) refreshCallLog()
            playUiClick()
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            refreshCallLog()
            val settings = uiState.value.settings
            soundEngine.playBackspace(settings.soundProfile, settings.soundEffectsEnabled)
        }
    }

    fun setSettingsSheetOpen(open: Boolean) {
        _isSettingsSheetOpen.value = open
        if (open) {
            playUiClick()
        } else {
            stopRingtonePreview()
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSoundEffectsEnabled(enabled)
            if (enabled) {
                soundEngine.playUiTick(uiState.value.settings.soundProfile, true)
            }
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticFeedbackEnabled(enabled)
            if (enabled) pulseHaptic(22L)
        }
    }

    fun setAutoHandoffToDialer(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoHandoffToDialer(enabled)
            playUiClick()
        }
    }

    fun setSoundProfile(profile: SoundProfile) {
        viewModelScope.launch {
            repository.setSoundProfile(profile)
            soundEngine.playDialKey('5', profile, uiState.value.settings.soundEffectsEnabled)
        }
    }

    fun setRingtonePreset(preset: RingtonePreset) {
        viewModelScope.launch {
            repository.setRingtonePreset(preset)
            previewRingtoneInternal(preset, uiState.value.settings.systemRingtoneUri)
        }
    }

    fun toggleRingtonePreview(preset: RingtonePreset) {
        if (_previewingRingtone.value == preset) {
            stopRingtonePreview()
        } else {
            previewRingtoneInternal(preset, uiState.value.settings.systemRingtoneUri)
        }
    }

    fun stopRingtonePreview() {
        soundEngine.stopBeacon()
        _previewingRingtone.value = null
    }

    fun setSystemRingtone(uri: String?, name: String?) {
        viewModelScope.launch {
            repository.setSystemRingtone(uri, name)
            repository.setRingtonePreset(RingtonePreset.SYSTEM_RINGTONE)
            previewRingtoneInternal(RingtonePreset.SYSTEM_RINGTONE, uri)
        }
    }

    private fun previewRingtoneInternal(preset: RingtonePreset, systemUri: String?) {
        val settings = uiState.value.settings
        _previewingRingtone.value = preset
        soundEngine.previewRingtone(
            context = getApplication(),
            ringtone = preset,
            systemRingtoneUri = systemUri,
            profile = settings.soundProfile,
            onFinished = {
                _previewingRingtone.value = null
            },
        )
    }

    fun setOutgoingAnimation(style: CallAnimationStyle) {
        viewModelScope.launch {
            repository.setOutgoingAnimation(style)
            playUiClick()
        }
    }

    fun setIncomingAnimation(style: CallAnimationStyle) {
        viewModelScope.launch {
            repository.setIncomingAnimation(style)
            playUiClick()
        }
    }

    fun setInterfaceColorTheme(theme: InterfaceColorTheme) {
        viewModelScope.launch {
            repository.setInterfaceColorTheme(theme)
            playUiClick()
        }
    }

    fun setCustomAccentArgb(argb: Long) {
        viewModelScope.launch {
            repository.setCustomAccentArgb(argb)
        }
    }

    fun playUiClick() {
        val settings = uiState.value.settings
        soundEngine.playUiTick(settings.soundProfile, settings.soundEffectsEnabled)
        pulseHaptic(12L)
    }

    private fun pulseHaptic(durationMs: Long) {
        if (!uiState.value.settings.hapticFeedbackEnabled) return
        val app = getApplication<Application>()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        uplinkJob?.cancel()
        soundEngine.stopBeacon()
        callStateMonitor.stop()
    }
}
