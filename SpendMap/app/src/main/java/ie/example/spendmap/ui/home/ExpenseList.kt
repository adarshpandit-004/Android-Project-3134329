
package ie.example.spendmap.ui.home

import ie.example.spendmap.data.Expense
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// This component displays the expense section of the Home screen.
// It receives the expense list and a callback for when an expense is selected.
@Composable
fun ExpenseList(
    expenses: List<Expense>,
    onExpenseClick: (Expense) -> Unit,
    modifier: Modifier = Modifier
) {
    if (expenses.isEmpty()) {
        // Give the user a helpful message when there are no expenses to display.
        Text(
            text = "No expenses yet. Tap + to add your first expense.",
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    } else {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = expenses.sortedByDescending { it.date },
                key = { it.id }
            ) { expense ->

                // Each expense is displayed using the reusable ExpenseRow.
                ExpenseRow(
                    expense = expense,
                    onClick = {
                        onExpenseClick(expense)
                    }
                )
            }
        }
    }
}
