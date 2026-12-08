# Color schemes

[简体中文](../zh-CN/themes.md) · [All guides](../README.md)

CompixelUI screens take their colors from color schemes. Players switch schemes and change any color in game, and resource packs and modpacks add or change schemes with JSON files.

Each mod owns its colors: all screens of one mod share one list of schemes. Screens in plain Ore style use CompixelUI's own list, under the namespace `compixel`. See [For mod developers](#for-mod-developers).

## Built-in schemes

Ore comes with two built-in schemes:

| Scheme | Look |
| --- | --- |
| Default (Dark) | Cool charcoal-indigo stone panels (`#2D2F3C`), deep borderless carved wells (`#242631`), subdued slate secondary keycaps, and Certus Blue primary CTA |
| Light | Authentic Minecraft `#C6C6C6` panels, `#B0B0B0` recessed wells, `#8B8B8B` item slots, emerald primary CTA, and clean neutral selected rows |

![Ore controls in the Light scheme](../assets/ore-light.png)

A mod that styles its screens with Ore under its own name offers these two next to its own schemes.

## Change colors in game

Each mod decides where its screens open the color editor, for example from a palette button in a title bar. CompixelUI's own schemes open from its **Config** button in the mod list. The editor shows a preview of the mod's screens beside its colors:

1. Choose a scheme at the top.
2. Choose a color in the list and change it with the picker.
3. **Restore** gives the selected color back its scheme's color, and **Restore all** every color you changed in the scheme.

Colors that follow others, such as a button's hover shade, are listed under **Shades that follow other colors** and change with the colors they follow. Once you change one, it keeps your color until you restore it.

Your choices are saved in `config/compixel-colors.json` and apply on top of every resource pack.

### Export for a resource pack or modpack

**Export** writes your colors as a resource pack folder in `resourcepacks`, named after the name you enter:

| Option | The pack |
| --- | --- |
| Replace *scheme* | Changes that scheme to your colors. |
| Save as a new scheme | Adds a scheme with this name, starting from the current scheme, with your colors. |
| Make it the default | Also makes the exported scheme the one used until a player chooses another. |

Enable the pack to use it, or share it and include it in a modpack.

## Write a scheme file

A scheme is a JSON file in a resource pack at `assets/<namespace>/compixel/schemes/<name>.json`, where the namespace is the mod's ID. Names are lower case, and a `/` in a name becomes a subfolder.

```text
your-resource-pack/
├── pack.mcmeta
└── assets/
    └── compixel/
        └── compixel/
            └── schemes/
                └── ocean.json
```

This file adds an Ocean scheme to CompixelUI's screens, starting from the default scheme:

```json
{
  "format": 1,
  "name": "Ocean",
  "extends": "default",
  "colors": {
    "panel": "#1F2A38",
    "raised": "#2A3A4E",
    "primary": "#2F7FB8"
  }
}
```

| Field | Required | Value | What it does |
| --- | --- | --- | --- |
| `format` | Yes | `1` | The version of this file format. |
| `name` | No | A name, or a translation key from a language file | What the editor calls the scheme; without it, the file name. |
| `extends` | No | Another scheme of the same mod, such as `"default"` | Starts from that scheme's colors. |
| `colors` | No | Colors by name | Sets these colors. |

Colors are written `"#RRGGBB"`, or `"#RRGGBBAA"` with an opacity from `00` (transparent) to `FF` (opaque). Write only the colors you change.

To change an existing scheme, put a file of the same name in your pack, such as `assets/compixel/compixel/schemes/light.json` for the built-in Light scheme.

### Colors that follow others

Some colors follow others through a rule: when a file changes `primary`, the hover, pressed and edge shades of primary buttons and the text on them follow. A file can also set such a color; it follows again once a higher pack or the player changes a color it follows. [Ore color names](#ore-color-names) lists what each one follows.

## Choose the default and the order

`assets/<namespace>/compixel/schemes.json` chooses the scheme a mod uses until the player picks one, and the order of the editor's list:

```json
{
  "format": 1,
  "default": "ocean",
  "order": ["ocean", "default", "light"]
}
```

| Field | Required | Value | What it does |
| --- | --- | --- | --- |
| `format` | Yes | `1` | The version of this file format. |
| `default` | No | A scheme of the mod | The scheme used until the player chooses one. |
| `order` | No | A list of schemes | Lists these first in the editor; the mod's default, its built-in schemes and the other files follow. |

## How packs stack

The colors of a scheme are built up in this order:

1. The mod's own colors.
2. The scheme it `extends`, if any, built up the same way.
3. The scheme's own colors, for a built-in scheme.
4. Each pack's file of the scheme, from the mod's bundled copy to the highest-priority pack.
5. The player's changes from the color editor.

Each file changes only the colors it contains. `name`, `extends` and each field of `schemes.json` come from the highest-priority pack that sets them.

## Ore color names

| Name | Where it appears |
| --- | --- |
| `backdrop` | The dimming layer over the game behind a screen |
| `scrim` | The dimming layer behind dialogs |
| `canvas` | Deep recessed wells, canvases, and rails |
| `field` | Text field and input background |
| `panel` | Main panels and window surfaces |
| `raised` | Cards, toolbars, and elevated surfaces |
| `hovered` | Hovered controls and surfaces |
| `pressed` | Pressed surfaces |
| `border` | 1 dp hairline structural borders and dividers |
| `frameEdge` | Outer 1 dp casing of shells, buttons, and inputs |
| `panelRim` | Soft 1 dp inner rim of outer panel shells |
| `panelLedge` | Tactile bottom ledge beneath outer panel shells and raised cards |
| `highlight` | 90° top-down catch highlight on shells and raised surfaces |
| `shadow` | Top inner cast shadow on recessed wells and dark etched seams |
| `wellLight` | Subtle bottom catch-light beneath recessed wells |
| `disabledEdge` | Border of disabled controls |
| `focus` | Focus ring for flat controls, inputs, and lists |
| `buttonFocus` | Outer focus ring for 3D tactile keycap buttons |
| `rowZebra` | Subtle alternating zebra tint for list, tree, and menu rows |
| `rowHover` | Hover highlight for borderless list, tree, and sidebar rows |
| `rowSelected` | Calm selected fill for list, tree, menu, chip, and sidebar rows |
| `text` | Body text and typed text |
| `mutedText` | Secondary text, labels, and placeholders |
| `disabledText` | Text on disabled controls |
| `link` | Text navigation links (`OreLink`) and breadcrumb overflow triggers |
| `primary` | Primary call-to-action buttons, active switches, sliders, and segmented choices |
| `indicator` | High-contrast active indicator bars, tabs, tree/list selection ticks, and active outlines |
| `secondary` | Subdued tactile secondary button keycaps |
| `info` | Informational banners, badges, and status progress |
| `success` | Positive completion banners, badges, copy feedback, and finished inline loading |
| `danger` | Danger buttons, menu items, and error states |
| `warning` | Warning actions, badges, and callouts |
| `inlineBg` / `inlineHover` / `inlineEdge` / `inlineBorder` / `inlineRim` | Quiet tonal inline list-row action button states |
| `slot` | Item slot well background |
| `slotGrid` | 2 dp (`1 dp + 1 dp`) gridline divider inside `OreSlotGroup` |
| `slotEdge` | Slot bay top cast shadow |
| `slotRim` | Slot bay bottom catch-light |
| `slotAmount` | Amounts on item slots |
| `slotAmountShadow` | One-pixel shadow under slot amounts |
| `scrollTrack` | Borderless recessed scrollbar channel |
| `scrollThumb` | Scrollbar thumb |
| `switchTrack` / `switchOffGlyph` | Off-state switch track fill and pixel `O` icon |
| `thumbOn` | Switch and slider thumb face |

These follow other colors until a file or the player sets them:

| Name | Where it appears | Follows |
| --- | --- | --- |
| `selection` | Selected text in text fields | `primary` |
| `linkHover` / `linkPressed` | Hovered and pressed link text states | `link` |
| `primaryHover` / `primaryPressed` / `primaryEdge` / `primaryHighlight` / `onPrimary` | Primary button states, ledge, highlight, and foreground | `primary` |
| `primaryContainer` / `onPrimaryContainer` | Soft primary containers (selected flat buttons, callouts) and their text | `panel`, `primary`, `indicator`, `text` |
| `onIndicator` | Foreground icon/text drawn over `indicator` fills (e.g. chip mini-checkbox) | `indicator` |
| `secondaryHover` / `secondaryPressed` / `secondaryEdge` / `secondaryHighlight` / `onSecondary` | Secondary button states, ledge, highlight, and foreground | `secondary` |
| `onInfo` / `infoContainer` / `onInfoContainer` | Info badge foreground, soft info containers, and container text | `panel`, `info`, `text` |
| `onSuccess` / `successContainer` / `onSuccessContainer` | Success badge foreground, soft success containers, and container text | `panel`, `success`, `text` |
| `dangerHover` / `dangerPressed` / `dangerEdge` / `dangerHighlight` / `onDanger` | Danger button states, ledge, highlight, and foreground | `danger` |
| `dangerContainer` / `onDangerContainer` | Soft error containers and high-contrast error text | `panel`, `danger`, `text` |
| `warningHover` / `warningPressed` / `warningEdge` / `warningHighlight` / `onWarning` | Warning button states, ledge, highlight, and crisp white foreground | `warning` |
| `warningContainer` / `onWarningContainer` | Soft warning containers and warning text | `panel`, `warning`, `text` |
| `markedSlot` / `slotHover` / `slotHoverEdge` | Marked and hovered item slot states | `slot`, `primary`, `indicator` |
| `trackEmpty` / `trackFilled` | Slider and progress bar tracks | `switchTrack`, `primary` |
| `thumbOnHighlight` / `thumbOnLedge` | Active switch and slider thumb highlight and ledge | `thumbOn` |

## Try it in game

Put the pack in the instance's `resourcepacks` folder and enable it. After editing a file, press **F3+T** to reload: open screens update in place and keep their state.

If a change doesn't show up, check that:

1. The file is in the mod's namespace, `assets/<namespace>/compixel/schemes/`.
2. The scheme is the one in use: chosen in the color editor, or the default in `schemes.json`.
3. No higher-priority pack and no change in the color editor sets the same color.
4. `logs/latest.log` has no `Skipping` or `Ignoring` line for the file; such a line gives the reason.

A file with broken JSON or another `format` is skipped; an unknown field or color, or an invalid value, is ignored on its own.

## For mod developers

### Give your screens schemes of their own

Screens use Ore with CompixelUI's schemes by default. Name your mod to give its screens a list of their own:

```kotlin
class StorageScreen :
    ComposeScreen(Component.literal("Storage"), design = OreDesign("examplemod")) {
    // Content as usual
}
```

`ComposeMenuScreen`, `ComposeInventoryScreen` and `ComposeHudLayer` take `design` too. To ship schemes, put their files under `src/main/resources/assets/examplemod/compixel/schemes/`, with a `schemes.json` for their default and order.

### Open the color editor

Screens provide `LocalColorEditor`, which opens the color editor for the screen's design over the screen. It is null in HUD layers.

```kotlin
LocalColorEditor.current?.let { openColorEditor -> OreButton("Colors", openColorEditor) }
```

Other code can open `ColorEditorScreen(parent, design)` directly.

### Declare your own colors

When your mod draws parts of its own, declare their colors in a schema of its own:

```kotlin
object StorageColors : ColorSchema("examplemod") {
    val window = color("window", "window", Color(0xE0101418))
    val text = color("text", "text", Color(0xFFF2F5F9))
    val accent = color("accent", "accent", Color(0xFF22C7F0))
    val accentHover = derived("accentHover", "accent", accent) { lerp(it[accent], Color.Black, .16f) }
}
```

- `color(key, group, default)` declares a color: its name in scheme files, the group the editor lists it under, and its default. The editor lists colors in declaration order.
- `derived(key, group, follows…) { rule }` declares a color that follows others; the rule reads only the colors it follows. An optional `default` gives it a color of its own until a color it follows changes.
- The editor takes the names of colors and groups from your language files: `color.examplemod.accent` and `color.examplemod.group.accent`, after the schema's name.

Then give your screens a design that provides these colors:

```kotlin
val LocalStorageColors = staticCompositionLocalOf { StorageColors.defaults }

object StorageDesign : UiDesign {
    override val colorOwner = ColorSchemeOwner("examplemod", StorageColors)

    @Composable
    override fun Decorate(content: @Composable () -> Unit) {
        val colors = colorOwner.colors()
        // The Ore controls you use take their colors from yours.
        val ore =
            remember(colors) {
                OreColors.values(
                    OreColors.panel to colors[StorageColors.window],
                    OreColors.text to colors[StorageColors.text],
                    OreColors.primary to colors[StorageColors.accent],
                )
            }
        OreTheme(ore) { CompositionLocalProvider(LocalStorageColors provides colors, content = content) }
    }

    override fun preview(): @Composable () -> Unit = { StoragePreview() }
}

class StorageScreen :
    ComposeScreen(Component.literal("Storage"), design = StorageDesign)
```

- Read your colors with `LocalStorageColors.current[StorageColors.accent]`.
- `colorOwner` names the namespace of the design's color scheme files and of the player's choices. Its default scheme is `default`, which has the schema's defaults when no file defines it; `ColorSchemeOwner("examplemod", StorageColors, default = "dark")` starts from your `dark.json` instead.
- `preview()` returns a sample of your screens for the editor. The editor calls it on the game thread, so snapshot items there with `ItemIcon.snapshot`. Keep it about the size of one window: at Minecraft's automatic GUI scale a 1080p screen leaves it about 230 units of height, and a taller preview scrolls.
- `OreColors.values(...)` sets Ore's colors exactly; the others keep Ore's defaults or follow the ones you set.

`OreTheme(OreColors.scheme("light")) { … }` applies fixed colors. Hosts outside Minecraft provide color scheme files and choices as `ColorSchemes` through `LocalColorSchemes` (and sound scheme files as `SoundSchemes` through `LocalSoundSchemes`).

## Sound themes

UI sounds follow the same schema-and-resource-pack model as color schemes (`SoundSchema`, `OreSounds`, `SoundSchemeOwner`, `SoundSchemes`), without an in-game editor:

- Every Ore role (`click`, `button`, `toggle`, `tab`, `item`, `menu`, `section`, `step`) defaults to Minecraft's vanilla UI click (`minecraft:ui.button.click`, `volume = 0.25`, `pitch = 1.0`) by inheriting from `click`.
- Resource packs override or add sound schemes under `assets/<namespace>/compixel/sounds/<name>.json` and choose the default via `assets/<namespace>/compixel/sounds.json`. Each entry accepts a sound event ID (`"minecraft:block.lever.click"`), a direct `.ogg` or `.wav` resource path (`"example:sounds/ui/click.ogg"`), `null` / `"none"` for silence, or `{ "id": "...", "volume": 0.3, "pitch": 1.1 }`. Reloading resources (`F3+T`) updates open screens in place.
- Scopes inherit and override sounds with `OreTheme(sounds = OreTheme.sounds.with(OreSounds.click to customSound)) { … }` or `OreTheme(sounds = OreSounds.scheme("silent")) { … }`, and individual controls accept a `sound: SoundSpec` parameter (defaulting to their `OreTheme.sounds` role; pass `SoundSpec.None` to mute one control).
- Custom controls play sounds via `LocalSoundPlayer.current.play(sound)`. External links use Compose's standard `LocalUriHandler.current.openUri(url)`, which delegates to Minecraft's native URI opener (`Util.getPlatform().openUri` on 1.20.1–26.2, `Blaze3D.openUri` on 26.3+) by default and can be customized per screen (`override fun openUri(uri: String)`) or per subtree (`CompositionLocalProvider(LocalUriHandler provides ...)`).
