plugins {
    alias(libs.plugins.discography.kmp.compose)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.cmp.ui.util)
        api(libs.cmp.material.icons.extended)
        api(libs.haze)
        api(libs.haze.materials)
    }
}

// The widget (RemoteViews/Glance) needs the vinyl as an Android drawable: src/androidMain/res/drawable/ic_vinyl.xml.
