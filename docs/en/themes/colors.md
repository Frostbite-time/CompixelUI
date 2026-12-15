# Color schemes

[简体中文](../../zh-CN/themes/colors.md) · [All guides](../../README.md) · [Sound schemes](sounds.md)

CompixelUI's color system is built around **per-mod ownership, layered overrides, and automatic derivation**: players can switch schemes or fine-tune any color in-game and export a resource pack in one click, pack authors can override or add schemes with plain JSON, and mod developers can either share `ui-ore`'s schemes or define their own color schema.

## Built-in schemes

`OreColors` ships with two ready-to-use schemes:

| Scheme path | Display name | Visual tone |
| --- | --- | --- |
| `default` | Dark (default) | Cool charcoal-indigo panels (`#2D2F3C`), deep recesses (`#242631`), slate secondary buttons (`#42434B`), steel-blue primary actions (`#3368A6`) and bright blue indicators (`#6EA9EE`) |
| `light` | Light | Classic light-gray panels (`#C6C6C6`), recessed wells (`#B0B0B0`), cool-gray slots (`#9A9CA6`), emerald primary buttons (`#3A8026`) and neutral selection rows (`#E2E2E2`) |

| Dark (`default`) | Light (`light`) |
| :---: | :---: |
| ![Dark preset overview](../../assets/theme-dark-en.png) | ![Light preset overview](../../assets/theme-light-en.png) |

## In-game color editor

Players can customize colors without writing JSON:

- **How to open**: click **CompixelUI → Config** in Minecraft's Mods list, or invoke `LocalColorEditor.current?.invoke()` from any screen (or open `ColorEditorScreen(parent, design)` directly).
- **4-page live preview**: the left side embeds a 4-page swipeable preview (drag, scroll wheel, arrow buttons or page dots) covering buttons, inputs, selections, slots, lists, trees, callouts, code snippets and overlays with live updates.
- **Per-color & full reset**: the right side provides an HSV picker, hue/alpha sliders and `#RRGGBB` / `#RRGGBBAA` hex input, plus **Reset** (current color) and **Reset all** (all local edits for the active scheme).
- **Save & export**: local edits are stored in `config/compixel-colors.json`. Click **Export** to write a ready-to-use resource pack under `resourcepacks/<name>/`, choosing whether to override the current scheme or save as a new one and whether to make it the default.

| Color editor (Dark) | Color editor (Light) |
| :---: | :---: |
| ![Dark color editor](../../assets/color-editor-dark-en.png) | ![Light color editor](../../assets/color-editor-light-en.png) |

## Customizing via resource packs

Resource packs and modpacks can add or override schemes using JSON. Pressing `F3+T` reloads schemes in place without closing open screens or losing input state.

### Directory layout

Each color owner (`namespace`, `compixel` by default for `ui-ore`) has its own directory:

```text
assets/<namespace>/compixel/
├── schemes.json                # Optional: default scheme and display order
└── schemes/
    ├── default.json            # Optional: incremental override for built-in default
    ├── light.json              # Optional: incremental override for built-in light
    └── slate_amber.json        # New custom color scheme
```

### Scheme file (`schemes/<name>.json`)

```json
{
  "format": 1,
  "name": "Amber Slate",
  "extends": "default",
  "colors": {
    "panel": "#282624",
    "canvas": "#1F1D1B",
    "primary": "#C97B2B",
    "indicator": "#F0A854"
  }
}
```

- `format` (required): must be `1`.
- `name` (optional): label shown in the editor dropdown; accepts literal text or a translation key.
- `extends` (optional): inherits another scheme in the same namespace (such as `"default"` or `"light"`).
- `colors` (optional): map of color keys to `#RRGGBB` or `#RRGGBBAA` hex strings (alpha last).

### Index file (`schemes.json`)

```json
{
  "format": 1,
  "default": "slate_amber",
  "order": ["slate_amber", "default", "light"]
}
```

- `default` (optional): default scheme when the player has not picked one manually.
- `order` (optional): display order in the editor dropdown; unlisted schemes appear afterward.

### Layering & derived colors

Final colors resolve from lowest to highest priority:

1. `ColorSchema` defaults
2. Parent scheme named by `extends`
3. Built-in scheme of the same name (`default` / `light`)
4. Resource-pack JSON files of the same name (in resource-pack priority order)
5. Player edits in `config/compixel-colors.json`

**Automatic derivation**: state colors such as `primaryHover`, `primaryPressed`, `primaryEdge`, `onPrimary` and `primaryContainer` are derived automatically from their base colors. Changing `"primary": "#C97B2B"` recalculates every color that depends on it; explicitly overriding a derived key preserves your override unless a higher-priority layer changes the base color it depends on.

## `OreColors` reference

### Base colors (48)

| Group | Key | Dark (`default`) | Light (`light`) | Purpose |
| --- | --- | --- | --- | --- |
| `surfaces` | `backdrop` | `#14151DD9` | `#A4A4A4B8` | Full-screen backdrop behind panels |
| `surfaces` | `scrim` | `#00000099` | `#0000007A` | Modal dialog scrim |
| `surfaces` | `canvas` | `#242631` | `#B0B0B0` | Recessed wells, list trays and scroll surfaces |
| `surfaces` | `field` | `#242631` | `#B0B0B0` | Text and numeric input fields |
| `surfaces` | `panel` | `#2D2F3C` | `#C6C6C6` | Primary panel surface |
| `surfaces` | `raised` | `#42434B` | `#D4D4D4` | Elevated cards and toolbars |
| `surfaces` | `hovered` | `#4E505B` | `#E0E0E0` | Generic hovered surface |
| `surfaces` | `pressed` | `#353743` | `#B8B8B8` | Generic pressed surface |
| `borders` | `border` | `#4C4F5D` | `#8B8B8B` | Hairline dividers, outlines and tree guides |
| `borders` | `frameEdge` | `#0A090E` | `#2B2B2B` | Outer shell and beveled button dark frame |
| `borders` | `panelRim` | `#FFFFFF1A` | `#FFFFFF66` | Translucent inner shell rim |
| `borders` | `panelLedge` | `#14151D` | `#555555` | Bottom shell ledge |
| `borders` | `highlight` | `#6D6D72` | `#FFFFFF` | Hover outline highlight and drag highlight |
| `borders` | `shadow` | `#14151D` | `#6A6A6A` | Recessed top inner shadow and dark seam |
| `borders` | `wellLight` | `#525461` | `#EFEFEF` | Subtle bottom reflection on recessed wells |
| `borders` | `disabledEdge` | `#4C4F5D` | `#8B8B8B` | Disabled border |
| `borders` | `focus` | `#6EA9EE` | `#3A8026` | Keyboard focus ring |
| `borders` | `buttonFocus` | `#FFFFFF` | `#FFFFFF` | Outer focus ring for beveled buttons |
| `rows` | `rowZebra` | `#FFFFFF09` | `#0000000B` | Alternating list/table zebra tint |
| `rows` | `rowHover` | `#FFFFFF18` | `#FFFFFF5C` | Row hover overlay |
| `rows` | `rowSelected` | `#383B4D` | `#E2E2E2` | Selected list/tree/table row fill |
| `text` | `text` | `#ECEEF5` | `#222222` | Body text and default icon foreground |
| `text` | `mutedText` | `#B0B4C6` | `#404040` | Secondary caption text |
| `text` | `disabledText` | `#75798C` | `#5E5E5E` | Disabled text |
| `text` | `link` | `#6EA9EE` | `#3A8026` | Hyperlinks (`OreLink`) |
| `primary` | `primary` | `#3368A6` | `#3A8026` | Primary buttons, switches and slider fill |
| `primary` | `indicator` | `#6EA9EE` | `#3A8026` | Active tab/rail bar and selection accents |
| `secondary` | `secondary` | `#42434B` | `#D8D8D8` | Secondary beveled button fill |
| `status` | `info` | `#2E6BB8` | `#245EA8` | Info status tone |
| `status` | `success` | `#2D7D46` | `#2E7D32` | Success status tone |
| `status` | `danger` | `#B84248` | `#B33B40` | Danger/error status tone |
| `status` | `warning` | `#B47E14` | `#B47E14` | Warning status tone |
| `inline` | `inlineBg` | `#363846` | `#CECECE` | Inline tonal button fill |
| `inline` | `inlineHover` | `#454759` | `#DCDCDC` | Inline tonal button hover fill |
| `inline` | `inlineEdge` | `#1D2029` | `#858585` | Inline tonal button bottom ledge |
| `inline` | `inlineBorder` | `#14151D` | `#6A6A6A` | Inline tonal button border |
| `inline` | `inlineRim` | `#FFFFFF24` | `#FFFFFFB8` | Inline tonal button inner rim |
| `slots` | `slot` | `#20222D` | `#9A9CA6` | Item slot well fill |
| `slots` | `slotGrid` | `#323544` | `#C2C4CC` | Internal slot grid dividers |
| `slots` | `slotEdge` | `#14161F` | `#7E808A` | Top slot shadow |
| `slots` | `slotRim` | `#4F5262` | `#EFEFEF` | Outer slot group light rim |
| `slots` | `slotAmount` | `#FFFFFF` | `#FFFFFF` | Item stack count text |
| `slots` | `slotAmountShadow` | `#413F54` | `#3F3F3F` | Item stack count drop shadow |
| `controls` | `scrollTrack` | `#1C1E28` | `#9E9E9E` | Scrollbar track |
| `controls` | `scrollThumb` | `#4D5061` | `#6E6E6E` | Scrollbar thumb |
| `controls` | `switchTrack` | `#3D404F` | `#8C8C8C` | Switch off track |
| `controls` | `switchOffGlyph` | `#A8ADBF` | `#2B2B2B` | Switch off `O` glyph |
| `controls` | `thumbOn` | `#595C6B` | `#D8D8D8` | Slider and active switch handle |

### Derived colors (individually overridable)

| Group | Derived keys | Base keys followed |
| --- | --- | --- |
| `text` | `selection`, `linkHover`, `linkPressed` | `primary`, `link` |
| `primary` | `primaryHover`, `primaryPressed`, `primaryEdge`, `primaryHighlight`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `onIndicator` | `primary`, `panel`, `indicator`, `text` |
| `secondary` | `secondaryHover`, `secondaryPressed`, `secondaryEdge`, `secondaryHighlight`, `onSecondary` | `secondary` |
| `status` | `infoContainer` / `onInfo` / `onInfoContainer`, `successContainer` / `onSuccess` / `onSuccessContainer`, `dangerHover` / `dangerPressed` / `dangerEdge` / `dangerHighlight` / `onDanger` / `dangerContainer` / `onDangerContainer`, `warningHover` / `warningPressed` / `warningEdge` / `warningHighlight` / `onWarning` / `warningContainer` / `onWarningContainer` | `panel`, `text` and matching status color |
| `slots` | `markedSlot`, `slotHover`, `slotHoverEdge` | `slot`, `primary`, `indicator` |
| `controls` | `trackEmpty`, `trackEmptyLight`, `trackFilled`, `thumbOnHover`, `thumbOnHighlight`, `thumbOnLedge` | `switchTrack`, `primary`, `thumbOn` |

## For mod developers

### 1. Per-mod Ore schemes

By default, screens using `OreDesign()` share the `compixel` namespace. To keep `ui-ore` widgets while giving your mod its own scheme list, pass your mod ID to `OreDesign`:

```kotlin
class MyMachineScreen : ComposeScreen(
    title = Component.literal("Machine Panel"),
    design = OreDesign("examplemod"),
) {
    @Composable
    override fun Content() { /* ... */ }
}
```

Your mod automatically inherits the built-in `default` and `light` presets, loads additional files from `assets/examplemod/compixel/schemes/`, and can open its own editor via `ColorEditorScreen(parent, OreDesign("examplemod"))`.

### 2. Custom `ColorSchema` and `UiDesign`

If your mod defines its own color roles, extend `ColorSchema` and implement `UiDesign`:

```kotlin
object MachineColors : ColorSchema("machine") {
    val panel = color("panel", "surfaces", Color(0xFF1E222A))
    val energy = color("energy", "accent", Color(0xFF3FA9F5))
    val energyHover = derived("energyHover", "accent", energy) { lerp(it[energy], Color.White, 0.12f) }
}

val LocalMachineColors = staticCompositionLocalOf { MachineColors.defaults }

class MachineDesign : UiDesign {
    override val colorOwner = ColorSchemeOwner("examplemod", MachineColors)

    @Composable
    override fun Decorate(content: @Composable () -> Unit) {
        val values = colorOwner.colors()
        CompositionLocalProvider(LocalMachineColors provides values) {
            OreTheme(
                colors = OreColors.values(
                    OreColors.panel to values[MachineColors.panel],
                    OreColors.primary to values[MachineColors.energy],
                ),
                content = content,
            )
        }
    }

    override fun preview(): @Composable () -> Unit = { /* Left-side editor preview */ }
}
```

For swipeable cards under an Ore theme, create a state with `rememberPagerState(pageCount = { 3 })` and call `OrePreviewPager("Preview", state) { page -> … }` (import `dev.compixel.ui.ore.theme.OrePreviewPager`). The library handles horizontal dragging, wheel input, dots and arrow buttons. Keep shared state outside the page lambda and preview changes separate from actual game settings.

Provide localized names in your mod's language file (e.g., `assets/examplemod/lang/en_us.json`):
- Group name: `color.<schema>.group.<groupKey>` (e.g. `color.machine.group.accent`)
- Color name: `color.<schema>.<colorKey>` (e.g. `color.machine.energy`)
