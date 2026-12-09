package ie.example.spendmap.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Create one DataStore for the app's saved preferences.
// Keeping this declaration at file level avoids creating multiple stores.
private val Context.settingsDataStore by preferencesDataStore(
    name = "spendmap_settings"
)

class SettingsDataStore(private val context: Context) {

    // This key identifies the monthly budget value in DataStore.
    private val monthlyBudgetKey = doublePreferencesKey("monthly_budget")

    // These keys identify the saved sensor, theme, and alert settings.
    private val shakeEnabledKey = booleanPreferencesKey("shake_enabled")
    private val automaticThemeEnabledKey =
        booleanPreferencesKey("automatic_theme_enabled")
    private val budgetAlertsEnabledKey =
        booleanPreferencesKey("budget_alerts_enabled")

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

    // Observe whether budget alerts are enabled.
    // Notifications remain optional and are disabled for new users.
    val budgetAlertsEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { preferences ->
            preferences[budgetAlertsEnabledKey] ?: false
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

    // Save the user's choice about receiving budget notifications.
    suspend fun saveBudgetAlertsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[budgetAlertsEnabledKey] = enabled
        }
    }

    // Check whether a particular budget alert has already been sent this month.
    // The month is included in the key so a new month starts fresh.
    suspend fun hasBudgetAlertBeenSent(
        monthKey: String,
        threshold: Int
    ): Boolean {
        val key = booleanPreferencesKey(
            "budget_alert_${threshold}_$monthKey"
        )

        return context.settingsDataStore.data.map { preferences ->
            preferences[key] ?: false
        }.first()
    }

    // Remember that a budget alert has been sent.
    // This prevents the same alert appearing repeatedly during the month.
    suspend fun markBudgetAlertAsSent(
        monthKey: String,
        threshold: Int
    ) {
        val key = booleanPreferencesKey(
            "budget_alert_${threshold}_$monthKey"
        )

        context.settingsDataStore.edit { preferences ->
            preferences[key] = true
        }
    }
}