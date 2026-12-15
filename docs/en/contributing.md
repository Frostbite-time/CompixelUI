# Contributing

[简体中文](../zh-CN/contributing.md) · [All guides](../README.md)

This guide covers building CompixelUI from source, local previews, HotSwap debugging, and running verification suites before opening a PR. Commands run from the repository root using Windows PowerShell examples (use `bash gradlew` on Linux and macOS).

## 1. Prerequisites

- Gradle requires JDK 17+ (JDK 25 recommended); Minecraft targets use **JDK 17, 21 and 25**. Gradle discovers or downloads toolchains automatically, or reads custom paths from `COMPIXEL_JDK17`, `COMPIXEL_JDK21` and `COMPIXEL_JDK25`.
- **Node.js** is required for documentation and publication verification scripts.
- Open the repository in IntelliJ IDEA as a Gradle project.

## 2. Building & selecting targets

Use `-PcompixelTargets` (`all`, `none`, or a comma-separated list of Minecraft versions) to skip unrelated Minecraft targets during day-to-day work:

```powershell
.\gradlew.bat '-PcompixelTargets=none' checkCore
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:build
.\gradlew.bat '-PcompixelTargets=1.21.1,26.3' buildAllMods
.\gradlew.bat buildAllMods
```

> Quote `-P` flags containing `=` in Windows PowerShell 5.1.

Artifacts for each target are written under `module/minecraft/<loader>-<version>/build/`:

| Artifact | Purpose |
| --- | --- |
| `release/compixel-….jar` | Player mod JAR (embeds the runtime bundle) |
| `libs/compixel-….jar` | Maven library artifact |
| `libs/…-development.jar` | F8 component showcase development JAR |
| `libs/…-sources.jar`, `libs/…-javadoc.jar` | Sources and Dokka API reference |

To test local changes in another mod project, publish to `build/consumer-maven` and add that folder as a local Maven repository:

```powershell
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:publishAllPublicationsToConsumerRepository
```

## 3. Local preview & HotSwap

### Standalone desktop showcase (no Minecraft needed)

When iterating on `ui-core`, `ui-ore` or `demo`, launch the desktop host directly to browse all 30 component showcases:

```powershell
.\gradlew.bat '-PcompixelTargets=none' :desktop:run
.\gradlew.bat '-PcompixelTargets=none' :desktop:smoke   # Headless smoke screenshots -> module/desktop/build/screenshots
```

### Minecraft client & F8 showcase

```powershell
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:runClient
# On 26.2 / 26.3 / 26.4, optionally append '-PcompixelBackend=vulkan' or '-PcompixelBackend=opengl'
```

Press **F8** in-game to open the built-in component gallery:

![In-game F8 component showcase preview](../assets/preview-en.png)

### IntelliJ IDEA HotSwap

Interactive `runClient` and `:desktop:run` runs automatically attach a lightweight dev-only HotSwap agent (disable with `-PcompixelHotReload=false`):

1. Launch IDEA's `runClient` (or `:desktop:run`) configuration in **Debug** mode — **JetBrains Runtime (JBR)** is recommended so adding/removing methods and lambdas reloads smoothly.
2. After editing `@Composable`, layout or drawing code, invoke **Reload Changed Classes** (`Ctrl+F9`).
3. Active Compose screens recompose in place on the next frame while keeping outer page state (such as the active F8 tab, theme and language).

## 4. Automated testing

- **`checkCore`**: runs module boundary checks (`verifyCoreBoundary`), suite parity checks (`verifySuiteParity`), Spotless formatting checks, shared unit tests and `:desktop:smoke`.
- **In-game acceptance & benchmarks**: `runAcceptance` exercises rendering, input, items, inventories, menu sync, HUDs, resizing and resource reloads in a fresh world; `runBenchmark` records frame timings. Both load the packaged release JAR and require `-PcompixelKotlinProviderJar` pointing to a Kotlin runtime mod JAR:

```powershell
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:runAcceptance '-PcompixelKotlinProviderJar=<kotlin-runtime.jar>'
.\gradlew.bat '-PcompixelTargets=26.3' :minecraft:neoforge-26.3:runBenchmark '-PcompixelBackend=vulkan' '-PcompixelKotlinProviderJar=<kotlin-runtime.jar>'
```

- **Windows isolated desktop**: `tools\run_background_acceptance.ps1` and `tools\run_background_benchmark.ps1` run client suites on a hidden desktop without stealing screen focus; `python tools/summarize_benchmarks.py` compares benchmark reports.
- **Forge 1.20.1 production verification**: run `tools\run_forge_production.ps1` to verify the SRG-remapped player JAR on a real Forge installation.
- **Vulkan validation layers (26.2+)**: append `-PcompixelBackend=vulkan -PcompixelVulkanValidation=true` to enforce Vulkan Validation Layers.

## 5. Pre-PR checklist

1. Format Kotlin, Java and Gradle files with `.\gradlew.bat '-PcompixelTargets=none' spotlessApply`.
2. Run `.\gradlew.bat '-PcompixelTargets=none' checkCore` so boundary checks, formatting and shared tests pass.
3. Apply adapter fixes across all affected Minecraft versions and verify builds and client runs.
4. When changing bundled runtime contents, bump `runtime_version` in `gradle.properties`, run `:runtime:writeBundleLock`, and verify nested Jar-in-Jar version negotiation in `build-logic`.
5. After editing documentation or publication scripts, run:
   ```powershell
   node tools/check_docs.mjs
   node --test tools/mod_publish.test.mjs tools/maven_publication.test.mjs
   ```
