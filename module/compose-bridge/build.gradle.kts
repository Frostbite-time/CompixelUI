plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
}

dependencies {
    api(project(":platform"))
    api(project(":render"))
    api(libs.compose.runtime)
    api(libs.compose.ui)
    implementation(libs.compose.foundation)
    // Skiko's AWT classes load it; CompixelUI itself dispatches on its host's thread.
    runtimeOnly("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.11.0")
    implementation(libs.navigationevent.core)
    implementation(libs.navigationevent.compose)
}
