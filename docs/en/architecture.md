# Architecture

[简体中文](../zh-CN/architecture.md) · [All guides](../README.md)

CompixelUI is a single Gradle build. Shared modules hold everything that doesn't depend on Minecraft, and one adapter per Minecraft version connects them to the game.

```mermaid
flowchart TB
    adapter["Minecraft adapters<br/>forge-1.20.1 · neoforge-1.21.1 · 26.1.2 · 26.2 · 26.3"]
    subgraph shared["Shared modules: no Minecraft code"]
        host --> bridge[compose-bridge]
        bridge --> platform
        bridge --> render
        gl[render-gl] --> render
        vk[render-vulkan] --> render
        core[ui-core]
        core --> platform
        host --> core
        ore[ui-ore] --> core
        sync["menu-sync · slot-core"]
    end
    adapter --> host
    adapter --> ore
    adapter --> gl
    adapter -.->|26.2, 26.3| vk
    adapter --> sync
```

## Modules

| Module | Role |
| --- | --- |
| `platform` | Viewport, input, clipboard and other contracts with the host game |
| `render` | Frames, GPU resources and profiling |
| `compose-bridge` | Runs Compose on the host's UI thread, records frames and draws native images |
| `host` | UI sessions, `gameState` subscriptions, `ScreenTransition`, the player's color choices, and `UiLayer`, the Compose layer that every screen and HUD layer is built on |
| `render-gl`, `render-vulkan` | The OpenGL and Vulkan renderers |
| `ui-core` | What a design system plugs into: the design around a host's content, the visibility its popups follow during screen transitions, color and sound schemes, sound playback locals, and `CtrlOrCmd`, the key in Ctrl's role (Command on macOS, Ctrl elsewhere) |
| `ui-ore` | Ore UI components, colors, font and the color editor |
| `menu-sync` | The menu synchronization protocol, with the client's and the server's sessions |
| `slot-core` | Slot rules and shift-click routes |
| `module/minecraft/<loader>-<version>` | Screens, HUD layers, input, items, menus and GPU access for one Minecraft version |
| `module/runtime` | Packaging of Compose, Skiko and nested support libraries |
| `module/demo`, `module/desktop`, `module/testing` | The component preview, a desktop window for it, and shared test code |
| `build-logic`, `gradle`, `tools` | Build conventions, version metadata, checks and scripts |

## Boundaries

- Shared modules never import Minecraft or loader classes. Only `render-gl` and `render-vulkan` use LWJGL, which the game provides at runtime.
- `menu-sync` and `slot-core` are Java 17 with no dependencies, so a dedicated server loads them without any UI code.
- Each adapter owns its build settings, sources and tests; versions never share source files. A fix is applied to every affected version separately.
- Vanilla containers are the baseline. Special behavior such as virtual resources or custom transactions belongs to the mods that need it.

`verifyCoreBoundary`, part of `check`, enforces the first two rules.

## Threads and frames

```mermaid
flowchart LR
    game["Game<br/>reads the world"] -- game state --> compose["Compose<br/>state, layout and drawing"]
    compose -- posted work --> game
    compose -- recorded frame --> gpu["Renderer<br/>GPU drawing and item icons"]
    gpu --> frame["Minecraft's frame"]
```

Everything runs on Minecraft's client thread: the game, Compose's input handling, composition, layout and drawing, and the renderer. Content uses `gameState` inside a composable to read immutable values immediately, then at its tick interval; it recomposes only when those values change. Posted work runs after Compose has handled the event, before it returns, and refreshes the subscriptions; work posted at other times runs at the next tick. Subscriptions end when they leave the composition or their session closes, keeping their last values for an exit. Each frame is composed and laid out first; the slots, item icons and tooltips its layout asks for are then filled in, and the frame is recorded once and drawn inside Minecraft's own graphics context: OpenGL state is restored afterwards, and Vulkan work uses the game's device and queue.

GPU images that Compose draws, such as item icon pages, belong to the renderer. Pictures recorded by Compose keep references to them, so the renderer frees an image only after those references are gone.

`NativeImageAtlas` in `compose-bridge` schedules the images that item icons and native drawings request, and `NativeImageOwner` releases them, tooltip images included, through the renderer. Drawing the images, measuring tooltips and handling loader events stay in each adapter.

## Packaging

- The mod JAR contains every CompixelUI module and no third-party code.
- Compose and Skiko are packaged as a single runtime bundle (`compixel-runtime`), with Skiko natives for Windows, Linux and macOS on x64 and arm64 (covering both OpenGL and Vulkan). Split-package components are merged inside the bundle, while libraries with clean package boundaries are nested via Jar-in-Jar with their original coordinates and compatibility ranges from [runtime-library-ranges.properties](../../gradle/runtime-library-ranges.properties) so the mod loader can negotiate versions with other mods. AtomicFU and Coroutines Swing are converted to automatic modules while keeping their service declarations, so they link with any Kotlin runtime provider.
- The runtime bundles store these natives xz-compressed, the libraries of each CPU architecture in one stream so that they share what they have in common, and keep the ICU data that Skia embeds in its Linux and macOS libraries only once. Before any Compose code runs, `SkikoNatives` in `platform` unpacks the current platform's library into Skiko's cache in `~/.skiko`, where Skiko loads it. The build restores every library and compares it with Skiko's checksum.
- Libraries that the runtime bundles rename live under `dev.compixel.runtime.relocate`, so that another mod's copy cannot share their package: XZ for Java is `dev.compixel.runtime.relocate.xz`. The build rewrites the mod JAR's references to match.
- Each bundle has its own version, and `bundle.lock` records exactly what that version contains.
- Player files embed the runtime bundle through Jar-in-Jar, with the bundle's entries stored rather than compressed, so that the player file compresses the bundle as a whole. Maven users get it as a dependency.
- The Ore font ships XZ-compressed. At startup each adapter unpacks it into a hidden, required built-in resource pack at the bottom of Minecraft's pack stack, exposing `assets/compixel/font/compixel.ttf` through Minecraft's ordinary resource manager. Packs can replace it and reloads update live typography. `ui-core` shares typed resource decoding, cache leases and reload invalidation for images, fonts and custom types; adapters supply the resource source.
- Kotlin libraries are provided by an external Kotlin runtime mod. At startup, Java entrypoints verify the Kotlin runtime and Compose runtime bundle before any Kotlin code runs; if Kotlin is missing or outdated, mod loading stops with a loader error screen explaining the cause and how to fix it.

## Hooks into the game

Public loader APIs come first. Beyond them, each adapter declares small access transformers: slot coordinates on every version, plus the slot render hook on 1.20.1, and the container size, slot highlight methods, registered native preview factories and GPU backend fields on 26.x. The 26.x adapters also contain one Mixin that sends `GuiRenderer` output to an offscreen target while native drawings, item icons and tooltips are captured. Build checks reject anything not declared.

## Adding a Minecraft version

1. Create `module/minecraft/<loader>-<version>` with its own `build.gradle` and `gradle.properties`, and list it in `gradle/minecraft-targets.properties`.
2. Port the game-facing code from the nearest version. Copy the client suite drivers unchanged and write the version's `SuitePlatform.kt`.
3. Build it, run both client suites on every graphics backend, and test a separately installed mod against the API.
4. Add the version to the tables in the documentation.
