plugins {
    alias(libs.plugins.discography.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            api(project(":core:designsystem"))
            api(libs.coil.compose)
            // Covers of albums only streamed (Last.fm addresses): everything else is a local file.
            api(libs.coil.network.okhttp)
            api(libs.jb.navigation3.ui)
            api(libs.jb.material3.adaptive)
        }
        androidMain.dependencies {
            implementation(libs.androidx.palette)
            implementation(libs.androidx.activity.compose)
        }
    }
}
