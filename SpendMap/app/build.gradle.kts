plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)

    // KSP runs Room's compiler to generate database implementation code.
    alias(libs.plugins.ksp)
}

android {
    namespace = "ie.example.spendmap"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "ie.example.spendmap"
        minSdk = 35
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Provides ViewModel and viewModelScope for background database operations.
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    // Preferences DataStore for persisting settings and budget preferences.
    implementation(libs.androidx.datastore.preferences)

    // Retrieves the phone's current location for saved expenses.
    implementation(libs.play.services.location)

    // Displays OpenStreetMap maps inside the Android app.
    implementation(libs.osmdroid)

    // Room provides the local database used to store expenses.
    implementation(libs.androidx.room.runtime)

    // KSP uses this compiler to generate Room's database code.
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}