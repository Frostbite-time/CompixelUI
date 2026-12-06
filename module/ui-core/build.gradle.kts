plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
}

dependencies {
    api(project(":platform"))
    api(libs.compose.runtime)
    // Colors of schemes and their values
    api(libs.compose.ui)
}
