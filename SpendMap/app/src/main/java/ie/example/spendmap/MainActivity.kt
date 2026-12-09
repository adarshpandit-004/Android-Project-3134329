package ie.example.spendmap

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import ie.example.spendmap.data.SettingsDataStore
import ie.example.spendmap.sensors.AmbientLightSensor
import ie.example.spendmap.sensors.AmbientLightThemeController
import ie.example.spendmap.sensors.ProximitySensor
import ie.example.spendmap.sensors.SensorAvailability
import ie.example.spendmap.ui.home.HomeScreen
import ie.example.spendmap.ui.home.HomeViewModel
import ie.example.spendmap.ui.home.HomeViewModelFactory
import ie.example.spendmap.ui.theme.SpendMapTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), SensorEventListener {

    // Access the settings store shared by the application.
    private val settingsStore: SettingsDataStore by lazy {
        (application as SpendMapApplication).settingsDataStore
    }

    // Keep the same HomeViewModel instance while this Activity is alive.
    private lateinit var homeViewModel: HomeViewModel

    // Android uses this manager to access the phone's built-in sensors.
    private lateinit var sensorManager: SensorManager

    // Store the phone's accelerometer, if the device has one.
    private var accelerometer: Sensor? = null

    // A shake must pass this acceleration threshold to be recognised.
    private val shakeThreshold = 12f

    // Record when the previous shake was detected.
    private var lastShakeTime = 0L

    // Prevent repeated shake actions within one second.
    private val shakeCooldown = 1000L

    // Compose observes these values and refreshes the screen when they change.
    private var shakeEnabled by mutableStateOf(true)
    private var shakeCount by mutableStateOf(0)

    // Control whether automatic light and dark theme switching is enabled.
    private var automaticThemeEnabled by mutableStateOf(true)

    // Stores whether budget alerts are enabled in the current app session.
    private var budgetAlertsEnabled by mutableStateOf(false)

    // This value controls whether SpendMap displays its dark or light theme.
    private var useDarkTheme by mutableStateOf(false)

    // Helper that listens for brightness changes around the phone.
    private lateinit var ambientLightSensor: AmbientLightSensor

    // Controller that decides which theme should be used for a light reading.
    private val ambientLightThemeController = AmbientLightThemeController()

    // Remember whether the phone has an ambient light sensor.
    private var hasAmbientLightSensor = false

    // Helper that listens for nearby objects using the proximity sensor.
    private lateinit var proximitySensor: ProximitySensor

    // Remember whether the phone has a proximity sensor.
    private var hasProximitySensor = false

    // True when an object is close to the phone.
    // Shake detection will be paused while this value is true.
    private var isPhoneNear = false

    // Remember whether the Activity is currently visible.
    private var isActivityResumed = false

    // Prevent duplicate accelerometer listener registrations.
    private var isSensorListenerRegistered = false

    // Prevent duplicate ambient light listener registrations.
    private var isAmbientLightListenerRegistered = false

    // Prevent duplicate proximity listener registrations.
    private var isProximityListenerRegistered = false

    // Android displays its own permission dialog.
    // This launcher receives the user's decision.
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                // Save the enabled setting only after permission is granted.
                budgetAlertsEnabled = true

                lifecycleScope.launch {
                    settingsStore.saveBudgetAlertsEnabled(true)
                }
            } else {
                // Permission was denied, so leave budget alerts switched off.
                budgetAlertsEnabled = false

                lifecycleScope.launch {
                    settingsStore.saveBudgetAlertsEnabled(false)
                }

                Toast.makeText(
                    this,
                    "Notification permission was not granted.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Restore the user's saved sensor, theme, and alert preferences.
        lifecycleScope.launch {
            shakeEnabled = settingsStore.shakeEnabled.first()
            automaticThemeEnabled = settingsStore.automaticThemeEnabled.first()
            budgetAlertsEnabled = settingsStore.budgetAlertsEnabled.first()

            // If the device has no light sensor, automatic theme switching
            // cannot work, so keep the feature disabled.
            if (!hasAmbientLightSensor) {
                automaticThemeEnabled = false
            }

            // Apply the restored shake setting if the Activity is already visible.
            if (isActivityResumed && shakeEnabled) {
                startShakeDetection()
            }

            // Apply the restored automatic theme setting if possible.
            if (isActivityResumed && automaticThemeEnabled) {
                if (!startAmbientLightListening()) {
                    handleUnavailableAmbientLightSensor()
                }
            }
        }

        // Get the repository created by SpendMapApplication.
        val repository = (application as SpendMapApplication).expenseRepository

        // Create or retrieve the HomeViewModel using that repository.
        homeViewModel = ViewModelProvider(
            this,
            HomeViewModelFactory(repository)
        )[HomeViewModel::class.java]

        enableEdgeToEdge()

        // Get Android's sensor service before accessing the phone's sensors.
        sensorManager = getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager

        // Find the accelerometer. It remains null if the phone does not have one.
        accelerometer = sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )

        // Check whether this phone supports automatic theme switching.
        hasAmbientLightSensor =
            SensorAvailability.hasAmbientLightSensor(this)

        // Turn off automatic theme switching if the light sensor is missing.
        if (!hasAmbientLightSensor) {
            automaticThemeEnabled = false
        }

        // Create the ambient light helper.
        // Its callback receives the latest brightness reading in lux.
        ambientLightSensor = AmbientLightSensor(this) { lightLevelInLux ->

            // Only change the theme when automatic switching is enabled.
            if (automaticThemeEnabled) {
                useDarkTheme =
                    ambientLightThemeController.shouldUseDarkTheme(lightLevelInLux)
            }
        }

        // Check whether this phone has a proximity sensor.
        hasProximitySensor =
            SensorAvailability.hasProximitySensor(this)

        // Create the proximity helper.
        // Its callback tells us whether an object is close to the phone.
        proximitySensor = ProximitySensor(this) { objectIsNear ->

            // Remember the latest proximity state.
            // The shake listener checks this before opening Add Expense.
            isPhoneNear = objectIsNear
        }

        setContent {
            // Apply the theme selected by the ambient light sensor.
            SpendMapTheme(darkTheme = useDarkTheme) {

                SpendMapApp(
                    homeViewModel = homeViewModel,
                    shakeEnabled = shakeEnabled,
                    shakeCount = shakeCount,
                    hasAccelerometer = accelerometer != null,
                    onShakeEnabledChange = { enabled ->
                        updateShakeDetection(enabled)

                        lifecycleScope.launch {
                            settingsStore.saveShakeEnabled(enabled)
                        }
                    },
                    automaticThemeEnabled = automaticThemeEnabled,
                    onAutomaticThemeEnabledChange = { enabled ->
                        updateAutomaticTheme(enabled)

                        lifecycleScope.launch {
                            settingsStore.saveAutomaticThemeEnabled(enabled)
                        }
                    },
                    budgetAlertsEnabled = budgetAlertsEnabled,
                    onBudgetAlertsEnabledChange = { enabled ->
                        updateBudgetAlerts(enabled)
                    }
                )
            }
        }
    }

    private fun updateBudgetAlerts(enabled: Boolean) {

        if (!enabled) {
            // The user switched alerts off.
            budgetAlertsEnabled = false

            lifecycleScope.launch {
                settingsStore.saveBudgetAlertsEnabled(false)
            }

            return
        }

        // Android 12 and earlier do not need notification runtime permission.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            budgetAlertsEnabled = true

            lifecycleScope.launch {
                settingsStore.saveBudgetAlertsEnabled(true)
            }

            return
        }

        val permission = Manifest.permission.POST_NOTIFICATIONS

        if (
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            // Permission was already granted.
            budgetAlertsEnabled = true

            lifecycleScope.launch {
                settingsStore.saveBudgetAlertsEnabled(true)
            }
        } else {
            // Android will call the permission launcher's result handler.
            notificationPermissionLauncher.launch(permission)
        }
    }

    // Ask for notification permission only when the user enables alerts.
    private fun requestBudgetNotificationPermission() {

        // Android versions below 13 do not require this runtime permission.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }

        val permission = Manifest.permission.POST_NOTIFICATIONS

        // Avoid asking again if permission has already been granted.
        if (ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Display Android's notification permission dialog.
        notificationPermissionLauncher.launch(permission)
    }

    // Start the sensors when the Activity becomes visible.
    override fun onResume() {
        super.onResume()

        isActivityResumed = true

        // Start proximity detection first so it can report nearby objects.
        // If this sensor is unavailable, shake detection still works normally.
        startProximityListening()

        // Start shake detection only when the setting is enabled.
        if (shakeEnabled) {
            startShakeDetection()
        }

        // Start ambient light readings only when automatic theme is enabled.
        if (automaticThemeEnabled) {
            if (!startAmbientLightListening()) {
                handleUnavailableAmbientLightSensor()
            }
        }
    }

    // Stop listening when the Activity is no longer visible.
    override fun onPause() {
        super.onPause()

        isActivityResumed = false

        stopShakeDetection()
        stopAmbientLightListening()
        stopProximityListening()

        // Reset the proximity state while the Activity is inactive.
        isPhoneNear = false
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
    private fun startAmbientLightListening(): Boolean {

        // Do not try to register a sensor that the phone does not have.
        if (!hasAmbientLightSensor) {
            return false
        }

        // There is no need to register the same listener twice.
        if (isAmbientLightListenerRegistered) {
            return true
        }

        // Ask the helper to start listening and remember the result.
        isAmbientLightListenerRegistered =
            ambientLightSensor.startListening()

        return isAmbientLightListenerRegistered
    }

    // Stop receiving ambient light readings to save battery.
    private fun stopAmbientLightListening() {
        if (isAmbientLightListenerRegistered) {
            ambientLightSensor.stopListening()
            isAmbientLightListenerRegistered = false
        }
    }

    // Handle a missing ambient light sensor or failed registration.
    private fun handleUnavailableAmbientLightSensor() {

        // Turn off the setting so the app does not keep trying to use the sensor.
        automaticThemeEnabled = false

        // Return SpendMap to its normal light theme.
        useDarkTheme = false

        // Make sure no ambient light listener remains registered.
        stopAmbientLightListening()

        // Explain why automatic theme switching is unavailable.
        Toast.makeText(
            this,
            "Automatic theme switching is unavailable on this device.",
            Toast.LENGTH_LONG
        ).show()
    }

    // Start receiving proximity readings.
    private fun startProximityListening(): Boolean {

        // If the phone has no proximity sensor, leave shake detection unchanged.
        if (!hasProximitySensor) {
            return false
        }

        // Avoid registering the same proximity listener twice.
        if (isProximityListenerRegistered) {
            return true
        }

        // Ask the helper to start listening and remember the result.
        isProximityListenerRegistered =
            proximitySensor.startListening()

        return isProximityListenerRegistered
    }

    // Stop receiving proximity readings when the Activity is paused.
    private fun stopProximityListening() {
        if (isProximityListenerRegistered) {
            proximitySensor.stopListening()
            isProximityListenerRegistered = false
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

        // Do not enable the feature if the phone has no ambient light sensor.
        if (enabled && !hasAmbientLightSensor) {
            automaticThemeEnabled = false
            useDarkTheme = false

            Toast.makeText(
                this,
                "Your phone does not have an ambient light sensor.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        automaticThemeEnabled = enabled

        if (automaticThemeEnabled) {

            // Start reading surrounding light if the Activity is visible.
            if (isActivityResumed) {
                if (!startAmbientLightListening()) {
                    handleUnavailableAmbientLightSensor()
                }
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

        // Do not recognise a shake while an object is close to the phone.
        // For example, this helps prevent accidental activation in a pocket.
        if (isPhoneNear) return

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

    // No accuracy adjustment is needed for the accelerometer.
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }
}

// Main entry point for the SpendMap user interface.
@Composable
fun SpendMapApp(
    homeViewModel: HomeViewModel,
    shakeEnabled: Boolean = true,
    shakeCount: Int = 0,
    hasAccelerometer: Boolean = true,
    onShakeEnabledChange: (Boolean) -> Unit = {},
    automaticThemeEnabled: Boolean = true,
    onAutomaticThemeEnabledChange: (Boolean) -> Unit = {},
    budgetAlertsEnabled: Boolean = false,
    onBudgetAlertsEnabledChange: (Boolean) -> Unit = {}
) {
    HomeScreen(
        homeViewModel = homeViewModel,
        shakeEnabled = shakeEnabled,
        shakeCount = shakeCount,
        hasAccelerometer = hasAccelerometer,
        onShakeEnabledChange = onShakeEnabledChange,
        automaticThemeEnabled = automaticThemeEnabled,
        onAutomaticThemeEnabledChange = onAutomaticThemeEnabledChange,
        budgetAlertsEnabled = budgetAlertsEnabled,
        onBudgetAlertsEnabledChange = onBudgetAlertsEnabledChange
    )
}

// Preview the SpendMap Home screen in Android Studio.
@Preview(showBackground = true)
@Composable
fun SpendMapPreview() {
    SpendMapTheme {
        // Pass a HomeViewModel instance here once HomeScreen accepts homeViewModel.
    }
}