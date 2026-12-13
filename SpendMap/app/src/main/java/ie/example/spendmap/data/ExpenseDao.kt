package ie.example.spendmap.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// A DAO (Data Access Object) defines how the app communicates with Room.
// Keeping database operations here means screens don't need to write SQL.
@Dao
interface ExpenseDao {

    // Return all expenses, with the newest dates appearing first.
    // Flow automatically emits an updated list when the table changes,
    // so the UI refreshes without needing to reload manually.
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    // Find one expense using its unique database ID.
    // Used when the user opens the Details screen.
    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseById(expenseId: Int): Expense?

    // Save a new expense.
    // Room generates its ID because the Expense entity uses autoGenerate.
    // Returns the new row ID.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense): Long

    // Replace an existing expense with its edited version.
    @Update
    suspend fun updateExpense(expense: Expense)

    // Remove an existing expense from the database.
    @Delete
    suspend fun deleteExpense(expense: Expense)
}