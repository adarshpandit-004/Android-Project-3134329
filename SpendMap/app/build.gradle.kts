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
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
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
    // Jetpack Compose dependencies.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // Android core and lifecycle support.
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Provides ViewModel and viewModelScope.
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    // Stores app settings and budget preferences persistently.
    implementation(libs.androidx.datastore.preferences)

    // Retrieves the phone's current location.
    implementation(libs.play.services.location)

    // Displays OpenStreetMap maps.
    implementation(libs.osmdroid)

    // Room local database.
    implementation(libs.androidx.room.runtime)

    // Generates Room database implementation code.
    ksp(libs.androidx.room.compiler)

    // Unit testing.
    testImplementation(libs.junit)

    // Instrumented and Compose UI testing.
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    // Debugging and Compose preview tools.
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}