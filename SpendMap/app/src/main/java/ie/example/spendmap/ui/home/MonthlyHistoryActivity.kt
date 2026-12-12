
package ie.example.spendmap.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import ie.example.spendmap.SpendMapApplication
import ie.example.spendmap.data.Expense
import ie.example.spendmap.ui.theme.SpendMapTheme
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class MonthlyHistoryActivity : ComponentActivity() {

    // Compose observes these values and refreshes the screen when they change.
    private var expenses by mutableStateOf<List<Expense>>(emptyList())
    private var errorMessage by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository =
            (application as SpendMapApplication).expenseRepository

        // Collect database changes while this Activity is active.
        lifecycleScope.launch {
            repository.allExpenses
                .catch { exception ->
                    // Keep the screen informed if the database Flow fails.
                    errorMessage =
                        "Monthly history could not be loaded. Please try again."

                    // Keep the technical error available for debugging.
                    android.util.Log.e(
                        "MonthlyHistory",
                        "Could not load expenses",
                        exception
                    )
                }
                .collect { savedExpenses ->
                    // Update the displayed history whenever Room changes.
                    expenses = savedExpenses

                    // Clear an earlier error if collection produces data again.
                    errorMessage = ""
                }
        }

        setContent {
            SpendMapTheme {
                if (errorMessage.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Unable to load monthly history",
                            style = MaterialTheme.typography.titleMedium
                        )

                        ErrorMessage(message = errorMessage)
                    }
                } else {
                    MonthlyHistoryScreen(
                        monthlySpending =
                            calculateMonthlySpending(expenses)
                    )
                }
            }
        }
    }
}
