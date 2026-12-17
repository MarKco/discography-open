import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Compose Multiplatform on top of [KmpLibraryConventionPlugin]: UI shared by the Android app and the desktop app.
 * Resources (strings, fonts, drawables) live in `src/commonMain/composeResources` and are read through the generated `Res` class.
 */
class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(pluginId("discography-kmp-library"))
        pluginManager.apply(pluginId("compose-compiler"))
        pluginManager.apply("org.jetbrains.compose")
        // `<module package>.generated.resources.Res`, always generated (even in a module that only holds strings).
        (extensions.getByType<ComposeExtension>() as ExtensionAware).extensions.configure<ResourcesExtension>("resources") {
            packageOfResClass = "com.ilsecondodasinistra.discography" + path.replace(':', '.').replace('-', '_') + ".generated.resources"
            generateResClass = ResourcesExtension.ResourceClassGeneration.Always
            publicResClass = true
        }
        extensions.configure<KotlinMultiplatformExtension> {
            targets.withType(KotlinMultiplatformAndroidLibraryTarget::class.java).configureEach {
                // Compose resources are packaged as Android assets.
                androidResources.enable = true
            }
            sourceSets.getByName("commonMain").dependencies {
                api(libs.lib("cmp-runtime"))
                api(libs.lib("cmp-foundation"))
                api(libs.lib("cmp-ui"))
                api(libs.lib("cmp-animation"))
                api(libs.lib("cmp-material3"))
                api(libs.lib("cmp-components-resources"))
            }
        }
    }
}
