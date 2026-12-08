
package ie.example.spendmap.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ie.example.spendmap.data.Expense
import ie.example.spendmap.data.ExpenseRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// The ViewModel connects the Home screen to the expense repository.
// It keeps database operations out of the screen's UI code.
class HomeViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {

    // Observe expenses from Room and expose them as StateFlow.
    // StateFlow allows the Home screen to receive the latest expense list.
    val expenses: StateFlow<List<Expense>> =
        repository.allExpenses.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // Save a new expense without blocking the main UI thread.
    fun insertExpense(expense: Expense) {
        viewModelScope.launch {
            repository.insertExpense(expense)
        }
    }

    // Save changes to an existing expense.
    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            repository.updateExpense(expense)
        }
    }

    // Remove an expense from the database.
    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    // Load one expense when its details are needed.
    suspend fun getExpenseById(expenseId: Int): Expense? {
        return repository.getExpenseById(expenseId)
    }
}

// This factory tells Android how to create HomeViewModel,
// because the ViewModel needs an ExpenseRepository in its constructor.
class HomeViewModelFactory(
    private val repository: ExpenseRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            return HomeViewModel(repository) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}
