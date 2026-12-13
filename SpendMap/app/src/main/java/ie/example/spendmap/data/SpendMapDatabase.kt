
package ie.example.spendmap.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

// This annotation tells Room which entities belong to the database.
// Version 1 is the starting version of our SpendMap database.
@Database(
    entities = [Expense::class],
    version = 1,
    exportSchema = false
)

// Register the date converter so Room knows how to store LocalDate.
@TypeConverters(Converters::class)
abstract class SpendMapDatabase : RoomDatabase() {

    // Room generates the implementation of this DAO automatically.
    abstract fun expenseDao(): ExpenseDao

    companion object {

        // Keep one shared database instance for the whole application.
        // This avoids creating multiple connections to the same database.
        @Volatile
        private var INSTANCE: SpendMapDatabase? = null

        // Return the existing database or create it the first time it is needed.
        fun getDatabase(context: Context): SpendMapDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SpendMapDatabase::class.java,
                    "spendmap_database"
                )
                    .build()

                INSTANCE = instance

                instance
            }
        }
    }
}
