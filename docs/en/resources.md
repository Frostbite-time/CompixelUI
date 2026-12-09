# Images, icons and fonts

[简体中文](../zh-CN/resources.md) · [All guides](../README.md)

Load bitmaps, monochrome SVG vector icons and TTF/OTF fonts directly from Minecraft resource paths inside Compose. Assets resolve through the active resource-pack stack, share caches across screens and HUDs, and reload in place on **F3+T** without losing text input or scroll position.

> Import these composables from `dev.compixel.forge.resources` (accepts `String` and native resource IDs), or from `dev.compixel.ui.resources` in Minecraft-independent shared modules (accepts namespaced `String` paths). Omitting the namespace defaults to `minecraft:`.

## Bitmaps: `painterResource`

Place an image at `assets/examplemod/textures/gui/logo.png` and load it by full path (including extension, excluding `assets/`) as a standard Compose `Painter`:

```kotlin
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.FilterQuality
import dev.compixel.forge.resources.painterResource

@Composable
fun Logo() {
    Image(
        painter = painterResource("examplemod:textures/gui/logo.png"),
        contentDescription = "Logo",
        modifier = Modifier.size(32.dp),
    )

    // Pass FilterQuality explicitly for smooth high-res artwork (defaults to None for crisp pixels)
    Image(
        painter = painterResource("examplemod:textures/gui/banner.png", filterQuality = FilterQuality.Low),
        contentDescription = "Banner",
    )
}
```

Native resource identifiers are accepted alongside strings:

| Minecraft | Native resource ID |
| --- | --- |
| 1.20.1 | `ResourceLocation("examplemod", "textures/gui/logo.png")` |
| 1.21.1 | `ResourceLocation.fromNamespaceAndPath("examplemod", "textures/gui/logo.png")` |
| 26.x | `Identifier.fromNamespaceAndPath("examplemod", "textures/gui/logo.png")` |

Missing or unreadable images display a magenta/black checkerboard placeholder, log a warning, and recover automatically once a reload supplies a valid file.

## SVG vector icons: `OreIcon` & `vectorIconResource`

![Gallery of the 50 built-in pixel-aligned SVG vector icons](../assets/icons-gallery-en.png)

### Using built-in icons & custom SVGs

`OreGlyph` provides 50 built-in SVG icons covering navigation, actions, controls, status, security and files. You can also pass any monochrome SVG resource path from your mod (e.g. `assets/examplemod/icons/16/wrench.svg`):

```kotlin
import dev.compixel.forge.resources.vectorIconResource
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon

// Built-in icon (inherits foreground color, drop shadow and slot size automatically)
OreIcon(OreGlyph.Save)
OreIcon(OreGlyph.Gear, modifier = Modifier.size(16.dp), color = OreTheme.colors[OreColors.indicator])
OreIcon(OreGlyph.Star, shadowColor = Color.Transparent) // Disable drop shadow when needed

// Mod-provided monochrome SVG path
OreIcon("examplemod:icons/16/wrench.svg")

// Or load as a VectorIcon directly
val wrench = vectorIconResource("examplemod:icons/16/wrench.svg")
```

For quick inline 16×16 pixel sprites in code, pair `OrePixelArt` with `OreIcon(art)`.

### Overriding built-in icons via resource packs

All 50 built-in icons load through the resource-pack stack at `assets/compixel/icons/16/<iconId>.svg`. Drop a replacement SVG at the matching path and press **F3+T** to override any icon:

- **Navigation (12)**: `arrow-up`, `arrow-right`, `arrow-down`, `arrow-left`, `chevron-up`, `chevron-right`, `chevron-down`, `chevron-left`, `menu`, `overflow-horizontal`, `overflow-vertical`, `home`
- **Actions (11)**: `add`, `subtract`, `close`, `checkmark`, `search`, `edit`, `delete`, `copy`, `undo`, `redo`, `renew`
- **Controls & window (9)**: `settings`, `settings-adjust`, `filter`, `sort`, `play`, `pause`, `stop`, `maximize`, `minimize`
- **Status & feedback (5)**: `checkmark-outline`, `information`, `error`, `warning`, `help`
- **Toggles & security (7)**: `locked`, `unlocked`, `view`, `view-off`, `pin`, `bookmark`, `star`
- **Files & data (6)**: `folder`, `document`, `save`, `download`, `upload`, `link`

## Dual built-in fonts & custom fonts

### Switching & overriding built-in fonts

Ore ships two independent fonts that resource packs can replace individually with any valid TTF or OTF file:

| Font style | Resource path | Character |
| --- | --- | --- |
| `OreFontStyle.Pixel` (default) | `assets/compixel/font/compixel.ttf` | Pixel font matching Minecraft's aesthetic |
| `OreFontStyle.Modern` | `assets/compixel/font/compixel_modern.ttf` | Squared modern sans-serif for dense tables and longer prose |

| Pixel (`OreFontStyle.Pixel`) | Modern (`OreFontStyle.Modern`) |
| :---: | :---: |
| ![Compixel pixel font in Minecraft](../assets/font-pixel-en.png) | ![Compixel Modern font in Minecraft](../assets/font-modern-en.png) |

Switch styles for a subtree or a single text run in code:

```kotlin
// Switch default font style for a subtree
OreTheme(fontStyle = OreFontStyle.Modern) {
    OreText("Modern typography in this section")
}

// Pick a font family for a single label
OreText("Modern body", fontFamily = OreTheme.fonts.modern)
```

> These are standalone UI font files and do not read Minecraft's bitmap `font/*.json` providers; to override Ore's fonts, replace the `.ttf` paths above directly.

### Loading custom fonts: `fontResource`

```kotlin
import dev.compixel.forge.resources.fontResource

val mono = fontResource("examplemod:font/terminal.ttf", fallback = OreTheme.fonts.pixel)
OreText("SYS-OK 0x4F2A", fontFamily = mono)
```

`fontResource` returns a standard Compose `FontFamily` and falls back to `fallback` (default `FontFamily.Default`) if the file is missing or invalid.

## Extending with custom resource types

To bring your own text or binary assets into the same shared cache and `F3+T` live reload lifecycle, define a stable `ResourceType<T>` singleton and load it through `LocalResources.current`:

```kotlin
import dev.compixel.ui.resources.LocalResources
import dev.compixel.ui.resources.ResourceType

private object Utf8TextResource : ResourceType<String> {
    override fun decode(path: String, bytes: ByteArray): String = bytes.toString(Charsets.UTF_8)
}

@Composable
fun textResource(path: String): String? =
    LocalResources.current?.load(path, Utf8TextResource)?.getOrNull()
```
