# CompixelUI

CompixelUI is a UI library that mods use to build modern, Minecraft-native screens, inventories and HUDs with Jetpack Compose. It adds no gameplay content on its own — install it when a mod you play requires it.

![A waypoint browser built with CompixelUI in Minecraft: a grid of location previews and a details panel](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/hero-en.png)

## What you get

In mods built with CompixelUI:

- **Cohesive Minecraft-style UI**: panels, buttons, sliders, tabs, data tables, menus, popovers, nested tooltips and floating windows crafted in a crisp, unified pixel aesthetic.
- **Real items & 3D previews**: live `ItemStack` icons with animations, enchantment glint and vanilla tooltips, plus native Minecraft rendering (such as 3D entity previews) right inside mod screens.
- **Inventories that feel vanilla**: clicking, dragging, shift-clicking and hotbar swaps work just like standard containers, while recipe viewers (JEI / REI / EMI) and inventory tweaks keep working.
- **Full text & IME support**: text fields respect your keyboard layout, selection, copy/paste, and native input methods for CJK and other languages.
- **Customizable themes, icons, fonts & sounds**: switch between Dark and Light presets, fine-tune any color in the in-game editor (with a live 4-page preview), or override colors, 50 SVG icons, fonts and UI sounds with resource packs (`F3+T` reloads live).
- **GPU-accelerated rendering**: drawn directly through Minecraft's own graphics API — OpenGL across all versions, plus Vulkan on Minecraft 26.2 and 26.3.

| Ore UI Workspace | Items & Native Tooltips |
| --- | --- |
| ![An Ore UI workspace screen with navigation rail, cards and list](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-ore-en.png) | ![An item catalog grid showing a vanilla Diamond Sword tooltip](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-items-en.png) |
| **Container Screens** | **HUD Overlays** |
| ![A storage chest inventory screen laid out with Compose](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-storage-en.png) | ![An objectives tracker and coordinates HUD over the game view](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-hud-en.png) |

## Installation

Download the CompixelUI file matching your Minecraft version and loader, place it in your `mods` folder, and install a compatible Kotlin runtime mod (such as [Kotlin for Forge](https://www.curseforge.com/minecraft/mc-mods/kotlin-for-forge)).

## Customize colors & sounds

Open CompixelUI's **Config** button from the in-game Mods menu to switch between the built-in **Dark** and **Light** presets, adjust any color with live 4-page previews, or export your edits straight into a ready-to-share resource pack.

| Default (Dark) | Light |
| --- | --- |
| ![CompixelUI controls in the Dark scheme](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/theme-dark-en.png) | ![CompixelUI controls in the Light scheme](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/theme-light-en.png) |

Resource packs can switch defaults or customize individual colors and UI sounds with plain JSON — for example, placing this file at `assets/compixel/compixel/schemes.json` selects the Light preset by default:

```json
{
  "format": 1,
  "default": "light"
}
```

Enable the pack or press **F3+T** to reload in place. See the [Color schemes](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes/colors.md) and [Sound schemes](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes/sounds.md) guides for the full format.

## Troubleshooting

- **Missing Kotlin runtime screen on startup**: install or update a compatible Kotlin runtime mod (such as Kotlin for Forge) for your Minecraft version.
- **Version mismatch prompt**: download the CompixelUI version requested by the dependent mod.
- **Visual glitches or a crash when opening a screen**: add `-Dcompixel.backend=cpu` to your launcher's JVM arguments and retry. This switches UI rendering to a slow software fallback to isolate graphics driver issues — please report the issue either way.

If only one mod's screen is affected, report it to that mod first. Otherwise, open an issue on [GitHub](https://github.com/Frostbite-time/CompixelUI/issues) with your Minecraft/loader version, CompixelUI filename, and `logs/latest.log` or crash report.

## For mod developers

Write screens, container inventories and HUD layers in declarative Kotlin with Jetpack Compose:

```kotlin
import androidx.compose.runtime.getValue
import dev.compixel.host.gameState

class CounterScreen : ComposeScreen(Component.literal("Counter")) {
    private var count = 0

    @Composable
    override fun Content() {
        val clicks by gameState { count }
        OreScreen("Counter") {
            OreText("Clicked $clicks times")
            OreButton("Click me", onClick = { gameThread.post { count++ } })
        }
    }
}
```

CompixelUI also includes real-slot container hosts, declarative shift-click routing and server-authoritative menu synchronization. Start with [Getting started](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/getting-started.md), browse [all documentation](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/README.md), or explore the [source code](https://github.com/Frostbite-time/CompixelUI).

## License

CompixelUI is released under the [MIT License](https://github.com/Frostbite-time/CompixelUI/blob/main/LICENSE). Bundled libraries keep their own licenses; see the [third-party notices](https://github.com/Frostbite-time/CompixelUI/blob/main/THIRD-PARTY-NOTICES.md). Default text uses the bundled **Compixel** font ([Monocraft](https://github.com/IdreesInc/Monocraft) + [GNU Unifont](https://unifoundry.com/unifoundry/), [Compixel-OFL.txt](https://github.com/Frostbite-time/CompixelUI/blob/main/module/ui-ore/src/main/resources/dev/compixel/ui/ore/Compixel-OFL.txt)), and an optional squared modern font **Compixel Modern** ([Chakra Petch](https://github.com/cadsondemak/chakra-petch) + [IBM Plex Sans SC](https://github.com/IBM/plex), [CompixelModern-OFL.txt](https://github.com/Frostbite-time/CompixelUI/blob/main/module/ui-ore/src/main/resources/dev/compixel/ui/ore/CompixelModern-OFL.txt)) is also bundled under the SIL Open Font License 1.1. Built-in vector glyphs include icons derived from [Pixelarticons](https://github.com/halfmage/pixelarticons) under the [MIT License](https://github.com/Frostbite-time/CompixelUI/blob/main/module/ui-ore/src/main/resources/assets/compixel/icons/PIXELARTICONS-MIT.txt).

CompixelUI is not an official Minecraft product and is not associated with Mojang or Microsoft.
