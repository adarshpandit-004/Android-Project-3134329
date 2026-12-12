package ie.example.spendmap.ui.home

import ie.example.spendmap.data.Expense
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// This component displays all expenses passed to it.
// It uses a Column rather than another LazyColumn because HomeScreen
// already provides the main scrolling container.
@Composable
fun ExpenseList(
    expenses: List<Expense>,
    onExpenseClick: (Expense) -> Unit,
    modifier: Modifier = Modifier
) {
    if (expenses.isEmpty()) {
        // Show a helpful message instead of leaving an empty space.
        Text(
            text = "No expenses yet. Tap + to add your first expense.",
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Display the newest expenses first.
            val sortedExpenses = expenses.sortedByDescending { it.date }
            if (sortedExpenses.isEmpty()) {
                // Explain why the list is empty and how to add the first expense.
                EmptyExpensesState()
            } else {
                sortedExpenses.forEach { expense ->

                    // Use the database ID as the identity of this expense row.
                    // Compose can then distinguish records even when the list changes.
                    key(expense.id) {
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
    }
}