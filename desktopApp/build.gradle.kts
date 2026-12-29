plugins {
    alias(libs.plugins.discography.jvm.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":core:catalog"))
    implementation(libs.kotlinx.serialization.json)
    implementation(project(":core:ui"))
    implementation(project(":core:designsystem"))
    implementation(project(":shared:app"))
    implementation(project(":feature:addrelease"))
    implementation(project(":feature:artist"))
    implementation(project(":feature:collection"))
    implementation(project(":feature:detail"))
    implementation(project(":feature:kpis"))
    implementation(project(":feature:listeningstats"))
    implementation(project(":feature:overview"))
    implementation(project(":feature:quiz"))
    implementation(project(":feature:random"))
    implementation(project(":feature:paths"))
    implementation(project(":feature:separation"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:spending"))
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.cmp.components.resources)
    // Coil and Compose need a Dispatchers.Main on the desktop.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:${libs.versions.kotlinxCoroutines.get()}")
}

// The version of the app, the same as Android's (gradle.properties): shown in Settings, and the package version.
val appVersionName = providers.gradleProperty("appVersionName").get()
val generateAppVersion = tasks.register("generateAppVersion") {
    val out = layout.buildDirectory.dir("generated/appVersion")
    val name = appVersionName
    inputs.property("name", name)
    outputs.dir(out)
    doLast {
        val dir = out.get().asFile.resolve("com/ilsecondodasinistra/discography/desktop")
        dir.mkdirs()
        dir.resolve("AppVersion.kt").writeText("package com.ilsecondodasinistra.discography.desktop\n\ninternal object AppVersion {\n    const val NAME = \"$name\"\n}\n")
    }
}
kotlin.sourceSets.getByName("main").kotlin.srcDir(generateAppVersion)

compose.resources {
    packageOfResClass = "com.ilsecondodasinistra.discography.desktop.generated.resources"
    generateResClass = always
}

compose.desktop {
    application {
        mainClass = "com.ilsecondodasinistra.discography.desktop.MainKt"
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg, org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi, org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb)
            packageName = "Discography"
            // macOS wants three numbers: 6.0 -> 6.0.0
            packageVersion = appVersionName.split(".").let { parts -> (parts + List(3 - parts.size.coerceAtMost(3)) { "0" }).take(3).joinToString(".") }
            description = "La mia collezione di dischi"
            // Room's bundled SQLite and the JDBC-free data layer need only the base modules plus these.
            includeAllModules = true
            // jlink needs a JDK with jmods (the one Gradle downloads may not have them): DISCOGRAPHY_PACKAGING_JDK points at one.
            System.getenv("DISCOGRAPHY_PACKAGING_JDK")?.let { javaHome = it }
            // The Android launcher icon on a macOS rounded square (made by tools/make_mac_icon.py).
            macOS {
                iconFile.set(project.file("icons/Discography.icns"))
                entitlementsFile.set(project.file("entitlements.plist"))
                runtimeEntitlementsFile.set(project.file("entitlements.plist"))
                // "Riconosci il disco" listens to the record through the microphone: without this text macOS never asks and hands the app silence.
                infoPlist {
                    extraKeysRawXml = """
                        <key>NSMicrophoneUsageDescription</key>
                        <string>Discography ascolta il disco che sta girando per riconoscerlo e metterlo su.</string>
                    """.trimIndent()
                }
            }
        }
    }
}

tasks.withType<JavaExec>().configureEach {
    // The catalog folder is found relative to the repo root unless DISCOGRAPHY_CATALOG says otherwise.
    workingDir = rootDir
}
