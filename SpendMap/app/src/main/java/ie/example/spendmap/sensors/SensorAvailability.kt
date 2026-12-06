package ie.example.spendmap.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager

// This helper checks which physical sensors are available on the phone.
// Other parts of SpendMap can use these functions before starting a sensor.
object SensorAvailability {

    // Check whether the phone has an ambient light sensor.
    // Android returns null if this type of sensor is not available.
    fun hasAmbientLightSensor(context: Context): Boolean {

        // SensorManager is Android's service for accessing device sensors.
        val sensorManager = context.getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager

        // TYPE_LIGHT represents the sensor that measures surrounding light.
        return sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) != null
    }

    // Check whether the phone has a proximity sensor.
    fun hasProximitySensor(context: Context): Boolean {

        // Get the same Android sensor service used for the light sensor.
        val sensorManager = context.getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager

        // TYPE_PROXIMITY represents the sensor that detects nearby objects.
        return sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null
    }
}