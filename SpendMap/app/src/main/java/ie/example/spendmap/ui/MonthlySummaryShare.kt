
package ie.example.spendmap.ui.home

import android.content.Context
import android.content.Intent

// This function prepares and opens the Android sharing menu
// for the user's monthly SpendMap spending summary.
fun shareMonthlySummary(
    context: Context,
    totalSpent: Double,
    monthlyBudget: Double,
    expenseCount: Int
) {
    // Calculate the remaining budget. A negative amount means
    // that the user has spent more than the monthly limit.
    val remainingBudget = monthlyBudget - totalSpent

    // Prepare a readable summary that can be shared with other apps.
    val summary = """
        SpendMap - Monthly Spending Summary

        Total expenses: $expenseCount
        Total spent: €${"%.2f".format(totalSpent)}
        Monthly budget: €${"%.2f".format(monthlyBudget)}
        Remaining budget: €${"%.2f".format(remainingBudget)}

        Tracked using SpendMap.
    """.trimIndent()

    // ACTION_SEND tells Android that the user wants to share text.
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"

        putExtra(
            Intent.EXTRA_SUBJECT,
            "My SpendMap Monthly Summary"
        )

        putExtra(
            Intent.EXTRA_TEXT,
            summary
        )
    }

    // Android displays the available apps that can receive the summary.
    context.startActivity(
        Intent.createChooser(
            shareIntent,
            "Share monthly summary"
        )
    )
}
