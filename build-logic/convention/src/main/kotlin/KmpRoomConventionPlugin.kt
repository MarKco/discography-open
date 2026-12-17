import androidx.room.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Room on a KMP library (see [KmpLibraryConventionPlugin]): the compiler runs once per target. */
class KmpRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(pluginId("ksp"))
        pluginManager.apply(pluginId("room"))
        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }
        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                api(libs.lib("androidx-room-runtime"))
            }
        }
        dependencies {
            add("kspAndroid", libs.lib("androidx-room-compiler"))
            add("kspJvm", libs.lib("androidx-room-compiler"))
        }
    }
}
