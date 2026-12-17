plugins {
    alias(libs.plugins.discography.kmp.feature)
}

kotlin {
    sourceSets.commonMain.dependencies {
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
        implementation(libs.cmp.ui.backhandler)
        implementation(libs.androidx.lifecycle.viewmodel.navigation3)
        implementation(libs.jb.navigation3.ui)
    }
}
