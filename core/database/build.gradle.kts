plugins {
    alias(libs.plugins.discography.kmp.library)
    alias(libs.plugins.discography.kmp.room)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        // The device tests read the exported schemas as assets (src/androidDeviceTest/assets -> ../../schemas).
        androidResources { enable = true }
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            api(libs.koin.core)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
        jvmMain.dependencies {
            // Desktop: SQLite bundled with the app, Android keeps the framework's one.
            api(libs.androidx.sqlite.bundled)
        }
        // Migration tests of the user databases: ./gradlew :core:database:connectedAndroidDeviceTest (needs a device).
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.room.testing)
            implementation(libs.androidx.test.ext.junit)
            implementation(libs.androidx.test.runner)
        }
    }
}
