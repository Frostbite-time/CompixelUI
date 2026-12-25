# CompixelUI

CompixelUI is a UI library that mods use to build modern, Minecraft-native screens, container inventories and HUD layers with Jetpack Compose. It adds no gameplay content on its own — install it when a mod you play requires it.

![A waypoint browser built with CompixelUI in Minecraft: a grid of location previews and a details panel](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/hero-en.png)

## What you get

In mods built with CompixelUI:

- **Cohesive Minecraft-style UI**: panels, buttons, text and numeric inputs, sliders, tabs, data tables, trees, menus, popovers, nested tooltips and draggable floating windows in a crisp, unified pixel aesthetic.
- **Real items & 3D native rendering**: live `ItemStack` icons with animations, enchantment glint and vanilla tooltips, plus native Minecraft rendering (such as live 3D entity previews) directly inside mod screens.
- **Vanilla-feel inventories & overlays**: clicking, dragging, shift-clicking and hotbar swaps work just like standard containers; recipe viewers (JEI / REI / EMI) and inventory mods keep working, and Compose popups, tooltips and dialogs composite cleanly above third-party screen overlays.
- **Full text, IME & cursor support**: text fields respect your keyboard layout, selection, copy/paste and native input methods for CJK and other languages — with inline IME composition and dynamic native pointer cursors on Minecraft 26.x.
- **Customizable themes, icons, fonts & sounds**: switch between built-in Dark and Light presets, fine-tune any color in the in-game editor (with a live 4-page preview and one-click resource pack export), or override colors, UI sounds (including `.ogg`/`.wav` files and a built-in `silent` preset), 50 SVG vector icons and the bundled pixel font via resource packs (`F3+T` reloads live).
- **GPU-accelerated rendering**: drawn directly through Minecraft's active graphics backend — OpenGL across all versions, plus Vulkan on Minecraft 26.2, 26.3 and 26.4 — with native libraries bundled for Windows, Linux and macOS (`x64` and `arm64`).

| Ore UI Workspace | Items & Native Tooltips |
| --- | --- |
| ![An Ore UI workspace screen with navigation rail, breadcrumb bar, cards and status list](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-ore-en.png) | ![An item catalog grid showing a vanilla enchanted Diamond Sword tooltip](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-items-en.png) |
| **Container Screens** | **HUD Layers** |
| ![A storage container screen with capacity bar, lock switch and vanilla Enchanted Book tooltip](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-storage-en.png) | ![An objectives tracker and coordinates HUD layer over the game view](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-hud-en.png) |
| **3D Native Drawing** | **Floating Windows** |
| ![A character and gear inspector rendering a live 3D armored player entity beside equipment slots and stat bars](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/native-drawing-en.png) | ![A monitor screen with a draggable and resizable floating Node Inspector window](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/ore-window-en.png) |

## Installation & supported versions

1. Download the CompixelUI file matching your Minecraft version and loader and place it in your `mods` folder.
2. Install a compatible Kotlin runtime mod providing **Kotlin `>= 2.2.21`**, `kotlinx-coroutines-core` and `kotlinx-serialization-core` (such as [Kotlin for Forge](https://www.curseforge.com/minecraft/mc-mods/kotlin-for-forge)). CompixelUI does not bundle Kotlin.

CompixelUI is also safe to install on dedicated servers when required by a mod — server execution never loads client graphics or Compose classes.

| Minecraft | Loader | Minimum loader version | Java | Graphics backend |
| --- | --- | --- | :---: | --- |
| 1.20.1 | Forge | `47.2.18` | 17 | OpenGL |
| 1.21.1 | NeoForge | `21.1.1` | 21 | OpenGL |
| 26.1.2 | NeoForge | `26.1.2.0-beta` | 25 | OpenGL |
| 26.2 | NeoForge | `26.2.0.6-beta` | 25 | OpenGL, Vulkan |
| 26.3 | NeoForge | `26.3.0.0-beta` | 25 | OpenGL, Vulkan |
| 26.4 / 26.4.1 | NeoForge | `26.4.0.16-beta` | 25 | OpenGL, Vulkan |

## Customize colors, sounds, icons & fonts

Open **Mods → CompixelUI → Config** in-game to switch between the built-in **Dark** and **Light** presets, adjust any color with a live 4-page control preview, reset individual colors or all edits, or export your changes directly as a ready-to-share resource pack.

| Color Editor (Dark) | Color Editor (Light) |
| --- | --- |
| ![CompixelUI in-game color editor in the Dark preset with live control preview](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/color-editor-dark-en.png) | ![CompixelUI in-game color editor in the Light preset with live control preview](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/color-editor-light-en.png) |

Resource packs can switch defaults or override colors, UI sounds, SVG icons and the pixel font with plain files — for example, placing this file at `assets/compixel/compixel/schemes.json` selects the Light preset by default:

```json
{
  "format": 1,
  "default": "light"
}
```

Enable the pack or press **F3+T** to reload live without closing screens. See the [Color schemes](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes/colors.md), [Sound schemes](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes/sounds.md) and [Images, icons and fonts](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/resources.md) guides for the full formats.

## Troubleshooting

- **Missing or outdated Kotlin runtime screen on startup**: install or update a compatible Kotlin runtime mod (providing Kotlin `>= 2.2.21`) for your Minecraft version.
- **Version mismatch prompt**: download the CompixelUI version requested by the dependent mod.
- **Visual glitches or a crash when opening a screen**: add `-Dcompixel.backend=cpu` to your launcher's JVM arguments and retry. Software rendering is slow, so use it to isolate graphics driver issues and please report what you see.
- **Flickering exit animation (Gnetum) or CJK IME blocked (IMBlocker)**: see the ready-to-use config snippets in the [FAQ](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/faq.md).

If only one mod's screen is affected, report it to that mod first. Otherwise, open an issue on [GitHub](https://github.com/Frostbite-time/CompixelUI/issues) with your Minecraft/loader version, CompixelUI filename, and `logs/latest.log` or crash report.

## For mod developers

Write screens, container inventories and HUD layers in declarative Kotlin with Jetpack Compose (`Compose Multiplatform 1.13.0` + `Skiko 0.156.1`):

```kotlin
import androidx.compose.runtime.getValue
import dev.compixel.host.gameState

class CounterScreen : ComposeScreen(Component.literal("Counter")) {
    private var count = 0

    @Composable
    override fun Content() {
        val clicks by gameState { count }
        OreScreen("Counter", onClose = ::requestClose) {
            OreText("Clicked $clicks times")
            OreButton("Click me", onClick = { gameThread.post { count++ } })
        }
    }
}
```

CompixelUI also provides real-slot container hosts (`ComposeInventoryScreen`), declarative shift-click routing (`SlotTransferRoutes`), server-authoritative menu synchronization, standard Compose `Popup`/`Dialog` overlay compositing above JEI/REI/EMI, an in-game **F8** component showcase (`:development` classifier), and JVM HotSwap live reload during development.

Start with [Getting started](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/getting-started.md), explore the [Ore UI guide](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/ore-ui.md) and [Compatibility matrix](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/compatibility.md), read the [latest changelog](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/CHANGELOG.md), browse [all documentation](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/README.md), or view the [source code](https://github.com/Frostbite-time/CompixelUI).

## License

CompixelUI is released under the [MIT License](https://github.com/Frostbite-time/CompixelUI/blob/main/LICENSE). Bundled libraries keep their own licenses; see the [third-party notices](https://github.com/Frostbite-time/CompixelUI/blob/main/THIRD-PARTY-NOTICES.md). Default text uses the bundled **Compixel** pixel font ([Monocraft](https://github.com/IdreesInc/Monocraft) + [GNU Unifont](https://unifoundry.com/unifoundry/), [OFL 1.1](https://github.com/Frostbite-time/CompixelUI/blob/main/licenses/assets/compixel-font/LICENSE.txt)). Built-in vector glyphs include icons derived from [Pixelarticons](https://github.com/halfmage/pixelarticons) under the [MIT License](https://github.com/Frostbite-time/CompixelUI/blob/main/licenses/assets/pixelarticons/LICENSE.txt).

CompixelUI is not an official Minecraft product and is not associated with Mojang or Microsoft.
