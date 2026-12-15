plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
}

dependencies {
    api(project(":compose-bridge"))
    api(project(":ui-core"))
    api(libs.compose.animation)
    testImplementation(libs.compose.foundation)
    testImplementation(libs.navigationevent.compose)
}
