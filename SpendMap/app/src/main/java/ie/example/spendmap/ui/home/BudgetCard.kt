
package ie.example.spendmap.ui.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// This component displays the user's monthly spending and budget progress.
// The values are passed in from HomeScreen so this component does not
// need to manage or calculate the app's expense data itself.
@Composable
fun BudgetCard(
    context: Context,
    totalSpent: Double,
    monthlyBudget: Double,
    budgetProgress: Float,
    budgetPercentage: Double,
    expenseCount: Int
) {
    // Calculate how much money is left in the monthly budget.
    // A negative result means the user has spent more than planned.
    val remainingBudget = monthlyBudget - totalSpent
    val isOverBudget = remainingBudget < 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            // Use the soft red container when the budget is exceeded.
            // Otherwise, keep the normal soft green budget card.
            containerColor = if (isOverBudget) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Monthly spending",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "€%.2f".format(totalSpent),
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                text = "Budget: €%.2f".format(monthlyBudget)
            )

            // This bar gives the user a quick visual indication
            // of how much of the monthly budget has been used.
            LinearProgressIndicator(
                progress = { budgetProgress },
                modifier = Modifier.fillMaxWidth(),
                color = if (isOverBudget) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Text(
                text = "%.1f%% of monthly budget used".format(
                    budgetPercentage
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (isOverBudget) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )

            Text(
                text = if (remainingBudget >= 0) {
                    "Remaining: €%.2f".format(remainingBudget)
                } else {
                    "Over budget by: €%.2f".format(-remainingBudget)
                },
                color = if (isOverBudget) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )

            // Android's sharing menu lets the user send their monthly
            // spending summary through an app they have installed.
            Button(
                onClick = {
                    val summary = """
                        SpendMap - Monthly Spending Summary

                        Total expenses: $expenseCount
                        Total spent: €${"%.2f".format(totalSpent)}
                        Monthly budget: €${"%.2f".format(monthlyBudget)}
                        Remaining budget: €${"%.2f".format(remainingBudget)}

                        Tracked using SpendMap.
                    """.trimIndent()

                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_SUBJECT,
                            "My SpendMap Monthly Summary"
                        )
                        putExtra(Intent.EXTRA_TEXT, summary)
                    }

                    context.startActivity(
                        Intent.createChooser(
                            shareIntent,
                            "Share monthly summary"
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Share Monthly Summary")
            }
        }
    }
}
