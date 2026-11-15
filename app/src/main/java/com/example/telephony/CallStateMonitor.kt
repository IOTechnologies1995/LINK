package com.example.telephony

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.data.model.CellularCallState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Observes live cellular call state transitions (RINGING / OFFHOOK / IDLE) while LINK is open,
 * using TelephonyCallback on Android 12+ and PhoneStateListener on earlier versions.
 */
class CallStateMonitor(private val context: Context) {
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val _callState = MutableStateFlow(CellularCallState.IDLE)
    val callState: StateFlow<CellularCallState> = _callState.asStateFlow()

    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyListener: PhoneStateListener? = null
    private var isRegistered = false

    fun startIfPermitted() {
        if (isRegistered) return
        val tm = telephonyManager ?: return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        _callState.value = mapState(state)
                    }
                }
                tm.registerTelephonyCallback(context.mainExecutor, callback)
                telephonyCallback = callback
                isRegistered = true
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                        _callState.value = mapState(state)
                    }
                }
                @Suppress("DEPRECATION")
                tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
                legacyListener = listener
                isRegistered = true
            }
        }
    }

    fun stop() {
        if (!isRegistered) return
        val tm = telephonyManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (telephonyCallback as? TelephonyCallback)?.let {
                    tm.unregisterTelephonyCallback(it)
                }
                telephonyCallback = null
            } else {
                @Suppress("DEPRECATION")
                legacyListener?.let {
                    tm.listen(it, PhoneStateListener.LISTEN_NONE)
                }
                legacyListener = null
            }
        }
        isRegistered = false
    }

    private fun mapState(state: Int): CellularCallState = when (state) {
        TelephonyManager.CALL_STATE_RINGING -> CellularCallState.RINGING
        TelephonyManager.CALL_STATE_OFFHOOK -> CellularCallState.OFFHOOK
        else -> CellularCallState.IDLE
    }
}
