plugins {
    alias(libs.plugins.discography.jvm.library)
    alias(libs.plugins.kotlin.serialization)
    application
}

application {
    mainClass = "com.ilsecondodasinistra.discography.importer.MainKt"
}

dependencies {
    implementation(project(":core:catalog"))
}

tasks.named<JavaExec>("run") {
    workingDir = rootDir
    // The download can take a while: stream the logs.
    standardOutput = System.out
}
