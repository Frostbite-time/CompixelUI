<div align="center">

<img src="docs/assets/logo/compixel-logo-transparent.svg" width="160" alt="CompixelUI logo">

# CompixelUI

[![CurseForge downloads](https://img.shields.io/curseforge/dt/1715758?style=flat-square&logo=curseforge&logoColor=white&label=CurseForge&color=F16436)](https://www.curseforge.com/minecraft/mc-mods/compixel)
[![GitHub release](https://img.shields.io/github/v/release/Frostbite-time/CompixelUI?style=flat-square&logo=github&label=Release&color=3368A6)](https://github.com/Frostbite-time/CompixelUI/releases)
[![Maven version](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fmaven.wintercogs.com%2Freleases%2Fdev%2Fcompixel%2Fcompixel-neoforge-1.21.1%2Fmaven-metadata.xml&style=flat-square&logo=apachemaven&logoColor=white&label=Maven&color=5C62A8)](https://maven.wintercogs.com/#/releases/dev/compixel)

**Build Minecraft mod UIs with Jetpack Compose.**

English · [简体中文](README.zh-CN.md)

</div>

![A waypoint browser built with CompixelUI in Minecraft: a grid of location previews and a details panel](docs/assets/hero-en.png)

CompixelUI brings Jetpack Compose to Minecraft: Java Edition. Write screens, container screens and HUDs in declarative Kotlin.

| Ore UI Workspace | Items & Native Tooltips |
| --- | --- |
| ![An Ore UI workspace screen with navigation rail, cards and list](docs/assets/gallery-ore-en.png) | ![An item catalog grid showing a vanilla enchanted Diamond Sword tooltip](docs/assets/gallery-items-en.png) |
| **Container Screens** | **HUD Layers** |
| ![A storage chest container screen laid out with Compose](docs/assets/gallery-storage-en.png) | ![An objectives tracker and coordinates HUD layer over the game view](docs/assets/gallery-hud-en.png) |

## Features

- **Ore UI component library**: a full set of controls inspired by Minecraft: Bedrock Edition's Ore UI — shells, buttons, text and numeric inputs, sliders, tabs, data tables and pagination, code snippets, menus, popovers, nested tooltips, floating windows and tree views.
- **Themes, sounds & live editor**: built-in Dark and Light color schemes, an in-game color editor with a live 4-page preview, and resource-pack color and sound schemes that reload in place with `F3+T`.
- **Vector icons and pixel font** — Resource packs can replace all 50 pixel-aligned SVG icons (`OreGlyph` / `OreIcon`) and the bundled **Compixel** pixel font.
- **Real items, native drawing & containers**: embed any `ItemStack` (with animations, enchantment glint and vanilla tooltips) or custom native rendering (such as 3D entity previews) directly in Compose; lay out real menu slots with `OreSlotGroup` while clicks, drags, shift-clicks and recipe viewer hooks keep working.
- **HUD layers & menu sync**: draw Compose overlays over the game view, backed by batched, chunked server-authoritative menu synchronization and typed client actions.
- **OpenGL & Vulkan support**: follows the game's active graphics backend (with Vulkan supported on 26.2, 26.3 and 26.4).

## First screen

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

| Minecraft | Loader | Graphics backend |
| --- | --- | --- |
| 1.20.1 | Forge 47.2.18 and newer | OpenGL |
| 1.21.1 | NeoForge 21.1.1 and newer | OpenGL |
| 26.1.2 | NeoForge 26.1.2.0-beta and newer | OpenGL |
| 26.2 | NeoForge 26.2.0.6-beta and newer | OpenGL, Vulkan |
| 26.3 | NeoForge 26.3.0.0-beta and newer | OpenGL, Vulkan |
| 26.4 / 26.4.1 | NeoForge 26.4.0.16-beta and newer | OpenGL, Vulkan |

## For players

CompixelUI is a library mod — install it when a mod you play requires it. Download the file matching your Minecraft version from [Releases](https://github.com/Frostbite-time/CompixelUI/releases), along with a compatible Kotlin runtime mod (such as [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge)).

## Documentation

- [Getting started](docs/en/getting-started.md): add dependencies and open your first screen
- [Ore UI](docs/en/ore-ui.md) · [Color schemes](docs/en/themes/colors.md) · [Sound schemes](docs/en/themes/sounds.md)
- [Items and native drawing](docs/en/items.md) · [Images, icons and fonts](docs/en/resources.md) · [Container screens](docs/en/inventory.md) · [Custom overlays](docs/en/overlays.md) · [Screen transitions](docs/en/transitions.md) · [HUD layers](docs/en/hud.md) · [Menu synchronization](docs/en/menu-sync.md)
- [FAQ](docs/en/faq.md) · [Compatibility](docs/en/compatibility.md) · [Contributing](docs/en/contributing.md) · [Architecture](docs/en/architecture.md)

## License

CompixelUI is released under the [MIT License](LICENSE). Bundled libraries keep their own licenses; see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). Default text uses the bundled **Compixel** pixel font ([Monocraft](https://github.com/IdreesInc/Monocraft) + [GNU Unifont](https://unifoundry.com/unifoundry/), [OFL 1.1](licenses/assets/compixel-font/LICENSE.txt)). Built-in vector glyphs include icons derived from [Pixelarticons](https://github.com/halfmage/pixelarticons) under the [MIT License](licenses/assets/pixelarticons/LICENSE.txt).

CompixelUI is not an official Minecraft product and is not associated with Mojang or Microsoft.
