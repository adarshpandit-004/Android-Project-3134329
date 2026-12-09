package ie.example.spendmap

import android.app.Application
import ie.example.spendmap.data.ExpenseRepository
import ie.example.spendmap.data.SettingsDataStore
import ie.example.spendmap.data.SpendMapDatabase
import org.osmdroid.config.Configuration
import java.io.File

class SpendMapApplication : Application() {

    // Create the database only when the app first needs it.
    // Room keeps the database instance available for the rest of the app.
    val database by lazy {
        SpendMapDatabase.getDatabase(this)
    }

    // The repository gives the rest of the app one place to access expense data.
    val expenseRepository by lazy {
        ExpenseRepository(database.expenseDao())
    }

    // Keep one shared settings store for the lifetime of the application.
    val settingsDataStore by lazy {
        SettingsDataStore(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()

        // Give the map server a clear app identifier instead of using
        // a generic default User-Agent.
        Configuration.getInstance().userAgentValue = packageName

        // Keep map files inside SpendMap's private app storage.
        // Android manages this folder, so no extra storage permission is needed.
        val mapFolder = File(filesDir, "osmdroid")
        val tileFolder = File(mapFolder, "tiles")

        // Create the folders if they do not already exist.
        mapFolder.mkdirs()
        tileFolder.mkdirs()

        // Tell OSMDroid where to store downloaded map tiles.
        Configuration.getInstance().osmdroidBasePath = mapFolder
        Configuration.getInstance().osmdroidTileCache = tileFolder
    }
}