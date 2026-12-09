package ie.example.spendmap.ui.details

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import ie.example.spendmap.SpendMapApplication
import ie.example.spendmap.data.Expense
import ie.example.spendmap.data.ExpenseRepository
import ie.example.spendmap.ui.theme.SpendMapTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

class ExpenseDetailsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Only the ID is needed to find the expense in the database.
        val expenseId = intent.getIntExtra(EXTRA_EXPENSE_ID, -1)

        if (expenseId == -1) {
            finish()
            return
        }

        // Get the repository shared by the application.
        val repository =
            (application as SpendMapApplication).expenseRepository

        // Load the latest saved version of this expense from Room.
        lifecycleScope.launch {
            try {
                val expense = repository.getExpenseById(expenseId)

                if (expense == null) {
                    Toast.makeText(
                        this@ExpenseDetailsActivity,
                        "This expense could not be found.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                    return@launch
                }

                // Show the details only after the database record is loaded.
                showExpenseDetails(expense, repository)

            } catch (exception: Exception) {
                Toast.makeText(
                    this@ExpenseDetailsActivity,
                    "Could not load this expense.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }

    private fun showExpenseDetails(
        expense: Expense,
        repository: ExpenseRepository
    ) {
        setContent {
            SpendMapTheme {
                ExpenseDetailsScreen(
                    expenseId = expense.id,
                    startingAmount = expense.amount.toString(),
                    startingCategory = expense.category,
                    startingDate = expense.date.toString(),
                    startingNote = expense.note,

                    onSave = { newAmount, newCategory, newDate, newNote ->

                        // Keep the original ID and location while updating the edited fields.
                        val updatedExpense = expense.copy(
                            amount = newAmount,
                            category = newCategory,
                            date = LocalDate.parse(newDate),
                            note = newNote
                        )

                        // Save the updated record directly into Room.
                        lifecycleScope.launch {
                            try {
                                repository.updateExpense(updatedExpense)

                                Toast.makeText(
                                    this@ExpenseDetailsActivity,
                                    "Expense updated.",
                                    Toast.LENGTH_SHORT
                                ).show()

                                finish()

                            } catch (exception: Exception) {
                                Toast.makeText(
                                    this@ExpenseDetailsActivity,
                                    "Could not update the expense. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },

                    onDelete = {
                        // Delete the selected record directly from Room.
                        lifecycleScope.launch {
                            try {
                                repository.deleteExpense(expense)

                                Toast.makeText(
                                    this@ExpenseDetailsActivity,
                                    "Expense deleted.",
                                    Toast.LENGTH_SHORT
                                ).show()

                                finish()

                            } catch (exception: Exception) {
                                Toast.makeText(
                                    this@ExpenseDetailsActivity,
                                    "Could not delete the expense. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },

                    onCancel = {
                        setResult(RESULT_CANCELED)
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_EXPENSE_ID = "expense_id"
        const val EXTRA_AMOUNT = "expense_amount"
        const val EXTRA_CATEGORY = "expense_category"
        const val EXTRA_DATE = "expense_date"
        const val EXTRA_NOTE = "expense_note"
        const val EXTRA_ACTION = "expense_action"

        const val ACTION_EDIT = "edit"
        const val ACTION_DELETE = "delete"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailsScreen(
    expenseId: Int,
    startingAmount: String,
    startingCategory: String,
    startingDate: String,
    startingNote: String,
    onSave: (Double, String, String, String) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    // Start the editable fields with the values loaded from Room.
    var amount by remember(expenseId) { mutableStateOf(startingAmount) }
    var category by remember(expenseId) { mutableStateOf(startingCategory) }
    var date by remember(expenseId) { mutableStateOf(startingDate) }
    var note by remember(expenseId) { mutableStateOf(startingNote) }
    var errorMessage by remember { mutableStateOf("") }

    // Keep track of whether the user has asked to delete this expense.
    // The record is not deleted until the user confirms.
    var showDeleteConfirmation by remember {
        mutableStateOf(false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expense Details") }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "Expense #$expenseId",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount (€)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val parsedAmount = amount.toDoubleOrNull()

                    // LocalDate.parse checks that the date is a real calendar date.
                    val validDate = try {
                        LocalDate.parse(date)
                    } catch (exception: Exception) {
                        null
                    }

                    when {
                        parsedAmount == null || parsedAmount <= 0.0 ->
                            errorMessage = "Enter an amount greater than zero."

                        category.isBlank() ->
                            errorMessage = "Please enter a category."

                        validDate == null ->
                            errorMessage = "Enter a valid date (YYYY-MM-DD)."

                        else -> onSave(
                            parsedAmount,
                            category.trim(),
                            date,
                            note.trim()
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }

            OutlinedButton(
                onClick = {
                    // Ask for confirmation before removing the expense.
                    showDeleteConfirmation = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Delete Expense")
            }

            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel")
            }
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmation = false
            },
            title = {
                Text("Delete expense?")
            },
            text = {
                Text("This expense will be permanently deleted. Are you sure?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmation = false
                        onDelete()
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showDeleteConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}