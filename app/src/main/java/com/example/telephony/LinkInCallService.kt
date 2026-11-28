package com.example.telephony

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Bound Telecom InCallService when LINK is set as the device's default phone application.
 */
class LinkInCallService : InCallService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var proximityJob: Job? = null
    private lateinit var proximityLockManager: ProximityLockManager

    override fun onCreate() {
        super.onCreate()
        proximityLockManager = ProximityLockManager(this)
        CallController.attachService(this)
        CallNotificationManager.ensureChannels(this)
        observerJob = serviceScope.launch {
            CallController.activeCall.collect { snapshot ->
                proximityLockManager.setEnabled(CallController.shouldEngageProximityLock(snapshot))
                if (snapshot == null) {
                    CallNotificationManager.cancel(this@LinkInCallService)
                } else {
                    CallNotificationManager.showCallNotification(this@LinkInCallService, snapshot)
                }
            }
        }
        proximityJob = serviceScope.launch {
            proximityLockManager.isNearProximity.collect { isNear ->
                CallController.updateProximityNear(isNear)
            }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallController.onCallAdded(call)

        val state = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details.state
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
        if (state == Call.STATE_RINGING || state == Call.STATE_DIALING || state == Call.STATE_CONNECTING) {
            runCatching {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                )
            }
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallController.onCallRemoved(call)
    }

    @Suppress("DEPRECATION")
    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        CallController.onCallAudioStateChanged(audioState)
    }

    override fun onDestroy() {
        super.onDestroy()
        observerJob?.cancel()
        proximityJob?.cancel()
        serviceScope.cancel()
        proximityLockManager.forceRelease()
        CallNotificationManager.cancel(this)
        CallController.detachService()
    }
}
