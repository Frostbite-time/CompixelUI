# Compatibility

[简体中文](../zh-CN/compatibility.md) · [All guides](../README.md) · [FAQ](faq.md)

## Minecraft versions & platform matrix

| Minecraft | Loader | Minimum loader version | Java | Graphics backend | Maven artifact (`dev.compixel`) |
| --- | --- | --- | :---: | --- | --- |
| 1.20.1 | Forge | `47.2.18` | 17 | OpenGL / CPU | `compixel-forge-1.20.1` |
| 1.21.1 | NeoForge | `21.1.1` | 21 | OpenGL / CPU | `compixel-neoforge-1.21.1` |
| 26.1.2 | NeoForge | `26.1.2.0-beta` | 25 | OpenGL / CPU | `compixel-neoforge-26.1.2` |
| 26.2 | NeoForge | `26.2.0.6-beta` | 25 | OpenGL / Vulkan / CPU | `compixel-neoforge-26.2` |
| 26.3 | NeoForge | `26.3.0.0-beta` | 25 | OpenGL / Vulkan / CPU | `compixel-neoforge-26.3` |
| 26.4 / 26.4.1 | NeoForge | `26.4.0.16-beta` | 25 | OpenGL / Vulkan / CPU | `compixel-neoforge-26.4` |

- Each Minecraft version ships its own build while keeping public package and class names consistent (including `dev.compixel.forge`).
- Every version also publishes `sources`, `javadoc`, and `development` (F8 showcase) classifiers; keep `google()` in `repositories` so Gradle can resolve AndroidX compile dependencies.
- Native libraries for Windows, Linux and macOS (`x64` and `arm64`) are bundled in every release.

### Forge 1.20.1 development setup

Forge 1.20.1 artifacts use SRG names. With ModDevGradle Legacy, `mod…` configurations do not carry transitive dependencies, so declare the coordinate on both remapped and standard configurations to pull the Compose runtime and compile dependencies:

```groovy
dependencies {
    modCompileOnly "dev.compixel:compixel-forge-1.20.1:${compixel_version}"
    modLocalRuntime "dev.compixel:compixel-forge-1.20.1:${compixel_version}"
    compileOnly "dev.compixel:compixel-forge-1.20.1:${compixel_version}"
    localRuntime "dev.compixel:compixel-forge-1.20.1:${compixel_version}"

    compileOnly "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    compileOnly "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    compileOnly "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"

    additionalRuntimeClasspath "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"
}
```

## External Kotlin runtime

CompixelUI **does not bundle** Kotlin standard libraries. The runtime environment must provide **Kotlin `>= 2.2.21`** along with compatible `kotlinx-coroutines-core` and `kotlinx-serialization-core` (CompixelUI itself is built with Kotlin `2.4.10` and Compose `1.13.0`):

- **Players**: install a Kotlin runtime mod matching your Minecraft version (for example, **Kotlin for Forge 6.6.0** on 26.4). If missing or outdated, startup displays a clear error screen explaining what to install.
- **Mod developers** choose the Kotlin dependencies for their project. The [getting started example](getting-started.md) declares the official Kotlin libraries for compilation. For `runClient`, use `additionalRuntimeClasspath` on 1.20.1 and 1.21.1, or `localRuntime` on 26.x. On 26.x, ensure these libraries are directly visible on the application classpath.

## Graphics backends

CompixelUI automatically follows Minecraft's active graphics API (OpenGL, or Vulkan when enabled on Minecraft `26.2`, `26.3` and `26.4`). Override it with `-Dcompixel.backend=<value>`:

| Value | Behavior |
| --- | --- |
| `auto` (default) | Follows Minecraft's active graphics backend |
| `opengl` | Forces the OpenGL GPU backend |
| `vulkan` | Forces the Vulkan GPU backend (`26.2`, `26.3` and `26.4` only) |
| `cpu` | Slow software rasterizer, useful for isolating graphics driver issues |

## Loader & version API differences

| Area | Forge 1.20.1 | NeoForge 1.21.1 | NeoForge 26.1.2 / 26.2 / 26.3 / 26.4 |
| --- | --- | --- | --- |
| Mod metadata | `mods.toml` (`mandatory = true`) | `neoforge.mods.toml` (`type = "required"`) | `neoforge.mods.toml` (`type = "required"`) |
| Menu screen registration | `FMLClientSetupEvent` + `MenuScreens.register` | `RegisterMenuScreensEvent` | ≤26.3 `RegisterMenuScreensEvent`<br>26.4 `DependentDeferredRegister.createMenuScreens` |
| HUD layer registration | `RegisterGuiOverlaysEvent` (`IGuiOverlay`) | `RegisterGuiLayersEvent` (`LayeredDraw.Layer`) | ≤26.3 `RegisterGuiLayersEvent` (`GuiLayer`)<br>26.4 `RegisterHudLayersEvent` (`HudLayer`) |
| Native drawing context | `GuiGraphics` | `GuiGraphics` | `GuiGraphicsExtractor` |
| Vanilla menu-sync codecs | `MinecraftSyncCodecs.buffer` | `MinecraftSyncCodecs.registry` | `MinecraftSyncCodecs.registry` |

## Keyboard, IME & third-party mods

- **Text input & IME**: keys and punctuation respect the active keyboard layout with selection and clipboard support. On `26.x`, focused fields hook directly into Minecraft's native text input with inline IME preedit composition; on `1.20.1` and `1.21.1`, composition appears in the OS IME candidate window.
- **Pointer cursors**: on `26.x`, Ore controls and `UiCursors` switch Minecraft's native pointer cursor by interaction semantics (slots, scrollbars and disabled controls stay on the default cursor); `1.20.1` and `1.21.1` keep the default cursor.
- **Keyboard focus** — When a Compose control has focus, `Screen.getFocused()` returns a shared `GuiEventListener` for that screen. Native widgets and recipe viewers can take focus from buttons, sliders, text fields and custom focusable controls. Only text input activates IME handling and suppresses inventory shortcuts. A focus transfer cancels uncommitted IME composition.
- **Recipe viewers & other mods** keep the vanilla `AbstractContainerScreen` hooks. Native widgets take input before the main scene. [Compose overlays](overlays.md) have priority over both. This relies on other listeners respecting cancellation of loader input and tooltip events.
- **Dedicated servers**: safe to install on physical servers — server execution never touches client graphics or Compose classes.
