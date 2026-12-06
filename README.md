<div align="center">

<img src="docs/assets/logo/compixel-logo-transparent.svg" width="160" alt="CompixelUI logo">

# CompixelUI

**Build Minecraft mod interfaces with Jetpack Compose.**

English · [简体中文](README.zh-CN.md)

</div>

![A waypoint browser built with CompixelUI in Minecraft: a grid of location previews and a details panel](docs/assets/hero-en.png)

CompixelUI brings Jetpack Compose to Minecraft Java Edition. Write screens, inventories and HUDs as declarative Kotlin, style them with Minecraft-flavored controls, and mix in real item icons and tooltips, all drawn on the GPU inside the game.

| Ore UI controls | Items and tooltips |
| --- | --- |
| ![A menu opened from a button](docs/assets/gallery-ore-en.png) | ![An item grid showing a Minecraft tooltip](docs/assets/gallery-items-en.png) |
| **Container screens** | **HUD layers** |
| ![A chest laid out with Compose](docs/assets/gallery-storage-en.png) | ![A quest panel over the game view](docs/assets/gallery-hud-en.png) |

## Features

- **Ore UI**: buttons, text and number fields, sliders, tabs, menus, nested tooltips, windows, trees and more, in a crisp Minecraft style.
- **Real items**: any `ItemStack` with its animation, enchantment glint and native tooltip, inside ordinary composables.
- **Resource images and fonts**: use Minecraft resource paths as Compose painters and font families, with resource-pack overrides and automatic reloads.
- **Container screens**: arrange real menu slots with Compose. Clicking, dragging, shift-clicking and other mods' hooks keep working.
- **HUD layers**: Compose content over the game view.
- **Menu sync**: server menu state on the client, and typed requests back to the server.
- **OpenGL and Vulkan**: follows the game's renderer, including Vulkan on Minecraft 26.2 and 26.3.

## A first screen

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

[Getting started](docs/en/getting-started.md) takes you from an empty mod to this screen.

## Supported versions

| Minecraft | Loader | Graphics |
| --- | --- | --- |
| 1.20.1 | Forge 47.2.18 or newer | OpenGL |
| 1.21.1 | NeoForge 21.1.1 or newer | OpenGL |
| 26.1.2 | NeoForge 26.1.2.0-beta or newer | OpenGL |
| 26.2 | NeoForge 26.2.0.0-beta or newer | OpenGL, Vulkan |
| 26.3 | NeoForge 26.3.0.0-beta or newer | OpenGL, Vulkan |

## For players

CompixelUI is a library mod. Install it when a mod you play asks for it: download the file for your Minecraft version from [Releases](https://github.com/Frostbite-time/CompixelUI/releases), alongside a compatible Kotlin runtime mod such as [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge).

## Documentation

- [Getting started](docs/en/getting-started.md): add the dependency and open a screen
- [Ore UI](docs/en/ore-ui.md) · [Color schemes](docs/en/themes.md) · [Items and tooltips](docs/en/items.md) · [Images and fonts](docs/en/resources.md) · [Container screens](docs/en/inventory.md) · [Screen transitions](docs/en/transitions.md) · [HUD layers](docs/en/hud.md) · [Menu synchronization](docs/en/menu-sync.md)
- [Compatibility](docs/en/compatibility.md) · [Contributing](docs/en/contributing.md) · [Architecture](docs/en/architecture.md)

## License

CompixelUI is released under the [MIT License](LICENSE). Bundled libraries keep their own licenses; see [third-party notices](THIRD-PARTY-NOTICES.md). Text uses the bundled Compixel font, which combines [Monocraft](https://github.com/IdreesInc/Monocraft) by Idrees Hassan with [GNU Unifont](https://unifoundry.com/unifont/), under the [SIL Open Font License 1.1](module/ui-ore/src/main/resources/dev/compixel/ui/ore/Compixel-OFL.txt).

CompixelUI is not an official Minecraft product and is not associated with Mojang or Microsoft.
