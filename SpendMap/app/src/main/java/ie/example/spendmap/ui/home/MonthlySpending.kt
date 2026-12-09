
package ie.example.spendmap.ui.home

import ie.example.spendmap.data.Expense
import java.time.YearMonth

// Stores the total spending for one calendar month.
data class MonthlySpending(
    val month: YearMonth,
    val total: Double,
    val expenseCount: Int
)

// Groups expenses by year and month, then calculates each month's total.
// The newest month appears first in the returned list.
fun calculateMonthlySpending(
    expenses: List<Expense>
): List<MonthlySpending> {

    return expenses
        // Group expenses by their year and month.
        // Using YearMonth keeps December in different years separate.
        .groupBy { expense ->
            YearMonth.from(expense.date)
        }
        // Calculate the total and number of expenses for each month.
        .map { (month, monthlyExpenses) ->
            MonthlySpending(
                month = month,
                total = monthlyExpenses.sumOf { it.amount },
                expenseCount = monthlyExpenses.size
            )
        }
        // Put the most recent month at the top.
        .sortedByDescending { it.month }
}
