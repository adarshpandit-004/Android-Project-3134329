
package ie.example.spendmap.ui.home

import ie.example.spendmap.data.Expense
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// This component displays one expense in the Home screen list.
// The expense and click action are provided by the parent composable.
@Composable
fun ExpenseRow(
    expense: Expense,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // Let HomeScreen decide what happens when this expense is selected.
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = expense.category,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = expense.note.ifBlank { "No note" },
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = expense.date.toString(),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = "€%.2f".format(expense.amount),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
