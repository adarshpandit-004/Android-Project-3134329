
package ie.example.spendmap.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

// Room uses this class to define the structure of the expenses table.
// Each Expense object will eventually be stored as one database row.
@Entity(tableName = "expenses")
data class Expense(

    // Room automatically creates a unique ID when a new expense is inserted.
    // A value of 0 means that Room should generate the ID for us.
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    // The amount of money spent on this expense.
    val amount: Double,

    // The category helps organise expenses, such as Food or Transport.
    val category: String,

    // The date records when the expense happened.
    val date: LocalDate,

    // The note provides an optional description of the expense.
    val note: String = "",

    // Coordinates are optional because users can save expenses without location.
    val latitude: Double? = null,
    val longitude: Double? = null
)
