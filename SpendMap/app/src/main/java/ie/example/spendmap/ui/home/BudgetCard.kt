
package ie.example.spendmap.ui.home

import android.content.Context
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

// This component displays monthly spending and budget progress.
// The values are supplied by HomeScreen, which owns the expense data.
@Composable
fun BudgetCard(
    context: Context,
    totalSpent: Double,
    monthlyBudget: Double,
    budgetProgress: Float,
    budgetPercentage: Double,
    expenseCount: Int
) {
    // Calculate how much money remains in the monthly budget.
    val remainingBudget = monthlyBudget - totalSpent
    val isOverBudget = remainingBudget < 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            // Use a soft red background when spending exceeds the budget.
            // Otherwise, display the normal soft green budget card.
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

            // Show how much of the monthly budget has been used.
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

            // The separate sharing function handles the Android share menu.
            Button(
                onClick = {
                    shareMonthlySummary(
                        context = context,
                        totalSpent = totalSpent,
                        monthlyBudget = monthlyBudget,
                        expenseCount = expenseCount
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Share Monthly Summary")
            }
        }
    }
}
