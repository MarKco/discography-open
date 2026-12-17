plugins {
    alias(libs.plugins.discography.android.application)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.ilsecondodasinistra.discography"

    defaultConfig {
        // gradle.properties `appApplicationId`: a copy built from another repository can install next to this one.
        applicationId = providers.gradleProperty("appApplicationId").get()
        versionCode = providers.gradleProperty("appVersionCode").get().toInt()
        versionName = providers.gradleProperty("appVersionName").get()
    }

    androidResources {
        // Catalog images are already WebP; uncompressed assets can also be served by file descriptor.
        noCompress += listOf("webp")
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            // Personal sideloaded build: sign with the debug key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

/** Writes res/xml/shortcuts.xml from src/main/shortcuts/shortcuts.xml with the applicationId in `android:targetPackage`. */
abstract class GenerateShortcuts : DefaultTask() {
    @get:InputFile abstract val template: RegularFileProperty
    @get:Input abstract val applicationId: Property<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val xml = outputDir.get().asFile.resolve("xml")
        xml.mkdirs()
        xml.resolve("shortcuts.xml").writeText(template.get().asFile.readText().replace("@applicationId@", applicationId.get()))
    }
}

val generateShortcuts = tasks.register<GenerateShortcuts>("generateShortcuts") {
    template.set(layout.projectDirectory.file("src/main/shortcuts/shortcuts.xml"))
    applicationId.set(providers.gradleProperty("appApplicationId"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(generateShortcuts, GenerateShortcuts::outputDir)
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":shared:app"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:notifications"))
    implementation(project(":feature:collection"))
    implementation(project(":feature:detail"))
    implementation(project(":feature:random"))
    implementation(project(":feature:artist"))
    implementation(project(":feature:widget"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:listeningstats"))
    implementation(project(":feature:spending"))
    implementation(project(":feature:overview"))
    implementation(project(":feature:addrelease"))
    implementation(project(":feature:kpis"))
    implementation(project(":feature:paths"))
    implementation(project(":feature:separation"))
    implementation(project(":feature:quiz"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.kotlinx.serialization.json)
}
