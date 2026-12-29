import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Kotlin Multiplatform library with two targets: Android (what the phone app links) and JVM (what the desktop app links).
 * Code lives in `commonMain`; platform bits in `androidMain` / `jvmMain`. JDK APIs (java.time, java.io…) are visible in
 * `commonMain` because both targets run on the JVM. No iOS/native targets on purpose.
 * Tests are JVM tests (`jvmTest`, `:module:jvmTest`).
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(pluginId("kotlin-multiplatform"))
        pluginManager.apply(pluginId("android-kotlin-multiplatform-library"))
        extensions.configure<KotlinMultiplatformExtension> {
            targets.withType(KotlinMultiplatformAndroidLibraryTarget::class.java).configureEach {
                namespace = "com.ilsecondodasinistra.discography" + path.replace(':', '.').replace('-', '_')
                compileSdk { version = release(COMPILE_SDK) { minorApiLevel = COMPILE_SDK_MINOR } }
                minSdk = MIN_SDK
                compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
            }
            jvm {
                compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
            }
            sourceSets.getByName("jvmTest").dependencies {
                implementation(libs.lib("junit"))
                implementation(libs.lib("kotlinx-coroutines-test"))
            }
        }
    }
}
