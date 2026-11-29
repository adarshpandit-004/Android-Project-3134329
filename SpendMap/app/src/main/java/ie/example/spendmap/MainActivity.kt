
package ie.example.spendmap

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import ie.example.spendmap.ui.theme.SpendMapTheme

class MainActivity : ComponentActivity(), SensorEventListener {

    // Android uses this manager to access the phone's built-in sensors.
    private lateinit var sensorManager: SensorManager

    // This stores the phone's accelerometer, if the device has one.
    private var accelerometer: Sensor? = null

    // A shake must pass this acceleration threshold to be recognised.
    private val shakeThreshold = 12f

    // This records when the previous shake was detected.
    private var lastShakeTime = 0L

    // Prevents repeated shake actions within one second.
    private val shakeCooldown = 1000L

    // Compose observes these values and refreshes the screen when they change.
    private var shakeEnabled by mutableStateOf(true)
    private var shakeCount by mutableStateOf(0)

    // The automatic theme setting starts enabled.
    private var automaticThemeEnabled by mutableStateOf(true)

    // This value controls whether SpendMap displays its dark or light theme.
    private var useDarkTheme by mutableStateOf(false)

    // This helper listens for brightness changes around the phone.
    private lateinit var ambientLightSensor: AmbientLightSensor

    // Remembers whether the Activity is currently visible.
    private var isActivityResumed = false

    // Prevents duplicate accelerometer listener registrations.
    private var isSensorListenerRegistered = false

    // Prevents duplicate ambient light listener registrations.
    private var isAmbientLightListenerRegistered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Get Android's sensor service before accessing the phone's sensors.
        sensorManager = getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager

        // Find the accelerometer. It remains null if the phone does not have one.
        accelerometer = sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )

        // Create the ambient light helper.
        // Its callback receives the latest brightness reading in lux.
        ambientLightSensor = AmbientLightSensor(this) { lightLevelInLux ->

            // Only change the theme when automatic switching is enabled.
            if (automaticThemeEnabled) {
                useDarkTheme =
                    ambientLightThemeController.shouldUseDarkTheme(lightLevelInLux)
            }
        }

        setContent {
            // Apply the theme selected by the ambient light sensor.
            SpendMapTheme(darkTheme = useDarkTheme) {

                SpendMapApp(
                    shakeEnabled = shakeEnabled,
                    shakeCount = shakeCount,
                    hasAccelerometer = accelerometer != null,
                    onShakeEnabledChange = { enabled ->
                        updateShakeDetection(enabled)
                    },
                    automaticThemeEnabled = automaticThemeEnabled,
                    onAutomaticThemeEnabledChange = { enabled ->
                        updateAutomaticTheme(enabled)
                    }
                )
            }
        }
    }

    // This controller decides whether the current light level means
    // SpendMap should use its light or dark theme.
    private val ambientLightThemeController = AmbientLightThemeController()

    // Start the sensors when the Activity becomes visible.
    override fun onResume() {
        super.onResume()

        isActivityResumed = true

        // Start shake detection only when the setting is enabled.
        if (shakeEnabled) {
            startShakeDetection()
        }

        // Start ambient light readings only when automatic theme is enabled.
        if (automaticThemeEnabled) {
            startAmbientLightListening()
        }
    }

    // Stop listening when the Activity is no longer visible.
    override fun onPause() {
        super.onPause()

        isActivityResumed = false

        stopShakeDetection()
        stopAmbientLightListening()
    }

    // Register the accelerometer listener when shake detection is enabled.
    private fun startShakeDetection() {

        // There is nothing to register if the phone has no accelerometer.
        val sensor = accelerometer ?: return

        // Avoid registering the same listener more than once.
        if (!isSensorListenerRegistered) {
            isSensorListenerRegistered = sensorManager.registerListener(
                this,
                sensor,
                SensorManager.SENSOR_DELAY_UI
            )
        }
    }

    // Unregister the accelerometer listener when it is not needed.
    private fun stopShakeDetection() {
        if (isSensorListenerRegistered) {
            sensorManager.unregisterListener(this, accelerometer)
            isSensorListenerRegistered = false
        }
    }

    // Start receiving ambient light readings.
    private fun startAmbientLightListening() {

        // Do not register another listener if one is already active.
        if (isAmbientLightListenerRegistered) return

        isAmbientLightListenerRegistered =
            ambientLightSensor.startListening()
    }

    // Stop receiving ambient light readings to avoid unnecessary battery use.
    private fun stopAmbientLightListening() {
        if (isAmbientLightListenerRegistered) {
            ambientLightSensor.stopListening()
            isAmbientLightListenerRegistered = false
        }
    }

    // Apply changes made using the shake detection Settings switch.
    private fun updateShakeDetection(enabled: Boolean) {
        shakeEnabled = enabled

        // Apply the change immediately if the Activity is visible.
        if (isActivityResumed) {
            if (shakeEnabled) {
                startShakeDetection()
            } else {
                stopShakeDetection()
            }
        }
    }

    // Apply changes made using the automatic theme Settings switch.
    private fun updateAutomaticTheme(enabled: Boolean) {
        automaticThemeEnabled = enabled

        if (automaticThemeEnabled) {
            // Start reading the surrounding light when the setting is enabled.
            if (isActivityResumed) {
                startAmbientLightListening()
            }
        } else {
            // Stop reading light levels and return to the light theme.
            stopAmbientLightListening()
            useDarkTheme = false
        }
    }

    // Android calls this whenever the accelerometer reports new movement.
    override fun onSensorChanged(event: SensorEvent?) {

        // Do nothing if shake detection is switched off.
        if (!shakeEnabled) return

        // Ignore events that are not from the accelerometer.
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Calculate the total acceleration across all three directions.
        val acceleration = kotlin.math.sqrt(x * x + y * y + z * z)

        // Remove gravity so ordinary phone orientation is not counted as a shake.
        val movement = kotlin.math.abs(
            acceleration - SensorManager.GRAVITY_EARTH
        )

        val currentTime = System.currentTimeMillis()

        // Only recognise a shake if it passes the threshold and cooldown.
        if (
            movement > shakeThreshold &&
            currentTime - lastShakeTime > shakeCooldown
        ) {
            lastShakeTime = currentTime

            // HomeScreen watches this counter and opens Add Expense when it changes.
            shakeCount++
        }
    }

    // No accuracy adjustment is needed for the accelerometer feature.
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }
}

// Main entry point for the SpendMap user interface.
@Composable
fun SpendMapApp(
    shakeEnabled: Boolean = true,
    shakeCount: Int = 0,
    hasAccelerometer: Boolean = true,
    onShakeEnabledChange: (Boolean) -> Unit = {},
    automaticThemeEnabled: Boolean = true,
    onAutomaticThemeEnabledChange: (Boolean) -> Unit = {}
) {
    HomeScreen(
        shakeEnabled = shakeEnabled,
        shakeCount = shakeCount,
        hasAccelerometer = hasAccelerometer,
        onShakeEnabledChange = onShakeEnabledChange,
        automaticThemeEnabled = automaticThemeEnabled,
        onAutomaticThemeEnabledChange = onAutomaticThemeEnabledChange
    )
}

// Preview the SpendMap Home screen in Android Studio.
@Preview(showBackground = true)
@Composable
fun SpendMapPreview() {
    SpendMapTheme {
        SpendMapApp()
    }
}
