package ie.example.spendmap.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Create one DataStore for the app's saved preferences.
// Keeping this declaration at file level avoids creating multiple stores.
private val Context.settingsDataStore by preferencesDataStore(
    name = "spendmap_settings"
)

class SettingsDataStore(private val context: Context) {

    // This key identifies the monthly budget value in DataStore.
    private val monthlyBudgetKey = doublePreferencesKey("monthly_budget")

    // These keys identify the two saved settings.
    private val shakeEnabledKey = booleanPreferencesKey("shake_enabled")
    private val automaticThemeEnabledKey =
        booleanPreferencesKey("automatic_theme_enabled")

    // Observe the saved budget.
    // If the user has not saved one yet, use 1000.0 as the initial value.
    val monthlyBudget: Flow<Double> =
        context.settingsDataStore.data.map { preferences ->
            preferences[monthlyBudgetKey] ?: 1000.0
        }

    // Read whether shake detection is enabled.
    // Keep it enabled by default to preserve the original app behaviour.
    val shakeEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { preferences ->
            preferences[shakeEnabledKey] ?: true
        }

    // Read whether automatic light/dark theme switching is enabled.
    // Default to true to match MainActivity's initial behaviour.
    val automaticThemeEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { preferences ->
            preferences[automaticThemeEnabledKey] ?: true
        }

    // Save the new budget value on the device.
    // The operation is suspendable so it does not block the UI thread.
    suspend fun saveMonthlyBudget(amount: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[monthlyBudgetKey] = amount
        }
    }

    // Save whether shake detection should be active.
    suspend fun saveShakeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[shakeEnabledKey] = enabled
        }
    }

    // Save whether automatic theme switching should be active.
    suspend fun saveAutomaticThemeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[automaticThemeEnabledKey] = enabled
        }
    }
}