package ie.example.spendmap.ui.home

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ie.example.spendmap.SpendMapApplication
import ie.example.spendmap.data.BudgetNotificationHelper
import ie.example.spendmap.ui.add.AddExpenseActivity
import ie.example.spendmap.ui.details.ExpenseDetailsActivity
import ie.example.spendmap.ui.map.SpendingMapScreen
import kotlinx.coroutines.launch
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    shakeEnabled: Boolean,
    shakeCount: Int,
    hasAccelerometer: Boolean,
    onShakeEnabledChange: (Boolean) -> Unit,
    automaticThemeEnabled: Boolean,
    onAutomaticThemeEnabledChange: (Boolean) -> Unit,
    budgetAlertsEnabled: Boolean,
    onBudgetAlertsEnabledChange: (Boolean) -> Unit
) {
    val context = LocalContext.current

    // Get the settings store shared by the application.
    val settingsStore =
        (context.applicationContext as SpendMapApplication).settingsDataStore

    // Observe the saved budget while the screen is active.
    // The screen updates automatically when the saved value changes.
    val monthlyBudget = settingsStore.monthlyBudget.collectAsStateWithLifecycle(
        initialValue = 1000.0
    ).value

    // Launch saving operations without blocking the UI.
    val coroutineScope = rememberCoroutineScope()

    // Observe expenses stored in Room through the ViewModel.
    val expenses = homeViewModel.expenses.collectAsStateWithLifecycle().value

    // Observe database errors reported by the ViewModel.
    val databaseError = homeViewModel.errorMessage.collectAsStateWithLifecycle().value

    // Identify the current calendar month.
    // Remember it so unrelated recompositions do not recreate the value.
    val currentMonth = remember {
        YearMonth.now()
    }

    // Filter expenses to include only the current month.
    // Recalculate only when the expenses or month changes.
    val currentMonthExpenses = remember(expenses, currentMonth) {
        expenses.filter { expense ->
            YearMonth.from(expense.date) == currentMonth
        }
    }

    // Calculate category totals only when monthly expenses change.
    val categoryTotals = remember(currentMonthExpenses) {
        calculateCategorySpending(currentMonthExpenses)
    }

    // Calculate the total monthly spending.
    val totalSpent = remember(currentMonthExpenses) {
        currentMonthExpenses.sumOf { it.amount }
    }

    // Recalculate the progress only when spending or the budget changes.
    // The progress bar uses a value between zero and one.
    val budgetProgress = remember(totalSpent, monthlyBudget) {
        if (monthlyBudget > 0.0) {
            (totalSpent / monthlyBudget).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    // Keep the percentage separate so spending above 100% remains visible.
    val budgetPercentage = remember(totalSpent, monthlyBudget) {
        if (monthlyBudget > 0.0) {
            (totalSpent / monthlyBudget) * 100.0
        } else {
            0.0
        }
    }

    // Sort expenses so the newest entries appear first.
    val sortedExpenses = remember(expenses) {
        expenses.sortedByDescending { it.date }
    }

    // Controls whether the budget editing dialog is visible.
    var showBudgetDialog by remember {
        mutableStateOf(false)
    }

    var budgetInput by remember {
        mutableStateOf("1000.00")
    }

    // Controls whether the Settings dialog is visible.
    var showSettingsDialog by remember {
        mutableStateOf(false)
    }

    // Controls whether Home or the Spending Map is displayed.
    var showSpendingMap by remember {
        mutableStateOf(false)
    }

    // Each new shake opens Add Expense.
    // The expense is saved directly into Room by AddExpenseActivity.
    LaunchedEffect(shakeCount) {
        if (shakeCount > 0) {
            context.startActivity(
                Intent(context, AddExpenseActivity::class.java)
            )
        }
    }

    // Create the helper responsible for Android budget notifications.
    val notificationHelper = remember(context) {
        BudgetNotificationHelper(context)
    }

    // Identify the current month for the notification tracking records.
    val currentMonthKey = currentMonth.toString()

    // Check the spending total whenever it or the budget settings change.
    LaunchedEffect(
        totalSpent,
        monthlyBudget,
        budgetAlertsEnabled,
        currentMonthKey
    ) {
        if (
            budgetAlertsEnabled &&
            monthlyBudget > 0.0 &&
            notificationHelper.canPostNotifications()
        ) {
            val spendingPercentage = totalSpent / monthlyBudget

            // Send the 80% warning once during the current month.
            if (spendingPercentage >= 0.80) {
                val alreadySent = settingsStore.hasBudgetAlertBeenSent(
                    monthKey = currentMonthKey,
                    threshold = 80
                )

                if (!alreadySent) {
                    notificationHelper.show80PercentAlert()

                    settingsStore.markBudgetAlertAsSent(
                        monthKey = currentMonthKey,
                        threshold = 80
                    )
                }
            }

            // Send the 100% warning once during the current month.
            if (spendingPercentage >= 1.0) {
                val alreadySent = settingsStore.hasBudgetAlertBeenSent(
                    monthKey = currentMonthKey,
                    threshold = 100
                )

                if (!alreadySent) {
                    notificationHelper.show100PercentAlert()

                    settingsStore.markBudgetAlertAsSent(
                        monthKey = currentMonthKey,
                        threshold = 100
                    )
                }
            }
        }
    }

    // Pressing Back returns to Home instead of closing the app while
    // the Spending Map is being displayed.
    BackHandler(enabled = showSpendingMap) {
        showSpendingMap = false
    }

    // Display the map using the expenses currently stored in Room.
    if (showSpendingMap) {
        SpendingMapScreen(
            expenses = expenses,
            onBack = {
                showSpendingMap = false
            },
            onExpenseClick = { expense ->
                // Pass only the database ID.
                // ExpenseDetailsActivity loads the remaining details from Room.
                val intent = Intent(
                    context,
                    ExpenseDetailsActivity::class.java
                ).apply {
                    putExtra(
                        ExpenseDetailsActivity.EXTRA_EXPENSE_ID,
                        expense.id
                    )
                }

                context.startActivity(intent)
            }
        )
    } else {

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text("SpendMap")
                    },
                    actions = {

                        // Open the Spending Map.
                        TextButton(
                            onClick = {
                                showSpendingMap = true
                            }
                        ) {
                            Text("Spending Map")
                        }

                        // Open the application settings.
                        TextButton(
                            onClick = {
                                showSettingsDialog = true
                            }
                        ) {
                            Text("Settings")
                        }

                        // Open the monthly budget editor.
                        TextButton(
                            onClick = {
                                budgetInput = monthlyBudget.toString()
                                showBudgetDialog = true
                            }
                        ) {
                            Text("Edit budget")
                        }
                    }
                )
            },

            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        // AddExpenseActivity saves directly into Room.
                        // Home observes the database and updates automatically.
                        context.startActivity(
                            Intent(context, AddExpenseActivity::class.java)
                        )
                    }
                ) {
                    Text("+")
                }
            }

        ) { paddingValues ->

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Display the monthly budget card.
                item {
                    BudgetCard(
                        context = context,
                        totalSpent = totalSpent,
                        monthlyBudget = monthlyBudget,
                        budgetProgress = budgetProgress,
                        budgetPercentage = budgetPercentage,
                        expenseCount = currentMonthExpenses.size
                    )
                }

                // Display category spending for the current month.
                item {
                    CategorySpendingChart(
                        categoryTotals = categoryTotals
                    )
                }

                // Open the complete monthly spending history.
                item {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(
                                    context,
                                    MonthlyHistoryActivity::class.java
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View Monthly History")
                    }
                }

                // Display database errors when the ViewModel reports them.
                if (databaseError.isNotBlank()) {
                    item {
                        ErrorMessage(
                            message = databaseError
                        )
                    }
                }

                // Recent expenses heading.
                item {
                    Text(
                        text = "Recent expenses",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                // Show a helpful message when the database has no expenses.
                if (sortedExpenses.isEmpty()) {
                    item {
                        EmptyExpensesState()
                    }
                }

                // Give every expense its own LazyColumn entry.
                // The database ID provides a stable key when the list changes.
                items(
                    items = sortedExpenses,
                    key = { expense -> expense.id }
                ) { expense ->

                    // Reuse the existing ExpenseRow component for each entry.
                    ExpenseRow(
                        expense = expense,
                        onClick = {
                            // Open the Details screen using the saved database ID.
                            val intent = Intent(
                                context,
                                ExpenseDetailsActivity::class.java
                            ).apply {
                                putExtra(
                                    ExpenseDetailsActivity.EXTRA_EXPENSE_ID,
                                    expense.id
                                )
                            }

                            context.startActivity(intent)
                        }
                    )
                }
            }
        }
    }

    // Display the application Settings dialog.
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = {
                showSettingsDialog = false
            },

            title = {
                Text("Settings")
            },

            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    // Shake detection setting.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Shake to add expense",
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Text(
                                text = "Shake your phone to open the Add Expense screen.",
                                style = MaterialTheme.typography.bodySmall
                            )

                            // Explain why shake detection is unavailable.
                            if (!hasAccelerometer) {
                                Text(
                                    text = "Your phone doesn't support shake detection.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Switch(
                            checked = shakeEnabled && hasAccelerometer,
                            enabled = hasAccelerometer,
                            onCheckedChange = { enabled ->
                                onShakeEnabledChange(enabled)
                            }
                        )
                    }

                    // Automatic light and dark theme setting.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Automatic light/dark theme",
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Text(
                                text = "Use the phone's surrounding light level to choose the app theme.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Switch(
                            checked = automaticThemeEnabled,
                            onCheckedChange = { enabled ->
                                onAutomaticThemeEnabledChange(enabled)
                            }
                        )
                    }

                    // Optional monthly budget notifications.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Budget alerts")

                            Text(
                                text = "Notify me when spending reaches 80% and 100% of my budget.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = budgetAlertsEnabled,
                            onCheckedChange = onBudgetAlertsEnabledChange
                        )
                    }
                }
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        showSettingsDialog = false
                    }
                ) {
                    Text("Done")
                }
            }
        )
    }

    // Display the monthly budget editing dialog.
    if (showBudgetDialog) {
        BudgetDialog(
            budgetInput = budgetInput,

            onBudgetInputChange = { newValue ->
                budgetInput = newValue
            },

            onSave = {
                val newBudget = budgetInput.toDoubleOrNull()

                if (newBudget != null && newBudget > 0.0) {

                    coroutineScope.launch {
                        try {
                            // Save the new budget permanently in DataStore.
                            settingsStore.saveMonthlyBudget(newBudget)

                            showBudgetDialog = false

                        } catch (exception: Exception) {

                            // Keep the dialog open if saving fails.
                            Toast.makeText(
                                context,
                                "Could not save the budget. Please try again.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                } else {

                    Toast.makeText(
                        context,
                        "Enter a valid budget greater than zero.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },

            onDismiss = {
                showBudgetDialog = false
            }
        )
    }
}