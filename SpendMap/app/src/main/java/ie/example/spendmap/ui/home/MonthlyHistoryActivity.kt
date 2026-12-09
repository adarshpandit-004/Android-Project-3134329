
package ie.example.spendmap.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ie.example.spendmap.SpendMapApplication
import ie.example.spendmap.ui.theme.SpendMapTheme

class MonthlyHistoryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Get the repository shared by the rest of the application.
        val repository =
            (application as SpendMapApplication).expenseRepository

        setContent {
            SpendMapTheme {

                // Observe every expense stored in Room.
                // The history screen refreshes when the database changes.
                val expenses by repository.allExpenses.collectAsState(
                    initial = emptyList()
                )

                // Calculate the monthly totals from the complete expense list.
                val monthlySpending =
                    calculateMonthlySpending(expenses)

                MonthlyHistoryScreen(
                    monthlySpending = monthlySpending
                )
            }
        }
    }
}
