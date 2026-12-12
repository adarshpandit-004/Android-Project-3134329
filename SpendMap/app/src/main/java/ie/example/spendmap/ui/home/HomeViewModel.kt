
package ie.example.spendmap.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ie.example.spendmap.data.Expense
import ie.example.spendmap.data.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {

    // Expose the saved expenses as observable state.
    // The Home screen updates whenever Room publishes a change.
    val expenses: StateFlow<List<Expense>> =
        repository.allExpenses
            .catch { exception ->
                // Keep a useful error message if the database flow fails.
                _errorMessage.value =
                    "Could not load expenses. Please try again."
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList()
            )

    // Holds an error message when a database operation fails.
    // The screen can observe this value and display feedback.
    private val _errorMessage = MutableStateFlow("")

    val errorMessage: StateFlow<String> =
        _errorMessage.asStateFlow()

    // Clear an old error when the user starts another operation.
    fun clearError() {
        _errorMessage.value = ""
    }

    // Save a new expense through the repository.
    fun insertExpense(expense: Expense) {
        viewModelScope.launch {
            try {
                clearError()
                repository.insertExpense(expense)
            } catch (exception: Exception) {
                _errorMessage.value =
                    "Could not save the expense. Please try again."
            }
        }
    }

    // Update an existing expense.
    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            try {
                clearError()
                repository.updateExpense(expense)
            } catch (exception: Exception) {
                _errorMessage.value =
                    "Could not update the expense. Please try again."
            }
        }
    }

    // Delete an existing expense.
    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            try {
                clearError()
                repository.deleteExpense(expense)
            } catch (exception: Exception) {
                _errorMessage.value =
                    "Could not delete the expense. Please try again."
            }
        }
    }

    // Retrieve one expense using its database ID.
    suspend fun getExpenseById(id: Int): Expense? {
        return try {
            repository.getExpenseById(id)
        } catch (exception: Exception) {
            _errorMessage.value =
                "Could not load the selected expense. Please try again."
            null
        }
    }
}

// Supplies the repository when Android creates the ViewModel.
class HomeViewModelFactory(
    private val repository: ExpenseRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            return HomeViewModel(repository) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}
