package com.example.telephony

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.Collections

data class ActiveTelecomCallSnapshot(
    val state: Int,
    val isIncoming: Boolean,
    val phoneNumber: String,
    val callerDisplayName: String?,
    val connectTimeMillis: Long,
    val isMuted: Boolean,
    val isSpeakerOn: Boolean,
    val audioRoute: Int,
    val canHold: Boolean,
)

/**
 * Shared bridge between Android's bound LinkInCallService and Jetpack Compose UI.
 */
object CallController {
    private var serviceRef: WeakReference<InCallService>? = null
    private var currentCall: Call? = null
    private var callCallback: Call.Callback? = null
    private val terminatedCallIds: MutableSet<Int> = Collections.synchronizedSet(HashSet())

    private val _activeCall = MutableStateFlow<ActiveTelecomCallSnapshot?>(null)
    val activeCall: StateFlow<ActiveTelecomCallSnapshot?> = _activeCall.asStateFlow()

    private val _callEndedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val callEndedEvents: SharedFlow<Unit> = _callEndedEvents.asSharedFlow()

    private val _isMuted = MutableStateFlow(false)
    private val _isSpeakerOn = MutableStateFlow(false)
    @Suppress("DEPRECATION")
    private val _audioRoute = MutableStateFlow(CallAudioState.ROUTE_EARPIECE)

    private val _isProximityNear = MutableStateFlow(false)
    val isProximityNear: StateFlow<Boolean> = _isProximityNear.asStateFlow()

    fun attachService(service: InCallService) {
        serviceRef = WeakReference(service)
    }

    fun detachService() {
        serviceRef = null
        _isProximityNear.value = false
    }

    fun updateProximityNear(isNear: Boolean) {
        _isProximityNear.value = isNear
    }

    @Suppress("DEPRECATION")
    fun shouldEngageProximityLock(snapshot: ActiveTelecomCallSnapshot?): Boolean {
        if (snapshot == null) return false
        val isActivePhase = snapshot.state != Call.STATE_RINGING &&
            snapshot.state != Call.STATE_DISCONNECTING &&
            snapshot.state != Call.STATE_DISCONNECTED
        if (!isActivePhase) return false
        if (snapshot.isSpeakerOn) return false
        val handsFreeMask = CallAudioState.ROUTE_SPEAKER or
            CallAudioState.ROUTE_BLUETOOTH or
            CallAudioState.ROUTE_WIRED_HEADSET
        return (snapshot.audioRoute and handsFreeMask) == 0
    }

    fun onCallAdded(call: Call) {
        val callId = System.identityHashCode(call)
        terminatedCallIds.remove(callId)
        detachCurrentCallback()
        currentCall = call

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
                    finishCurrentCall(call)
                } else {
                    emitSnapshot(call)
                }
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                val state = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    details.state
                } else {
                    resolveState(call)
                }
                if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
                    finishCurrentCall(call)
                } else {
                    emitSnapshot(call)
                }
            }
        }
        callCallback = callback
        call.registerCallback(callback)

        val initialState = resolveState(call)
        if (initialState == Call.STATE_DISCONNECTED || initialState == Call.STATE_DISCONNECTING) {
            finishCurrentCall(call)
        } else {
            emitSnapshot(call)
        }
    }

    fun onCallRemoved(call: Call) {
        val callId = System.identityHashCode(call)
        if (currentCall == call || !terminatedCallIds.contains(callId)) {
            finishCurrentCall(call)
        }
        terminatedCallIds.remove(callId)
    }

    @Suppress("DEPRECATION")
    fun onCallAudioStateChanged(audioState: CallAudioState?) {
        if (audioState == null) return
        _isMuted.value = audioState.isMuted
        _audioRoute.value = audioState.route
        _isSpeakerOn.value = audioState.route == CallAudioState.ROUTE_SPEAKER
        val call = currentCall ?: return
        val state = resolveState(call)
        if (state != Call.STATE_DISCONNECTED && state != Call.STATE_DISCONNECTING) {
            emitSnapshot(call)
        }
    }

    fun answerCall() {
        currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrHangup() {
        val service = serviceRef?.get()
        val call = currentCall
        if (call != null) {
            val callId = System.identityHashCode(call)
            terminatedCallIds.add(callId)
            val state = resolveState(call)
            runCatching {
                if (state == Call.STATE_RINGING) {
                    call.reject(false, null)
                } else {
                    call.disconnect()
                }
            }
            detachCurrentCallback()
            currentCall = null
        }
        service?.calls?.toList()?.forEach { telecomCall ->
            val id = System.identityHashCode(telecomCall)
            terminatedCallIds.add(id)
            val state = resolveState(telecomCall)
            if (state != Call.STATE_DISCONNECTED && state != Call.STATE_DISCONNECTING) {
                runCatching {
                    if (state == Call.STATE_RINGING) {
                        telecomCall.reject(false, null)
                    } else {
                        telecomCall.disconnect()
                    }
                }
            }
        }
        service?.let { CallNotificationManager.cancel(it) }
        _activeCall.value = null
        _isMuted.value = false
        _isSpeakerOn.value = false
        @Suppress("DEPRECATION")
        _audioRoute.value = CallAudioState.ROUTE_EARPIECE
        _isProximityNear.value = false
        _callEndedEvents.tryEmit(Unit)
    }

    fun toggleMute() {
        val service = serviceRef?.get() ?: return
        val nextMuted = !_isMuted.value
        _isMuted.value = nextMuted
        service.setMuted(nextMuted)
        currentCall?.let { emitSnapshot(it) }
    }

    @Suppress("DEPRECATION")
    fun toggleSpeaker(context: Context) {
        val service = serviceRef?.get()
        val nextSpeaker = !_isSpeakerOn.value
        _isSpeakerOn.value = nextSpeaker
        _audioRoute.value = if (nextSpeaker) {
            CallAudioState.ROUTE_SPEAKER
        } else {
            CallAudioState.ROUTE_EARPIECE
        }
        if (service != null) {
            val route = if (nextSpeaker) {
                CallAudioState.ROUTE_SPEAKER
            } else {
                CallAudioState.ROUTE_WIRED_OR_EARPIECE
            }
            service.setAudioRoute(route)
        } else {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.isSpeakerphoneOn = nextSpeaker
        }
        currentCall?.let { emitSnapshot(it) }
    }

    fun toggleHold() {
        val call = currentCall ?: return
        val state = resolveState(call)
        if (state == Call.STATE_HOLDING) {
            call.unhold()
        } else if (state == Call.STATE_ACTIVE) {
            call.hold()
        }
    }

    fun playDtmf(digit: Char) {
        val call = currentCall ?: return
        call.playDtmfTone(digit)
        call.stopDtmfTone()
    }

    private fun finishCurrentCall(call: Call) {
        val callId = System.identityHashCode(call)
        val alreadyTerminated = !terminatedCallIds.add(callId)
        if (currentCall == call) {
            detachCurrentCallback()
            currentCall = null
        }
        serviceRef?.get()?.let { CallNotificationManager.cancel(it) }
        _activeCall.value = null
        _isMuted.value = false
        _isSpeakerOn.value = false
        @Suppress("DEPRECATION")
        _audioRoute.value = CallAudioState.ROUTE_EARPIECE
        _isProximityNear.value = false
        if (!alreadyTerminated) {
            _callEndedEvents.tryEmit(Unit)
        }
    }

    private fun resolveState(call: Call): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details.state
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
    }

    private fun detachCurrentCallback() {
        val call = currentCall
        val cb = callCallback
        if (call != null && cb != null) {
            runCatching { call.unregisterCallback(cb) }
        }
        callCallback = null
    }

    private fun emitSnapshot(call: Call) {
        val callId = System.identityHashCode(call)
        if (terminatedCallIds.contains(callId) || currentCall != call) {
            return
        }
        val details = call.details
        val state = resolveState(call)
        if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
            finishCurrentCall(call)
            return
        }
        val handleNumber = details?.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() } ?: "UNKNOWN"
        val displayName = details?.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: details?.contactDisplayName?.takeIf { it.isNotBlank() }
        val isIncoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            details.callDirection == Call.Details.DIRECTION_INCOMING || state == Call.STATE_RINGING
        } else {
            state == Call.STATE_RINGING
        }
        val canHold = (details?.callCapabilities ?: 0) and Call.Details.CAPABILITY_HOLD != 0
        val connectTime = details?.connectTimeMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()

        _activeCall.value = ActiveTelecomCallSnapshot(
            state = state,
            isIncoming = isIncoming,
            phoneNumber = handleNumber,
            callerDisplayName = displayName,
            connectTimeMillis = connectTime,
            isMuted = _isMuted.value,
            isSpeakerOn = _isSpeakerOn.value,
            audioRoute = _audioRoute.value,
            canHold = canHold,
        )
    }
}
