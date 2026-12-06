plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
}

dependencies {
    api(project(":demo"))
    implementation(libs.compose.foundation)
}
