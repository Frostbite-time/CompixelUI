plugins {
    id("compixel.jvm-library") apply false
    id("compixel.runtime-bundle") apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.moddev) apply false
    alias(libs.plugins.shadow) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.spotless)
}

allprojects {
    group = "dev.compixel"
    // Each Minecraft adapter is released on the mod_version in its own gradle.properties. The shared modules ship only
    // inside the adapters and have no version; the runtime bundles get theirs below.
    findProperty("mod_version")?.let { version = it }
}

subprojects {
    plugins.withId("java") {
        tasks.withType<Jar>().configureEach {
            from(rootProject.file("LICENSE")) { into("META-INF/compixel") }
        }
    }
    // Every publication shares these repositories and project metadata. Publishing to the Wintercogs Maven
    // needs the wintercogsUsername/wintercogsPassword properties of a Reposilite access token, which only the
    // release workflow supplies; see .github/workflows/maven-publish.yml.
    plugins.withId("maven-publish") {
        val projectUrl = providers.gradleProperty("mod_url").get()
        configure<PublishingExtension> {
            repositories {
                maven {
                    name = "consumer"
                    setUrl(rootProject.layout.buildDirectory.dir("consumer-maven"))
                }
                maven {
                    name = "wintercogs"
                    url = uri("https://maven.wintercogs.com/releases")
                    credentials(PasswordCredentials::class)
                }
            }
            publications.withType<MavenPublication>().configureEach {
                pom {
                    url = projectUrl
                    scm {
                        url = projectUrl
                        connection = "scm:git:$projectUrl.git"
                        developerConnection = "scm:git:ssh://git@github.com/Frostbite-time/CompixelUI.git"
                    }
                    developers {
                        developer {
                            id = "Frostbite-time"
                            name = "Frostbite-time"
                        }
                    }
                }
            }
        }
    }
}

// The runtime bundle carries Compose, Skiko and nested libraries; Kotlin comes from the host.
val targetSettings =
    java.util.Properties().apply {
        rootProject.file("gradle/minecraft-targets.properties").reader().use { load(it) }
    }

fun targetProject(mc: String) =
    ":" + targetSettings.getProperty("$mc.project").removePrefix("module/").replace('/', ':')

val targetVersions = targetSettings.getProperty("targets").split(",").filter { findProject(targetProject(it)) != null }

val runtime = project(":runtime")

runtime.version = providers.gradleProperty("runtime_version").get()

runtime.extensions.extraProperties["skiko_version"] = libs.versions.skiko.get()

subprojects {
    // Minecraft adapters and pure Java core libraries configure their plugins locally.
    if (!path.startsWith(":minecraft") && name !in setOf("menu-sync", "slot-core")) {
        apply(plugin = "compixel.jvm-library")
    }
}

apply(from = "gradle/verify-core-boundary.gradle.kts")

apply(from = "gradle/verify-suite-parity.gradle.kts")

// One formatter setup for the repository: `spotlessApply` rewrites. Only `checkCore` runs `spotlessCheck`.
spotless {
    isEnforceCheck = false
    val outputs = listOf("**/build/**", "**/run/**", ".work/**", ".gradle/**", ".git/**")
    // Exclude during traversal. targetExclude subtracts another file tree, which scans the output directories first.
    fun formatTargets(vararg patterns: String) =
        rootProject.fileTree(rootDir) {
            include(*patterns)
            exclude(outputs)
        }

    kotlin {
        target(formatTargets("**/src/**/*.kt"))
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle().configure { it.setMaxWidth(120) }
    }
    kotlinGradle {
        target(formatTargets("*.gradle.kts", "**/*.gradle.kts"))
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle().configure { it.setMaxWidth(120) }
    }
    java {
        target(formatTargets("**/src/**/*.java"))
        palantirJavaFormat(libs.versions.palantir.java.format.get())
    }
    // Groovy build scripts only get whitespace rules.
    format("groovyGradle") {
        target(formatTargets("*.gradle", "**/*.gradle"))
        trimTrailingWhitespace()
        leadingTabsToSpaces(4)
        endWithNewline()
    }
}

tasks.register("checkCore") {
    group = "verification"
    dependsOn("verifyCoreBoundary", "verifySuiteParity", "spotlessCheck", ":desktop:smoke")
    dependsOn(
        listOf(
                "platform",
                "render",
                "render-gl",
                "render-vulkan",
                "compose-bridge",
                "host",
                "ui-core",
                "ui-ore",
                "menu-sync",
                "slot-core",
                "demo",
                "desktop",
                "testing",
            )
            .map { ":$it:check" }
    )
}

tasks.register("buildAllMods") {
    group = "build"
    description = "Build and verify all enabled Minecraft targets and their API artifacts."
    doFirst { check(targetVersions.isNotEmpty()) { "Enable Minecraft targets with -PcompixelTargets=all" } }
    dependsOn(targetVersions.map { "${targetProject(it)}:build" })
}

val compileHotSwapAgent =
    tasks.register<JavaCompile>("compileHotSwapAgent") {
        group = "build"
        description = "Compile the lightweight development-only JVM HotSwap agent."
        source = fileTree("tools/hotswap-agent/src") { include("**/*.java") }
        classpath = files()
        destinationDirectory.set(layout.buildDirectory.dir("hotswap/classes"))
        sourceCompatibility = "17"
        targetCompatibility = "17"
        options.release.set(17)
        options.encoding = "UTF-8"
    }

tasks.register<Jar>("prepareHotSwapAgent") {
    group = "build"
    description = "Package the development-only JVM HotSwap agent JAR for IDEA Reload Changed Classes."
    dependsOn(compileHotSwapAgent)
    from(compileHotSwapAgent.map { it.destinationDirectory })
    destinationDirectory.set(layout.buildDirectory.dir("hotswap"))
    archiveFileName.set("compixel-hotswap-agent.jar")
    manifest {
        attributes(
            "Premain-Class" to "dev.compixel.hotswap.HotSwapAgent",
            "Can-Redefine-Classes" to "true",
            "Can-Retransform-Classes" to "true",
        )
    }
}
