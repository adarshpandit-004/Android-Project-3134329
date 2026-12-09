package ie.example.spendmap.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

class BudgetNotificationHelper(
    private val context: Context
) {

    companion object {
        // Android groups notifications into channels.
        // Users can manage this channel through their device settings.
        const val CHANNEL_ID = "spendmap_budget_alerts"

        // Separate IDs allow the 80% and 100% alerts to be updated independently.
        const val ALERT_80_ID = 800
        const val ALERT_100_ID = 1000
    }

    init {
        createNotificationChannel()
    }

    // Create the notification channel on Android 8.0 and later.
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Budget alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description =
                    "Notifications when monthly spending approaches or reaches the budget."
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    // Check whether Android has granted notification permission.
    private fun hasNotificationPermission(): Boolean {
        return Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
    }

    // Check permission before marking an alert as sent.
    // This lets the app retry later if notification permission is unavailable.
    fun canPostNotifications(): Boolean {
        return hasNotificationPermission()
    }

    // Display a budget notification only when permission is available.
    fun showBudgetAlert(
        notificationId: Int,
        title: String,
        message: String
    ) {
        if (!hasNotificationPermission()) {
            return
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.notify(notificationId, notification)
    }

    // Alert the user when spending reaches 80% of the monthly budget.
    fun show80PercentAlert() {
        showBudgetAlert(
            notificationId = ALERT_80_ID,
            title = "Budget warning",
            message = "You have used 80% of your monthly budget."
        )
    }

    // Alert the user when spending reaches or exceeds the monthly budget.
    fun show100PercentAlert() {
        showBudgetAlert(
            notificationId = ALERT_100_ID,
            title = "Monthly budget reached",
            message = "You have reached or exceeded your monthly budget."
        )
    }
}