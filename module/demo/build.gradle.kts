plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
}

dependencies {
    api(project(":host"))
    api(project(":ui-ore"))
    implementation(libs.compose.foundation)
}
