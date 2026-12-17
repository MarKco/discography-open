plugins {
    alias(libs.plugins.discography.kmp.feature)
}

kotlin {
    sourceSets {
        androidMain.dependencies {
            implementation(project(":core:notifications"))
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.koin.android)
        }
    }
}
