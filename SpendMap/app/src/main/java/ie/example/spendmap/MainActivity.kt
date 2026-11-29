
package ie.example.spendmap

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import ie.example.spendmap.ui.theme.SpendMapTheme

class MainActivity : ComponentActivity(), SensorEventListener {

    // Android uses this manager to access the phone's built-in sensors.
    private lateinit var sensorManager: SensorManager

    // This stores the phone's accelerometer, if the device has one.
    private var accelerometer: Sensor? = null

    // This controls whether shaking can open the Add Expense screen.
    private val shakeEnabled = mutableStateOf(true)

    // A shake must pass this acceleration threshold to be recognised.
    private val shakeThreshold = 12f

    // This records when the previous shake was detected.
    private var lastShakeTime = 0L

    // Prevents repeated shakes from opening Add Expense too quickly.
    private val shakeCooldown = 1000L

    // This stores the light sensor helper while the Activity is alive.
    private lateinit var ambientLightSensor: AmbientLightSensor

    // This helper decides whether the surrounding light calls for dark mode.
    private val ambientThemeController = AmbientLightThemeController()

    // Compose observes this value and redraws the app when it changes.
    // The app starts with the light theme until the first sensor reading arrives.
    private val useDarkTheme = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Get Android's sensor service before accessing any device sensors.
        sensorManager = getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager

        // Find the accelerometer. If it is unavailable, shake detection
        // simply remains inactive and the normal Add Expense button still works.
        accelerometer = sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )

        // Create the ambient light helper and pass each new light reading
        // through the theme controller before updating Compose state.
        ambientLightSensor = AmbientLightSensor(this) { lightLevelInLux ->

            val shouldUseDarkTheme =
                ambientThemeController.shouldUseDarkTheme(lightLevelInLux)

            useDarkTheme.value = shouldUseDarkTheme
        }

        setContent {
            // Apply the colour scheme selected by the ambient light sensor.
            SpendMapTheme(darkTheme = useDarkTheme.value) {
                SpendMapApp(
                    shakeEnabled = shakeEnabled.value,
                    onShakeEnabledChange = { enabled ->
                        shakeEnabled.value = enabled
                    }
                )
            }
        }
    }

    // Start listening when the activity becomes visible to the user.
    override fun onResume() {
        super.onResume()

        // Start accelerometer listening for the shake shortcut.
        accelerometer?.let { sensor ->
            sensorManager.registerListener(
                this,
                sensor,
                SensorManager.SENSOR_DELAY_UI
            )
        }

        // Start ambient light readings for automatic theme switching.
        ambientLightSensor.startListening()
    }

    // Stop listening when the activity is no longer in the foreground.
    override fun onPause() {
        super.onPause()

        // Stop both sensor listeners to avoid unnecessary battery use.
        sensorManager.unregisterListener(this)
        ambientLightSensor.stopListening()
    }

    // Android calls this method whenever the accelerometer reports movement.
    override fun onSensorChanged(event: SensorEvent?) {

        // Ignore events that do not come from the accelerometer.
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Calculate the total acceleration across all three directions.
        val acceleration = kotlin.math.sqrt(x * x + y * y + z * z)

        // Remove gravity so we focus on the phone's movement.
        val movement = kotlin.math.abs(
            acceleration - SensorManager.GRAVITY_EARTH
        )

        val currentTime = System.currentTimeMillis()

        // Only recognise a shake if it passes the movement threshold,
        // the cooldown period, and the user's Settings switch is enabled.
        if (shakeEnabled.value &&
            movement > shakeThreshold &&
            currentTime - lastShakeTime > shakeCooldown
        ) {
            lastShakeTime = currentTime

            // Reuse the existing AddExpenseActivity when a shake is detected.
            val addExpenseIntent = Intent(
                this,
                AddExpenseActivity::class.java
            )

            startActivity(addExpenseIntent)
        }
    }

    // The accelerometer feature does not need accuracy updates.
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No action is needed here.
    }
}

// Main entry point for the SpendMap application.
@androidx.compose.runtime.Composable
fun SpendMapApp(
    shakeEnabled: Boolean,
    onShakeEnabledChange: (Boolean) -> Unit
) {
    HomeScreen(
        shakeEnabled = shakeEnabled,
        onShakeEnabledChange = onShakeEnabledChange
    )
}

// Preview the SpendMap Home screen in Android Studio.
@Preview(showBackground = true)
@androidx.compose.runtime.Composable
fun SpendMapPreview() {
    SpendMapTheme {
        HomeScreen(
            shakeEnabled = true,
            onShakeEnabledChange = {}
        )
    }
}
