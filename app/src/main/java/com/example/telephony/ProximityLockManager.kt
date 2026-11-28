package com.example.telephony

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Dual-layer in-call screen lock guard:
 * 1) Acquires Android's hardware PROXIMITY_SCREEN_OFF_WAKE_LOCK so the display turns off and
 *    disables touch input automatically whenever the phone is held near the user's ear.
 * 2) Monitors Sensor.TYPE_PROXIMITY directly to emit [isNearProximity] so the UI can also engage
 *    an immediate touch-blocking blackout shield on devices whose wake-lock response lags.
 */
class ProximityLockManager(context: Context) {
    private val appContext = context.applicationContext
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val proximitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private var wakeLock: PowerManager.WakeLock? = null
    private var isMonitoring = false

    private val _isNearProximity = MutableStateFlow(false)
    val isNearProximity: StateFlow<Boolean> = _isNearProximity.asStateFlow()

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val sensor = proximitySensor ?: return
            val distance = event.values.firstOrNull() ?: return
            val threshold = sensor.maximumRange.coerceAtMost(5.0f)
            _isNearProximity.value = distance < threshold
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        if (enabled == isMonitoring) return
        isMonitoring = enabled
        if (enabled) {
            acquireWakeLock()
            registerSensor()
        } else {
            unregisterSensor()
            releaseWakeLock(waitForNoProximity = true)
            _isNearProximity.value = false
        }
    }

    @Synchronized
    fun forceRelease() {
        isMonitoring = false
        unregisterSensor()
        releaseWakeLock(waitForNoProximity = false)
        _isNearProximity.value = false
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock() {
        val pm = powerManager ?: return
        runCatching {
            if (!pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return
            val lock = wakeLock ?: pm.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                "LINK:CallProximityLock",
            ).apply {
                setReferenceCounted(false)
            }.also { wakeLock = it }

            if (!lock.isHeld) {
                // Safety ceiling of 4 hours so a wake lock can never remain orphaned.
                lock.acquire(4L * 60L * 60L * 1000L)
            }
        }
    }

    private fun releaseWakeLock(waitForNoProximity: Boolean) {
        val lock = wakeLock ?: return
        runCatching {
            if (lock.isHeld) {
                if (waitForNoProximity) {
                    lock.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
                } else {
                    lock.release()
                }
            }
        }
    }

    private fun registerSensor() {
        val sm = sensorManager ?: return
        val sensor = proximitySensor ?: return
        runCatching {
            sm.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun unregisterSensor() {
        val sm = sensorManager ?: return
        runCatching {
            sm.unregisterListener(sensorListener)
        }
    }
}
