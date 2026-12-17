// Not the feature convention: widgets need neither navigation, ViewModels nor serialization.
plugins {
    alias(libs.plugins.discography.android.library.compose)
}

android {
    namespace = "com.ilsecondodasinistra.discography.feature.widget"
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
}
