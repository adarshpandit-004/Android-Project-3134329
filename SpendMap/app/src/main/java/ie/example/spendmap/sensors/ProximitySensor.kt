package ie.example.spendmap.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

// This helper listens to the phone's proximity sensor.
// It reports whether an object is close to or far from the phone.
class ProximitySensor(
    context: Context,
    private val onProximityChanged: (Boolean) -> Unit
) : SensorEventListener {

    // Keep the application context so this helper does not hold an Activity.
    private val appContext = context.applicationContext

    // Android provides SensorManager as the entry point for device sensors.
    private val sensorManager = appContext.getSystemService(
        Context.SENSOR_SERVICE
    ) as SensorManager

    // Find the phone's proximity sensor.
    // This will be null if the phone does not have one.
    private val proximitySensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    // Start listening for changes in the distance from nearby objects.
    // Return false if the phone has no proximity sensor or registration fails.
    fun startListening(): Boolean {

        // Do not register a listener if the sensor is unavailable.
        val sensor = proximitySensor ?: return false

        // Ask Android to send proximity readings at a suitable rate.
        return sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }

    // Stop listening when proximity readings are no longer needed.
    // This helps avoid unnecessary battery use.
    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    // Android calls this whenever the proximity sensor reports a new reading.
    override fun onSensorChanged(event: SensorEvent?) {

        // Ignore an empty event or an event from another sensor.
        if (event == null || event.sensor.type != Sensor.TYPE_PROXIMITY) {
            return
        }

        // The first value contains the measured distance from the phone.
        val distance = event.values.firstOrNull() ?: return

        // Android reports the sensor's maximum range when nothing is nearby.
        // A smaller reading means an object is close to the phone.
        val isObjectNear = distance < event.sensor.maximumRange

        // Send the result back to the part of SpendMap using this helper.
        onProximityChanged(isObjectNear)
    }

    // We do not need to react to proximity sensor accuracy changes.
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No action is needed here.
    }
}