import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.gradle.kotlin.dsl.configure

/** A feature screen module shared by the Android app and the desktop app: Compose UI + ViewModels (Koin) + Navigation 3 keys. */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(pluginId("discography-kmp-compose"))
        pluginManager.apply(pluginId("kotlin-serialization"))
        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                api(project(":core:model"))
                api(project(":core:data"))
                api(project(":core:designsystem"))
                api(project(":core:ui"))
                implementation(libs.lib("koin-core-viewmodel"))
                implementation(libs.lib("koin-compose-viewmodel"))
                implementation(libs.lib("androidx-lifecycle-runtime-compose"))
                implementation(libs.lib("androidx-lifecycle-viewmodel-compose"))
                implementation(libs.lib("androidx-navigation3-runtime"))
                implementation(libs.lib("kotlinx-serialization-json"))
            }
            sourceSets.getByName("jvmTest").dependencies {
                implementation(libs.lib("turbine"))
            }
        }
    }
}
