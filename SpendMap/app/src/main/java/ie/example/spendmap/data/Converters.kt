
package ie.example.spendmap.data

import androidx.room.TypeConverter
import java.time.LocalDate

// Room uses these functions whenever it needs to store or retrieve a LocalDate.
// SQLite stores the date as text, while the app continues using LocalDate.
class Converters {

    // Convert LocalDate into text before saving it in the database.
    // ISO format keeps the date in a consistent year-month-day format.
    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? {
        return date?.toString()
    }

    // Convert the stored text back into LocalDate when reading an expense.
    @TypeConverter
    fun toLocalDate(dateString: String?): LocalDate? {
        return dateString?.let {
            LocalDate.parse(it)
        }
    }
}
