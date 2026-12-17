plugins {
    alias(libs.plugins.discography.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

// Stand-alone on purpose (no project dependencies): a Shazam client that could be published as its own library.
kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.coroutines.core)
        implementation(libs.kotlinx.serialization.json)
    }
}
