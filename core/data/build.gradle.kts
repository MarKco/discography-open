plugins {
    alias(libs.plugins.discography.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

// Personal sideloaded build: the Discogs token (git-ignored file or env) is compiled in, so
// the APK (and the desktop app) must never be shared. Empty token = adding releases from Discogs is unavailable.
val discogsToken = providers.fileContents(rootProject.layout.projectDirectory.file("tools/discogs.token")).asText
    .orElse(providers.environmentVariable("DISCOGS_TOKEN")).map { it.trim() }.orElse("")

val generateDiscogsToken = tasks.register("generateDiscogsToken") {
    val out = layout.buildDirectory.dir("generated/discogsToken")
    val token = discogsToken
    inputs.property("token", token)
    outputs.dir(out)
    doLast {
        val dir = out.get().asFile.resolve("com/ilsecondodasinistra/discography/core/data/discogs")
        dir.mkdirs()
        dir.resolve("DiscogsToken.kt").writeText(
            "package com.ilsecondodasinistra.discography.core.data.discogs\n\ninternal object DiscogsToken {\n    const val VALUE = \"${token.get()}\"\n}\n",
        )
    }
}

// Genius (annotations of the songs of records added from Discogs): official API token, first non-blank line of the git-ignored file or env. Empty = no notes are downloaded.
val geniusToken = providers.fileContents(rootProject.layout.projectDirectory.file("tools/genius.token")).asText
    .orElse(providers.environmentVariable("GENIUS_TOKEN")).map { text -> text.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty() }.orElse("")

val generateGeniusToken = tasks.register("generateGeniusToken") {
    val out = layout.buildDirectory.dir("generated/geniusToken")
    val token = geniusToken
    inputs.property("token", token)
    outputs.dir(out)
    doLast {
        val dir = out.get().asFile.resolve("com/ilsecondodasinistra/discography/core/data/songtexts")
        dir.mkdirs()
        dir.resolve("GeniusToken.kt").writeText(
            "package com.ilsecondodasinistra.discography.core.data.songtexts\n\ninternal object GeniusToken {\n    const val VALUE = \"${token.get()}\"\n}\n",
        )
    }
}

// Last.fm (the listening history that is read from the user's public profile): API key, first non-blank line of the git-ignored file or env. Empty = no Last.fm.
val lastfmKey = providers.fileContents(rootProject.layout.projectDirectory.file("tools/lastfm.key")).asText
    .orElse(providers.environmentVariable("LASTFM_KEY")).map { text -> text.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty() }.orElse("")

val generateLastfmKey = tasks.register("generateLastfmKey") {
    val out = layout.buildDirectory.dir("generated/lastfmKey")
    val key = lastfmKey
    inputs.property("key", key)
    outputs.dir(out)
    doLast {
        val dir = out.get().asFile.resolve("com/ilsecondodasinistra/discography/core/data/lastfm")
        dir.mkdirs()
        dir.resolve("LastfmKey.kt").writeText(
            "package com.ilsecondodasinistra.discography.core.data.lastfm\n\ninternal object LastfmKey {\n    const val VALUE = \"${key.get()}\"\n}\n",
        )
    }
}

kotlin {
    android {
        androidResources {
            enable = true
            // Images are already WebP: don't waste build time re-compressing them.
            noCompress += listOf("webp")
        }
    }
    sourceSets {
        commonMain {
            kotlin.srcDir(generateDiscogsToken)
            kotlin.srcDir(generateGeniusToken)
            kotlin.srcDir(generateLastfmKey)
            dependencies {
                api(project(":core:model"))
                implementation(project(":core:catalog"))
                implementation(project(":core:database"))
                api(project(":lib:shazam"))
                implementation(libs.androidx.datastore.preferences)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                api(libs.koin.core)
            }
        }
        androidMain.dependencies {
            implementation(libs.androidx.work.runtime)
            implementation(libs.koin.android)
        }
    }
}
