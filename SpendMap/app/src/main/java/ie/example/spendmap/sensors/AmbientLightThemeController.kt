package ie.example.spendmap.sensors

// This helper decides whether SpendMap should use its light or dark theme
// based on the brightness readings received from the ambient light sensor.
class AmbientLightThemeController {

    // Below this brightness level, the surroundings are considered dark.
    private val darkThemeThreshold = 20f

    // Above this brightness level, the surroundings are considered bright.
    // Keeping this higher than the dark threshold helps prevent flickering.
    private val lightThemeThreshold = 50f

    // Remember the last decision so readings between the thresholds
    // do not keep switching the theme back and forth.
    private var currentDarkTheme = false

    // Receive a light reading in lux and return the theme choice.
    // true means dark theme; false means light theme.
    fun shouldUseDarkTheme(lightLevelInLux: Float): Boolean {

        // A reading below the lower threshold switches to dark mode.
        if (lightLevelInLux < darkThemeThreshold) {
            currentDarkTheme = true
        }

        // A reading above the upper threshold switches to light mode.
        else if (lightLevelInLux > lightThemeThreshold) {
            currentDarkTheme = false
        }

        // Between the thresholds, keep the previous theme choice.
        return currentDarkTheme
    }
}