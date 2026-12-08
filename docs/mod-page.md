# CompixelUI

CompixelUI is a library that other mods use to build their screens. It adds nothing to the game on its own: install it when a mod you play requires it.

![A waypoint browser built with CompixelUI in Minecraft: a grid of location previews and a details panel](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/hero-en.png)

## What you get

In mods built with CompixelUI:

- **Screens that fit Minecraft**: buttons, sliders, tabs, menus, tooltips and windows in a crisp pixel style.
- **Real items**: icons with their animations and enchantment glint, and the same tooltips as in your inventory.
- **Inventories that work as usual**: clicking, dragging and shift-clicking behave like vanilla, and recipe viewers and other inventory mods keep working.
- **Proper typing**: text fields follow your keyboard layout and support selection, copy and paste, and input methods for languages such as Chinese and Japanese.
- **Colors you can change**: switch color schemes and change any color in game, or recolor screens with resource packs; Dark and Light schemes are built in.
- **Smooth rendering**: screens are drawn on the GPU through the same graphics API as the game, including Vulkan on Minecraft 26.2 and 26.3.

| Controls | Items and tooltips |
| --- | --- |
| ![A menu opened from a button](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-ore-en.png) | ![An item grid showing a Minecraft tooltip](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-items-en.png) |
| **Inventories** | **HUD overlays** |
| ![A chest laid out with Compose](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-storage-en.png) | ![A quest panel over the game view](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/gallery-hud-en.png) |

## Installation

Download the file for your Minecraft version and put it in your `mods` folder, along with a compatible Kotlin runtime mod such as [Kotlin for Forge](https://www.curseforge.com/minecraft/mc-mods/kotlin-for-forge).

## Change the colors

Each mod's screens have their own color schemes. In the color editor you can switch schemes, change any color including its opacity, and export your colors as a resource pack. Mods choose where to open it; CompixelUI's own schemes open from its Config button in the mod list.

Resource packs can also add or change schemes. For example, a resource pack with this file at `assets/compixel/compixel/schemes.json` makes the built-in Light scheme the default for screens in CompixelUI's own Ore style:

```json
{
  "format": 1,
  "default": "light"
}
```

Enable the pack, or press F3+T to reload if it's already on. The [color scheme guide](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes.md) covers scheme files, per-mod schemes and every color name.

![CompixelUI controls in the Light scheme](https://raw.githubusercontent.com/Frostbite-time/CompixelUI/main/docs/assets/ore-light.png)

## Troubleshooting

**CompixelUI asks for a Kotlin runtime at startup.** Install or update a compatible Kotlin runtime mod (such as Kotlin for Forge) for your Minecraft version.

**A mod asks for a different CompixelUI version.** Download the version it names.

**A screen looks wrong, or the game crashes when one opens.** Add `-Dcompixel.backend=cpu` to the JVM arguments in your launcher and try again. CompixelUI then draws on the CPU instead of the graphics card: slow, but it shows whether the graphics driver is involved. Please report the problem either way.

## Reporting problems

If only one mod's screens are affected, start with that mod's issue tracker. Otherwise, open an issue on [GitHub](https://github.com/Frostbite-time/CompixelUI/issues) with your Minecraft and loader versions, the CompixelUI file you installed, and `logs/latest.log` or the crash report.

## For mod developers

CompixelUI lets you write your mod's screens, inventories and HUDs in Kotlin with Jetpack Compose:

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

It also covers container screens with real slots and menu synchronization between server and client. Start with [Getting started](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/getting-started.md), or browse [all guides](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/README.md) and the [source code](https://github.com/Frostbite-time/CompixelUI).

## License

CompixelUI is released under the [MIT License](https://github.com/Frostbite-time/CompixelUI/blob/main/LICENSE). Bundled libraries keep their own licenses; see the [third-party notices](https://github.com/Frostbite-time/CompixelUI/blob/main/THIRD-PARTY-NOTICES.md). Default text uses the bundled **Compixel** font ([Monocraft](https://github.com/IdreesInc/Monocraft) + [GNU Unifont](https://unifoundry.com/unifont/), [Compixel-OFL.txt](https://github.com/Frostbite-time/CompixelUI/blob/main/module/ui-ore/src/main/resources/dev/compixel/ui/ore/Compixel-OFL.txt)), and an optional squared modern font **Compixel Modern** ([Chakra Petch](https://github.com/cadsondemak/chakra-petch) + [IBM Plex Sans SC](https://github.com/IBM/plex), [CompixelModern-OFL.txt](https://github.com/Frostbite-time/CompixelUI/blob/main/module/ui-ore/src/main/resources/dev/compixel/ui/ore/CompixelModern-OFL.txt)) is also bundled under the SIL Open Font License 1.1.

CompixelUI is not an official Minecraft product and is not associated with Mojang or Microsoft.
