# Ore UI

[简体中文](../zh-CN/ore-ui.md) · [All guides](../README.md)

`ui-ore` is CompixelUI's built-in Minecraft-style component library. CompixelUI screens apply the theme automatically, and standard Compose layouts, state and modifiers work as usual; just like standard Compose widgets, controls accept state and callbacks without owning your state.

## Package overview

All packages below live under `dev.compixel.ui.ore`:

| Package | Components |
| --- | --- |
| `layout` | `OreScreen`, `OrePanel`, `OreSurface`, `OreCard`, `OreToolbar`, `OreSection`, `OreDivider`, `OreVerticalDivider` |
| `display` | `OreText`, `OreIcon`, `OreGlyph`, `OrePixelArt`, `OreBadge`, `OreCallout`, `OreProgressBar`, `OreCodeSnippet`, `OreLoading`, `OreInlineLoading`, `OreDataTable`, `OreSingleSelectDataTable`, `OreMultiSelectDataTable` |
| `button` | `OreButton`, `OreIconButton`, `OreMenuButton`, `OreSplitButton` |
| `input` | `OreTextField`, `OreIntField`, `OreLongField`, `OreDoubleField`, `OreSlider`, `OreColorPicker` |
| `selection` | `OreCheckbox`, `OreSwitch`, `OreRadioButton`, `OreSegmentedButton`, `OreSelect`, `OreChip`, `OreChipGroup` |
| `navigation` | `OreTab`, `OreTabRow`, `OreNavigationRail`, `OreNavigationRailItem`, `OreListItem`, `OreTreeView`, `OreLink`, `OreBreadcrumb`, `OrePagination` |
| `scroll` | `OreScrollbar`, `OreHorizontalScrollbar`, `OreScrollbarStyle`, `OreScrollTrack`, `OreHorizontalScrollTrack` |
| `overlay` | `OreMenu`, `OreContextMenuArea`, `OreTextContextMenu`, `OreTooltip`, `OrePopover`, `OreToggletip`, `OreDialog`, `OreConfirmLinkDialog`, `ProvideConfirmUriHandler`, `OreWindow` |
| `inventory` | `OreSlot`, `OreSlotGroup`, `OreSlotAmount`, `OreSlotAmountSize` |
| `theme` | `OreTheme`, `OreColors`, `OreSounds`, `OreTypography`, `OreMetrics`, `OreDesign` |
| `editor` | `OreColorEditor` |

## Screen shell & workspace

![Reactor Console workspace featuring navigation rail, breadcrumb toolbar, elevated cards, recessed list and footer](../assets/ore-shell-en.png)

Use `OreScreen` for the outer shell (centering, size bounds, backdrop, title bar and footer; pass `showTitleBar = false` to build a custom header), then compose `OreNavigationRail`, `OreToolbar`, `OreBreadcrumb`, `OreCard` and `OreSurface` (`Shell` / `Raised` / `Flat` / `Outlined` / `Recessed`) to structure the workspace:

```kotlin
OreScreen(
    title = "Reactor Console",
    maxWidth = 376.dp,
    maxHeight = 224.dp,
    leading = { OreIcon(OreGlyph.Sliders) },
    actions = { OreBadge("Online", tone = OreTone.Success) },
    onClose = ::requestClose,
    contentPadding = PaddingValues(0.dp),
    footer = {
        OreText("Core #1 · 20.0 TPS", Modifier.weight(1f), color = OreTheme.colors[OreColors.mutedText])
        OreButton("Export", onClick = {}, style = OreButtonStyle.InlineTonal)
        OreButton("Sync", onClick = {}, style = OreButtonStyle.InlinePrimary)
    },
) {
    Row(Modifier.fillMaxSize()) {
        OreNavigationRail {
            OreNavigationRailItem({ OreIcon(OreGlyph.Home) }, "Overview", selected = true, onClick = {})
            OreNavigationRailItem({ OreIcon(OreGlyph.Gear) }, "Settings", selected = false, onClick = {})
        }
        Column(Modifier.weight(1f)) {
            OreToolbar {
                OreBreadcrumb(listOf("Grid", "Core #1", "Overview"), onSelect = {}, modifier = Modifier.weight(1f))
                OreIconButton("Refresh", onClick = {}, style = OreButtonStyle.Ghost) { OreIcon(OreGlyph.CycleArrows) }
            }
            // Cards and recessed list workspace ...
        }
    }
}
```

The default rail is `Flat`. To join the selected tab to its panel, use `OreNavigationRail(style = OreNavigationRailStyle.Docked) { … }` (import `dev.compixel.ui.ore.navigation.OreNavigationRailStyle`). Place it flush against an `OreColors.panel` surface without a second divider or gap. The optional 1 dp divider is in addition to `width`. Docked rows meet the top and bottom edges. The divider turns along the top and bottom of the active tab; its panel side stays open. The accent is reserved for keyboard focus, not selection. In nested columns leave at least 1 dp between entries for the horizontal lines. Compare both styles and select the pinned Settings tab in the UI shell & navigation rail showcase.

## Buttons, inputs & icons

![Preferences panel with text and numeric fields, slider, checkbox, switches and button styles](../assets/ore-controls-en.png)

```kotlin
var name by remember { mutableStateOf("Steve") }
var chunks by remember { mutableIntStateOf(16) }
var volume by remember { mutableFloatStateOf(0.72f) }
var subtitles by remember { mutableStateOf(true) }
var music by remember { mutableStateOf(true) }

OreTextField(name, { name = it }, label = "Player Name", leadingIcon = { OreIcon(OreGlyph.Pencil) })
OreIntField(chunks, { chunks = it }, range = 2..32, label = "View Chunks")
OreSlider(volume, { volume = it })
OreCheckbox(subtitles, { subtitles = it }, label = "Subtitles")
OreSwitch(music, { music = it })
Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    OreButton("Primary", onClick = {}, style = OreButtonStyle.Primary)
    OreButton("Warning", onClick = {}, style = OreButtonStyle.Warning)
    OreButton("Secondary", onClick = {}, style = OreButtonStyle.Secondary)
    OreButton("Outlined", onClick = {}, style = OreButtonStyle.Outlined, selected = true)
    OreButton("Ghost", onClick = {}, style = OreButtonStyle.Ghost)
    OreIconButton("Delete", onClick = {}, style = OreButtonStyle.Danger) { OreIcon(OreGlyph.Trash) }
}
```

- **Button styles**: `Primary`, `Warning`, `Danger` and `Secondary` use 3D beveled keycaps; `Outlined` and `Ghost` fit flat toolbars; `InlinePrimary` and `InlineTonal` provide compact inline micro-buttons.
- **Numeric inputs & color picker**: `OreIntField`, `OreLongField` and `OreDoubleField` support range clamping and arrow-key/scroll stepping; use `OreColorPicker` for color selection.
- **Icons**: every icon slot accepts `@Composable () -> Unit` and inherits foreground color and drop shadow automatically. `OreIcon` accepts any of the 50 built-in `OreGlyph` entries, an SVG resource path (`OreIcon("mymod:icons/16/wrench.svg")`), a `VectorIcon`, an `OrePixelArt` bitmap, or a `Painter`; see [Images, icons and fonts](resources.md).

## Selection & filtering

![Options screen with tabs, segmented buttons, select box, radio buttons, chip group and tri-state checkbox](../assets/ore-choices-en.png)

```kotlin
val diffs = listOf("Peaceful", "Easy", "Normal", "Hard")
var selected by remember { mutableIntStateOf(2) }

OreTabRow {
    OreTab("General", selected = false, onClick = {})
    OreTab("Quality & Filters", selected = true, onClick = {})
}
OreSegmentedButton(diffs, selected, { selected = it })
OreSelect(diffs, diffs[selected], { selected = diffs.indexOf(it) })
OreChipGroup {
    OreChip("Light", selected = true, onClick = {})
    OreChip("Clouds", selected = true, onClick = {})
    OreChip("Shadows", selected = false, onClick = {})
}
OreCheckbox(state = ToggleableState.Indeterminate, onClick = {}, label = "All effect layers (2 / 3)")
```

## Menus & popovers

![Action menu opened from a toolbar button over a pattern list](../assets/ore-menu-en.png)

```kotlin
var expanded by remember { mutableStateOf(false) }
Box {
    OreButton("Actions", onClick = { expanded = true }, style = OreButtonStyle.Primary, trailingIcon = { OreIcon(OreGlyph.ChevronDown) })
    OreMenu(expanded, { expanded = false }, listOf(
        OreMenuItem("copy", "Copy pattern", icon = { OreIcon(OreGlyph.Copy) }, shortcut = "Ctrl+C") {},
        OreMenuItem("rename", "Rename", icon = { OreIcon(OreGlyph.Pencil) }) {},
        OreMenuItem("share", "Share to party", enabled = false) {},
        OreMenuItem("delete", "Delete pattern", icon = { OreIcon(OreGlyph.Trash) }, danger = true, dividerBefore = true) {},
    ))
}
```

- For common menu triggers, use `OreMenuButton`, `OreSplitButton`, or right-click `OreContextMenuArea(items) { ... }`.
- `shortcut` text is display-only; handle keyboard shortcuts with `isCtrlOrCmdPressed` so Ctrl (Windows/Linux) and Cmd (macOS) both work.

![Filter popover with caret arrow and header toggletip](../assets/ore-popover-en.png)

Use `OrePopover` (with optional `caret = true`) to pop open custom forms, checkboxes or sliders, and `OreToggletip` for click-to-reveal help icons:

```kotlin
Box {
    OreButton("Filter Rules", onClick = { open = !open }, style = OreButtonStyle.Primary)
    OrePopover(expanded = open, onDismissRequest = { open = false }, caret = true) {
        OreCheckbox(craftableOnly, { craftableOnly = it }, label = "Craftable items only")
        OreSlider(minStock, { minStock = it })
    }
}
```

## Tooltips

![Two-level nested tooltip locked after hovering](../assets/ore-tooltips-en.png)

```kotlin
OreTooltip(tooltip = {
    OreText("Mending", style = OreTheme.typography.title)
    OreText("Repairs this item using collected experience orbs.")
    OreTooltip(tooltip = { OreText("Collected XP repairs equipped gear at 2 durability per point.") }) {
        OreText("How does it work? →", color = OreTheme.colors[OreColors.link])
    }
}) {
    OreButton("Mending", onClick = {}, style = OreButtonStyle.Primary)
}
```

- The default `OreTooltipMode.Delayed` locks once the bottom blue progress bar completes, letting players move into the tooltip to click links or inspect nested tooltips.
- For brief hover-only labels that close immediately on exit, pass `mode = OreTooltipMode.Immediate`:

```kotlin
OreTooltip("Refresh list", mode = OreTooltipMode.Immediate) {
    OreIconButton("Refresh", onClick = { refresh() }) { OreIcon(OreGlyph.CycleArrows) }
}
```

## Floating windows & dialogs

![Draggable and resizable floating window over a monitor screen](../assets/ore-window-en.png)

`OreWindow` can be dragged by its title bar and resized from any edge or corner within its enclosing `Box` while background content stays interactive (place it in a root `Box` to drag across the entire screen):

```kotlin
Box(Modifier.fillMaxSize()) {
    OreButton("Open Inspector", onClick = { open = true })
    if (open) OreWindow("Node Inspector", onClose = { open = false }) {
        OreText("Drag titlebar to move, edges or corners to resize.")
    }
}
```

![Modal confirmation dialog for opening an external link](../assets/ore-dialog-en.png)

Use `OreDialog` for modal confirmations. Wrapping a screen in `ProvideConfirmUriHandler` makes every `OreLink` prompt with `OreConfirmLinkDialog` before opening the browser via Minecraft's URI opener (`Util.getPlatform().openUri` on 1.20.1–26.2, `Blaze3D.openUri` on 26.3+; only `http`/`https` allowed by default). Override `openUri(uri: String)` on `ComposeScreen` for custom handling.

To build custom overlays or dialogs without `ui-ore`, see [Custom overlays](overlays.md).

## Data tables, trees & lists

![Data table with search bar, column sorting, multi-select batch bar and pagination](../assets/ore-data-en.png)

- **Data tables**: `OreDataTable`, `OreSingleSelectDataTable` and `OreMultiSelectDataTable` share the same sorting and virtualized column model (`oreSortableColumn`); pair them with `OrePagination` for direct page-number entry and dropdown jumps.
- **Lists & scrollbars**: place `OreListItem` (with optional `striped` zebra rows) inside a `LazyColumn` alongside `OreScrollbar` or `OreHorizontalScrollbar` (`Minimal` or `Classic` styles; horizontal containers support `Shift + wheel`).

![Configuration tree view expanded two levels with an active selection](../assets/ore-tree-en.png)

`OreTreeView` composes rows lazily to handle tens of thousands of nodes smoothly:

```kotlin
val nodes = listOf(
    OreTreeNode("world", "World", listOf(
        OreTreeNode("general", "General"),
        OreTreeNode("render", "Rendering", listOf(OreTreeNode("lighting", "Lighting"), OreTreeNode("particles", "Particles"))),
    )),
    OreTreeNode("packs", "Resource Packs"),
)
var selected by remember { mutableStateOf<String?>("lighting") }
var expanded by remember { mutableStateOf(setOf("world", "render")) }

OreTreeView(
    nodes = nodes,
    selectedId = selected,
    onSelectionChange = { selected = it },
    expandedIds = expanded,
    onExpandedChange = { id, open -> expanded = if (open) expanded + id else expanded - id },
)
```

## Feedback, code snippets & links

![Diagnostics panel showing callouts, semantic badges, inline loading, collapsible code snippet and external link](../assets/ore-feedback-en.png)

- **Notifications & progress**: `OreCallout`, `OreBadge` and `OreProgressBar` support six `OreTone` values (`Primary`, `Neutral`, `Info`, `Success`, `Warning`, `Danger`); use `OreLoading` and `OreInlineLoading` for asynchronous states.
- **Code snippets**: `OreCodeSnippet` provides inline, single-line and collapsible multi-line modes with one-click copy, `AnnotatedString` highlighting, and `softWrap` toggle between horizontal scroll and wrapping.
- **Themes & slots**: pass `OreDesign("yourmod")` to give your mod its own color and sound scheme lists — see [Color schemes](themes/colors.md), [Sound schemes](themes/sounds.md) and [Container screens](inventory.md).

## Try every control in-game

Add the `development` artifact to your dev runtime and press **F8** in-game to explore every built-in showcase and switch between the Dark and Light themes:

```groovy
localRuntime "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}:development"
```

![In-game F8 component showcase preview](../assets/preview-en.png)
