plugins {
    alias(libs.plugins.discography.kmp.feature)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.cmp.ui.backhandler)
    }
}
