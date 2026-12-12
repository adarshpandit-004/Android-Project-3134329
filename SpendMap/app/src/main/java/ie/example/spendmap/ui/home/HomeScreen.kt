package ie.example.spendmap.ui.home

import ie.example.spendmap.SpendMapApplication
import ie.example.spendmap.data.BudgetNotificationHelper
import ie.example.spendmap.data.Expense
import ie.example.spendmap.ui.add.AddExpenseActivity
import ie.example.spendmap.ui.details.ExpenseDetailsActivity
import ie.example.spendmap.ui.home.calculateCategorySpending
import ie.example.spendmap.ui.home.CategorySpendingChart
import ie.example.spendmap.ui.home.MonthlyHistoryActivity
import ie.example.spendmap.ui.map.SpendingMapScreen

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.time.LocalDate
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

    // Observe the saved budget. Compose updates the screen when it changes.
    val monthlyBudget = settingsStore.monthlyBudget.collectAsState(
        initial = 1000.0
    ).value

    // Launch saving operations without blocking the screen.
    val coroutineScope = rememberCoroutineScope()

    // Read the latest expense list from the ViewModel.
    // The screen recomposes whenever Room reports a change.
    val expenses = homeViewModel.expenses.collectAsState().value

    // Observe database errors reported by the ViewModel.
    val databaseError = homeViewModel.errorMessage.collectAsState().value

    // Only count expenses that belong to the current month and year.
    val currentMonthExpenses = expenses.filter {
        it.date.month == LocalDate.now().month &&
                it.date.year == LocalDate.now().year
    }

    // Use the same current-month expense list as the monthly budget card.
    // This keeps the chart and budget calculations consistent.
    val categoryTotals = calculateCategorySpending(currentMonthExpenses)

    // Controls whether the budget editing window is visible.
    var showBudgetDialog by remember { mutableStateOf(false) }
    var budgetInput by remember { mutableStateOf("1000.00") }

    // Controls whether the Settings window is visible.
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Controls whether Home or the Spending Map is currently displayed.
    var showSpendingMap by remember { mutableStateOf(false) }

    // AddExpenseActivity saves directly to Room, so the launcher does not need
    // to extract expense extras from the result Intent.
    val addExpenseLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // Room updates homeViewModel.expenses automatically once saved.
    }

    // Each new shake opens Add Expense through the same launcher as "+".
    LaunchedEffect(shakeCount) {
        if (shakeCount > 0) {
            val intent = Intent(context, AddExpenseActivity::class.java)
            addExpenseLauncher.launch(intent)
        }
    }

    // Open the Details screen and wait for an edit or delete instruction.
    val detailsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data

            if (data != null) {
                val expenseId = data.getIntExtra(
                    ExpenseDetailsActivity.EXTRA_EXPENSE_ID, -1
                )
                val action = data.getStringExtra(
                    ExpenseDetailsActivity.EXTRA_ACTION
                )

                // Find the selected expense so we can update or remove it.
                val expense = expenses.find { it.id == expenseId }

                if (expense != null) {
                    when (action) {
                        ExpenseDetailsActivity.ACTION_EDIT -> {
                            val amount = data.getDoubleExtra(
                                ExpenseDetailsActivity.EXTRA_AMOUNT, 0.0
                            )
                            val category = data.getStringExtra(
                                ExpenseDetailsActivity.EXTRA_CATEGORY
                            ) ?: ""
                            val dateText = data.getStringExtra(
                                ExpenseDetailsActivity.EXTRA_DATE
                            ) ?: ""
                            val note = data.getStringExtra(
                                ExpenseDetailsActivity.EXTRA_NOTE
                            ) ?: ""

                            val date = try {
                                LocalDate.parse(dateText)
                            } catch (exception: Exception) {
                                null
                            }

                            if (
                                amount > 0.0 &&
                                category.isNotBlank() &&
                                date != null
                            ) {
                                // Keep the original coordinates when editing an expense.
                                homeViewModel.updateExpense(
                                    Expense(
                                        id = expenseId,
                                        amount = amount,
                                        category = category,
                                        date = date,
                                        note = note,
                                        latitude = expense.latitude,
                                        longitude = expense.longitude
                                    )
                                )
                            }
                        }

                        ExpenseDetailsActivity.ACTION_DELETE -> {
                            // Deleting from Room updates the observed StateFlow automatically.
                            homeViewModel.deleteExpense(expense)
                        }
                    }
                }
            }
        }
    }

    val totalSpent = currentMonthExpenses.sumOf { it.amount }

    // The progress bar uses a value between zero and one.
    val budgetProgress = (totalSpent / monthlyBudget)
        .toFloat()
        .coerceIn(0f, 1f)

    // This percentage is not capped, so it can show more than 100%.
    val budgetPercentage = (totalSpent / monthlyBudget) * 100

    // Create the helper that sends Android budget notifications.
    val notificationHelper = remember(context) {
        BudgetNotificationHelper(context)
    }

    // Use the current year and month to keep alert records separate
    // for each monthly budget period.
    val currentMonthKey = YearMonth.now().toString()

    // Check the spending total whenever it, the budget, or the alert
    // preference changes.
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
            // Work out the two notification thresholds.
            val spendingPercentage = totalSpent / monthlyBudget

            // Send the 80% warning once per month.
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

            // Send the 100% warning once per month.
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

    // Phone Back returns to Home instead of closing the app while on the map.
    BackHandler(enabled = showSpendingMap) {
        showSpendingMap = false
    }

    // Display the map while keeping the expense list in this screen's state.
    if (showSpendingMap) {
        SpendingMapScreen(
            expenses = expenses,
            onBack = {
                showSpendingMap = false
            },
            onExpenseClick = { expense ->
                val intent = Intent(
                    context,
                    ExpenseDetailsActivity::class.java
                ).apply {
                    // The details screen loads the rest of the expense from Room.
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
                    title = { Text("SpendMap") },
                    actions = {

                        // Open the Spending Map and pass it the current expenses.
                        TextButton(
                            onClick = {
                                showSpendingMap = true
                            }
                        ) {
                            Text("Spending Map")
                        }

                        // Open Settings without leaving the Home screen.
                        TextButton(
                            onClick = {
                                showSettingsDialog = true
                            }
                        ) {
                            Text("Settings")
                        }

                        // Keep the monthly budget editing option.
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
                        // Explicit Intent opens our Add Expense Activity.
                        val intent = Intent(context, AddExpenseActivity::class.java)
                        addExpenseLauncher.launch(intent)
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

                // The budget display is now handled by its own composable.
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

                item {
                    CategorySpendingChart(
                        categoryTotals = categoryTotals
                    )
                }

                item {
                    OutlinedButton(
                        onClick = {
                            // Open the separate monthly history screen.
                            context.startActivity(
                                Intent(context, MonthlyHistoryActivity::class.java)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View Monthly History")
                    }
                }

                item {
                    if (databaseError.isNotBlank()) {
                        ErrorMessage(message = databaseError)
                    }
                }

                item {
                    Text(
                        text = "Recent expenses",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                item {
                    ExpenseList(
                        expenses = expenses,
                        onExpenseClick = { expense ->
                            val intent = Intent(
                                context,
                                ExpenseDetailsActivity::class.java
                            ).apply {
                                // The details screen loads the rest of the expense from Room.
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

    // Settings contains the shake, automatic theme, and budget alert switches.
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

                            // Explain why the switch is disabled without an accelerometer.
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

                    // Automatic light/dark theme setting.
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

                    // Let the user choose whether SpendMap can send budget notifications.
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

    // A small dialog lets the user change the monthly spending limit.
    if (showBudgetDialog) {
        BudgetDialog(
            budgetInput = budgetInput,
            onBudgetInputChange = { newValue ->
                budgetInput = newValue
            },
            onSave = {
                val newBudget = budgetInput.toDoubleOrNull()

                if (newBudget != null && newBudget > 0) {
                    coroutineScope.launch {
                        try {
                            // Save the new budget permanently in DataStore.
                            settingsStore.saveMonthlyBudget(newBudget)

                            showBudgetDialog = false
                        } catch (exception: Exception) {
                            // Keep the dialog open if saving fails.
                            // The user can correct the value or try again.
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