package app.auraisland.pet

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZoneId

/**
 * Low-power hardware step counter using Android's Sensor.TYPE_STEP_COUNTER.
 * Uses hardware FIFO batching (maxReportLatencyUs) so it stays virtually zero-battery.
 */
class StepCounterManager(
    private val context: Context,
    private val petEngine: PetEngine
) : SensorEventListener {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val stepSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private var registered = false

    fun hasStepSensor(): Boolean = stepSensor != null

    fun isPermissionGranted(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED

    fun startOrRefresh() {
        val granted = isPermissionGranted()
        petEngine.updateSensorAvailability(
            hasHardwareSensor = stepSensor != null,
            permissionGranted = granted
        )
        if (stepSensor == null || !granted) {
            stop()
            return
        }
        if (registered) {
            runCatching { sensorManager?.flush(this) }
            return
        }
        val latencyUs = if (stepSensor.fifoMaxEventCount > 0) 5_000_000 else 0
        registered = runCatching {
            sensorManager?.registerListener(
                this,
                stepSensor,
                SensorManager.SENSOR_DELAY_NORMAL,
                latencyUs
            ) == true
        }.getOrDefault(false)
        if (registered) {
            runCatching { sensorManager?.flush(this) }
        }
    }

    fun stop() {
        if (!registered) return
        runCatching { sensorManager?.unregisterListener(this) }
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        val total = event.values.firstOrNull() ?: return
        val zone = ZoneId.systemDefault()
        val startOfTodayMillis = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val bootTimeMillis = System.currentTimeMillis() - SystemClock.elapsedRealtime()
        val bootedToday = bootTimeMillis >= startOfTodayMillis
        petEngine.onHardwareStepCounterReading(
            sensorTotalSteps = total,
            bootedToday = bootedToday
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
