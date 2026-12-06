package ie.example.spendmap.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

// This class listens to the phone's ambient light sensor and reports
// the surrounding brightness to whichever part of SpendMap needs it.
class AmbientLightSensor(
    context: Context,
    private val onLightLevelChanged: (Float) -> Unit
) : SensorEventListener {

    // Keep the application context so this helper does not hold an Activity.
    private val appContext = context.applicationContext

    // Android provides SensorManager as the entry point for device sensors.
    private val sensorManager = appContext.getSystemService(
        Context.SENSOR_SERVICE
    ) as SensorManager

    // Find the phone's ambient light sensor.
    // This will be null if the phone does not have one.
    private val lightSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    // Start listening for changes in surrounding light.
    // The return value tells us whether listening was started successfully.
    fun startListening(): Boolean {

        // Do not try to register a listener if the sensor is unavailable.
        val sensor = lightSensor ?: return false

        // SENSOR_DELAY_NORMAL is suitable because we do not need
        // extremely frequent light readings for a theme change.
        return sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }

    // Stop listening when the app no longer needs sensor readings.
    // This prevents unnecessary battery use.
    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    // Android calls this function whenever the sensor reports a new value.
    override fun onSensorChanged(event: SensorEvent?) {

        // Ignore an empty event or an event from another sensor.
        if (event == null || event.sensor.type != Sensor.TYPE_LIGHT) {
            return
        }

        // The first value contains the surrounding light level in lux.
        val lightLevelInLux = event.values.firstOrNull() ?: return

        // Send the latest reading back to the part of SpendMap
        // that created this sensor helper.
        onLightLevelChanged(lightLevelInLux)
    }

    // We do not need to react to sensor accuracy changes for this feature.
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No action is needed here.
    }
}