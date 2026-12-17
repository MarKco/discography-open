plugins {
    alias(libs.plugins.discography.android.library)
}

android {
    namespace = "com.ilsecondodasinistra.discography.core.notifications"
}

dependencies {
    implementation(project(":core:data"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.android)
}
