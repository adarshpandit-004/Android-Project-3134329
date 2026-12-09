
package ie.example.spendmap.ui.home

import ie.example.spendmap.data.Expense

// Holds the total amount spent in one category.
data class CategoryTotal(
    val category: String,
    val total: Double
)

// Combines expenses that share the same category.
// The result is sorted from the highest spending category to the lowest.
fun calculateCategorySpending(
    expenses: List<Expense>
): List<CategoryTotal> {

    return expenses
        // Group all expenses with the same category together.
        .groupBy { expense ->
            expense.category.trim().ifBlank { "Other" }
        }
        // Add the amounts in each category.
        .map { (category, categoryExpenses) ->
            CategoryTotal(
                category = category,
                total = categoryExpenses.sumOf { it.amount }
            )
        }
        // Display the categories with the highest spending first.
        .sortedByDescending { it.total }
}
