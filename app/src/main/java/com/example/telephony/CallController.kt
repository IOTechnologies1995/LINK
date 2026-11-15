package com.example.telephony

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

data class ActiveTelecomCallSnapshot(
    val state: Int,
    val isIncoming: Boolean,
    val phoneNumber: String,
    val callerDisplayName: String?,
    val connectTimeMillis: Long,
    val isMuted: Boolean,
    val isSpeakerOn: Boolean,
    val canHold: Boolean,
)

/**
 * Shared bridge between Android's bound LinkInCallService and Jetpack Compose UI.
 */
object CallController {
    private var serviceRef: WeakReference<InCallService>? = null
    private var currentCall: Call? = null
    private var callCallback: Call.Callback? = null
    private var endNotifiedForCurrentCall = false

    private val _activeCall = MutableStateFlow<ActiveTelecomCallSnapshot?>(null)
    val activeCall: StateFlow<ActiveTelecomCallSnapshot?> = _activeCall.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    private val _isSpeakerOn = MutableStateFlow(false)

    private var onCallEndedCallback: (() -> Unit)? = null

    fun setOnCallEndedListener(listener: (() -> Unit)?) {
        onCallEndedCallback = listener
    }

    fun attachService(service: InCallService) {
        serviceRef = WeakReference(service)
    }

    fun detachService() {
        serviceRef = null
    }

    fun onCallAdded(call: Call) {
        detachCurrentCallback()
        currentCall = call
        endNotifiedForCurrentCall = false

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
                    finishCurrentCall(call)
                } else {
                    emitSnapshot(call)
                }
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                val state = resolveState(call)
                if (state != Call.STATE_DISCONNECTED && state != Call.STATE_DISCONNECTING) {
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
        if (currentCall == call) {
            finishCurrentCall(call)
        }
    }

    @Suppress("DEPRECATION")
    fun onCallAudioStateChanged(audioState: CallAudioState?) {
        if (audioState == null) return
        _isMuted.value = audioState.isMuted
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
        val call = currentCall
        if (call != null) {
            val state = resolveState(call)
            runCatching {
                if (state == Call.STATE_RINGING) {
                    call.reject(false, null)
                } else {
                    call.disconnect()
                }
            }
        }
        // Clear UI state immediately so ending a call never appears frozen
        serviceRef?.get()?.let { CallNotificationManager.cancel(it) }
        _activeCall.value = null
        _isMuted.value = false
        _isSpeakerOn.value = false
        notifyCallEndedOnce()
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
        if (currentCall == call) {
            detachCurrentCallback()
            currentCall = null
        }
        serviceRef?.get()?.let { CallNotificationManager.cancel(it) }
        _activeCall.value = null
        _isMuted.value = false
        _isSpeakerOn.value = false
        notifyCallEndedOnce()
    }

    private fun notifyCallEndedOnce() {
        if (!endNotifiedForCurrentCall) {
            endNotifiedForCurrentCall = true
            onCallEndedCallback?.invoke()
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
            canHold = canHold,
        )
    }
}
