# Architecture

[简体中文](../zh-CN/architecture.md) · [All guides](../README.md)

CompixelUI decouples its Minecraft-independent UI engine from thin per-version Minecraft adapters. One shared core supports six Minecraft targets spanning Java 17 through Java 25 and OpenGL through Vulkan.

## Module layers & dependencies

```mermaid
flowchart TB
    adapter["Minecraft adapters<br/>forge-1.20.1 · neoforge-1.21.1 · 26.1.2 · 26.2 · 26.3 · 26.4"]
    subgraph shared["Shared modules (zero Minecraft / loader imports)"]
        host --> bridge[compose-bridge]
        bridge --> platform
        bridge --> render
        gl[render-gl] --> render
        vk[render-vulkan] --> render
        core[ui-core] --> platform
        host --> core
        ore[ui-ore] --> core
        sync["menu-sync · slot-core (pure Java)"]
    end
    adapter --> host
    adapter --> ore
    adapter --> gl
    adapter -.->|26.2, 26.3, 26.4| vk
    adapter --> sync
```

| Module | Responsibility |
| --- | --- |
| `platform` | Host-agnostic contracts (viewport, input, clipboard, audio, resource source) and pure-Java Kotlin/Compose startup checks |
| `render` | `FrameRenderer`, `RecordedFrame`, GPU image lifecycle retirement and frame profiling |
| `render-gl`, `render-vulkan` | OpenGL and Vulkan + Skia GPU backends (the only shared modules permitted to depend on LWJGL) |
| `compose-bridge` | Runs Compose scenes on the host UI thread and schedules native image atlases (`NativeImageAtlas`) and drawings |
| `ui-core` | `UiDesign`, color/sound schemas and layering, ref-counted resource loading (`UiResources`), `LocalOverlayVisibility` and `CtrlOrCmd` |
| `ui-ore` | Ore UI component library, Dark/Light & sound presets, 50 SVG icons, the XZ-compressed Compixel pixel font, metrics and color editor |
| `host` | `UiLayer`, `UiSession`, `gameState` / `gameThread` bridge, `ScreenTransition`, IME state and local color persistence |
| `menu-sync` | Pure-Java server-authoritative menu sync (`SyncSchema`, `SyncMap`, `MenuAction`, rate limiting and chunked reassembly) |
| `slot-core` | Pure-Java `SlotBehavior` gesture rules, declarative `SlotTransferRoutes` and `SlotAmountFormatter` count formatting |
| `module/minecraft/<loader>-<version>` | Target screen/container/HUD hosts, native item/tooltip capture, resource-pack bridging and networking |
| `module/runtime` | Standalone runtime bundle `compixel-runtime` (Compose, 6-platform Skiko natives and negotiable nested dependencies) |
| `module/demo`, `desktop`, `testing` | 30-page component gallery, Swing desktop host, shared test and benchmark fixtures |

### Automated boundary checks

`verifyCoreBoundary` scans both sources and dependency graphs during every `check` to enforce three hard rules:

1. Shared modules never import Minecraft, Forge, NeoForge, Fabric, Mojang or Mixin classes.
2. `org.lwjgl` is strictly restricted to `render-gl` and `render-vulkan`.
3. Pure-Java modules `menu-sync` and `slot-core` carry zero Compose, Skiko, AWT or Swing dependencies so dedicated servers stay lean.

## Single-thread model & frame pipeline

```mermaid
flowchart LR
    game["Game thread<br/>world & menu state"] -- gameState --> compose["Compose<br/>composition, layout & record"]
    compose -- gameThread.post --> game
    compose -- RecordedFrame --> gpu["Renderer<br/>GPU compositing & off-screen natives"]
    gpu --> frame["Minecraft frame"]
```

Everything — game logic, input dispatch, Compose composition/layout, Skia rendering and GPU image retirement — runs sequentially on Minecraft's client render thread, eliminating multi-threaded OpenGL/Vulkan context hazards:

1. **Host sync**: checks viewport/DPI changes, window focus, color/sound schemes and resource-reload epoch.
2. **Compose & layout**: advances `FrameClock` (held steady until the first presented frame so initial setup never eats entrance animations), drives `UiSession` layout and updates container slot state.
3. **Native image preparation**: draws visible item atlas pages, tooltips and `NativeDrawing`s off-screen on the game thread within per-frame budgets; GPU backends share textures directly and idle frames reuse caches.
4. **Record & present**: re-records and rasterizes a `RecordedFrame` only when content changes, then composites into Minecraft's active graphics context (OpenGL restores vanilla state; Vulkan reuses the game's device and queues). Container screens sync slot coordinates before native background and slot hooks run.
5. **Post-frame flush**: updates IME cursor rects (26.x), plays deduplicated sounds, drains `gameThread.post` work and executes deferred close/URI actions.

`ComposeScreen`, `ComposeMenuScreen` and `ComposeInventoryScreen` prepare their frame in `ScreenEvent.Render.Pre` to keep screen animations out of cached native images. They present the main UI in normal draw order. Standard Compose `Popup` and `Dialog` content shares an on-demand overlay texture submitted at `LOWEST` priority in `ScreenEvent.Render.Post`. Direct screen draw calls prepare the main UI on demand. Overlay presentation requires the post event.

All hosts use `PlatformLayersComposeScene` with a shared frame clock for the main scene and its overlays. Screens cache the two outputs independently and size the overlay texture in steps around the union of popup bounds plus shadow padding. Dialog scrims darken only the UI pixels underneath. HUDs and desktop previews record all scenes together and present them in their own draw callbacks.

Recorded Compose frames retain references to off-screen GPU images, and the renderer waits until all references clear before releasing underlying textures.

## Packaging & built-in resources

- **Adapter mod JAR**: contains CompixelUI's own code only; player release JARs embed `compixel-runtime` stored uncompressed via Jar-in-Jar (for unified outer ZIP compression), while Maven consumers pull it as a regular dependency.
- **`compixel-runtime`**:
  - Excludes Kotlin (provided by an external Kotlin runtime mod) and LWJGL (reuses Minecraft's own).
  - Deduplicates shared ICU data and XZ-compresses Skiko natives for Windows, Linux and macOS (`x64` + `arm64`); `SkikoNatives` extracts and hash-verifies only the active platform's native library before Compose starts.
  - Nests independent helper libraries with compatibility ranges from [runtime-library-ranges.properties](../../gradle/runtime-library-ranges.properties) via Jar-in-Jar so mod loaders can negotiate versions; internal-only dependencies (such as `xz`) are relocated under `dev.compixel.runtime.relocate.*`.
  - Locks exact contents via `module/runtime/bundle.lock` and checks runtime version parity at startup.
- **Built-in font and SVG icons** — At startup, the adapter decompresses the Compixel pixel font (`compixel.ttf`) and writes it alongside 50 SVG icons in a hidden, required resource pack. This pack sits at the bottom of the stack so other packs can override its files. Press **F3+T** to reload them in place.

## Access Transformers & Mixin constraints

`verifyMinecraftArtifacts` locks the exact AT and Mixin allowlist per adapter:

- **Forge 1.20.1 / NeoForge 1.21.1**: **zero Mixins**; ATs expose only slot coordinates (and the 1.20.1 protected slot render method).
- **NeoForge 26.1.2 / 26.2 / 26.3**: a single minimal client Mixin (`GuiRendererMixin`) redirects `GuiRenderer` to off-screen `RenderTarget`s during native captures; ATs expose only slot coordinates, container bounds, slot highlight hooks, picture-in-picture registries and the Vulkan backend probe field.
- **NeoForge 26.4** keeps the same offscreen Mixin. Slot widgets suppress vanilla highlights, replacing the two highlight ATs. The new ATs expose quick craft state for drag previews. OpenGL texture IDs come from the public `FrameBufferAttachment` interface.

## Adding a new Minecraft version

1. Create a new adapter directory under `module/minecraft/` from the closest existing version, configure `build.gradle` and `gradle.properties`, and register it in `gradle/minecraft-targets.properties`.
2. Port loader and rendering glue while keeping the AT/Mixin allowlist minimal, copy the client test driver verbatim, and implement `SuitePlatform.kt`.
3. Run `checkCore`, `verifySuiteParity`, adapter builds, and `runAcceptance` / `runBenchmark` across supported graphics backends.
4. Add the new version to the compatibility tables in the documentation.
