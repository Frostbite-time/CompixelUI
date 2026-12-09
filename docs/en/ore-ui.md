# Ore UI

[简体中文](../zh-CN/ore-ui.md) · [All guides](../README.md)

Ore UI is CompixelUI's set of Minecraft-styled components: pixel text, beveled buttons, inset fields and dark stone panels. CompixelUI screens apply the theme for you, and standard Compose layouts, state and modifiers work alongside it.

Like other Compose components, controls take a value and a callback, and your code owns the state.

## Components

Each package below is under `dev.compixel.ui.ore`.

| Package | Components |
| --- | --- |
| `layout` | `OreScreen`, `OrePanel`, `OreSurface`, `OreCard`, `OreToolbar`, `OreSection`, `OreDivider`, `OreVerticalDivider` |
| `display` | `OreText`, `OreIcon`, `OreGlyph`, `OreBadge`, `OreCallout`, `OreProgressBar`, `OreCodeSnippet`, `OreLoading`, `OreInlineLoading`, `OreDataTable`, `OreSingleSelectDataTable`, `OreMultiSelectDataTable` |
| `button` | `OreButton`, `OreIconButton`, `OreMenuButton`, `OreSplitButton` |
| `input` | `OreTextField`, `OreIntField`, `OreLongField`, `OreDoubleField`, `OreSlider`, `OreColorPicker` |
| `selection` | `OreCheckbox`, `OreSwitch`, `OreRadioButton`, `OreSegmentedButton`, `OreSelect`, `OreChip`, `OreChipGroup` |
| `navigation` | `OreTab`, `OreTabRow`, `OreNavigationRail`, `OreNavigationRailItem`, `OreListItem`, `OreTreeView`, `OreLink`, `OreBreadcrumb`, `OrePagination` |
| `scroll` | `OreScrollbar`, `OreHorizontalScrollbar`, `OreScrollbarStyle`, `OreScrollTrack`, `OreHorizontalScrollTrack` |
| `overlay` | `OreMenu`, `OreContextMenuArea`, `OreTextContextMenu`, `OreTooltip`, `OrePopover`, `OreToggletip`, `OreDialog`, `OreConfirmLinkDialog`, `ProvideConfirmUriHandler`, `OreWindow` |
| `inventory` | `OreSlot`, `OreSlotGroup`, `OreSlotAmount` |
| `theme` | `OreTheme`, `OreColors`, `OreSounds`, `OreTypography`, `OreFonts`, `OreFontStyle`, `OreMetrics`, `OreDesign` |
| `editor` | `OreColorEditor` |

## Screens and title bars

`OreScreen` provides centering, size limits and a backdrop, using `OrePanel` for the panel itself. Both accept `showTitleBar = false` to hide the built-in title bar:

```kotlin
OreScreen(
    title = "Storage",
    showTitleBar = false,
    footer = { OreButton("Close", onClick = onClose) },
) {
    // Custom heading, toolbar or other content
    OreText("Storage contents")
}
```

Without the title bar, its title, close button and separator give their space to the content; the panel frame, padding and footer stay. Put a close button in the footer, as above, or in your own toolbar.

## Buttons and inputs

![A settings form with a text field, slider, checkbox, switch and buttons](../assets/ore-controls-en.png)

```kotlin
@Composable
fun ControlsExample() {
    var name by remember { mutableStateOf("Steve") }
    var volume by remember { mutableFloatStateOf(0.7f) }
    var subtitles by remember { mutableStateOf(true) }
    var music by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OreTextField(name, { name = it }, label = "Player name")
        OreText("Volume")
        OreSlider(volume, { volume = it })
        OreCheckbox(subtitles, { subtitles = it }, label = "Show subtitles")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OreSwitch(music, { music = it })
            OreText("Music")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OreButton("Save", onClick = {}, style = OreButtonStyle.Primary)
            OreButton("Cancel", onClick = {})
            OreIconButton("Delete", onClick = {}, style = OreButtonStyle.Danger) { OreIcon(OreGlyph.Trash) }
        }
    }
}
```

- Button styles are `Secondary` (default), `Primary`, `Warning`, `Danger`, `Outlined`, `Ghost`, `InlinePrimary` and `InlineTonal`. Hero CTA styles (`Primary`, `Warning`, `Danger`, `InlinePrimary`) automatically render a crisp 1 dp hard drop shadow matching their ledge color.
- `OreTextField` offers a state-based `TextFieldState` primary overload (recommended for Compose 1.13+) alongside the controlled `value: String` convenience overload.
- `OreIntField`, `OreLongField` and `OreDoubleField` keep a number inside its range. Arrow keys and the mouse wheel step it; Shift and Ctrl (Cmd on macOS) take bigger steps.
- `OreColorPicker` edits a `Color`: drag its color plane and sliders, or type a hex code.
- All composite component icon slots accept `@Composable () -> Unit` rather than hard-coded enums, propagating foreground tint (`OreTheme.contentColor`), semantic drop-shadow color, and slot icon size automatically. `OreIcon` unifies five sources: built-in `OreGlyph` enums, external SVG resource paths (`OreIcon("mymod:icons/16/foo.svg")`), pre-parsed `VectorIcon`s, inline 16×16 `OrePixelArt`, and raster `Painter`s (`OreIcon(painterResource("mymod:textures/gui/foo.png"))`, or pass `tint = OreTheme.contentColor` for monochrome mask bitmaps to inherit tint and drop shadow).

## Choices

![Tab buttons, a drop-down and radio buttons sharing one selection](../assets/ore-choices-en.png)

```kotlin
@Composable
fun DifficultyOptions() {
    val options = listOf("Peaceful", "Easy", "Normal", "Hard")
    var selected by remember { mutableIntStateOf(2) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OreSegmentedButton(options, selected, { selected = it })
        OreSelect(options, options[selected], { selected = options.indexOf(it) })
        options.forEachIndexed { index, label ->
            OreRadioButton(selected == index, { selected = index }, label = label)
        }
    }
}
```

`OreChipGroup` joins multi-select `OreChip` items inside a unified borderless recessed well with 1 px vertical seams (matching `OreSegmentedButton` and `OreIntField`). `OreCheckbox` also accepts a `ToggleableState`, for a "select all" box that shows a mixed state.

## Menus

![An action menu opened from a button](../assets/ore-menu-en.png)

```kotlin
@Composable
fun ActionMenu() {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OreButton("Actions", onClick = { expanded = true })
        OreMenu(expanded, { expanded = false }, listOf(
            OreMenuItem("copy", "Copy", icon = { OreIcon(OreGlyph.Copy) }, shortcut = "Ctrl+C") {},
            OreMenuItem("rename", "Rename", icon = { OreIcon(OreGlyph.Pencil) }) {},
            OreMenuItem("share", "Share", enabled = false) {},
            OreMenuItem("remove", "Remove", icon = { OreIcon(OreGlyph.Trash) }, danger = true, dividerBefore = true) {},
        ))
    }
}
```

Keep the menu and its button in the same `Box`, or use `OreMenuButton` (managed expanded state and chevron flip) and `OreSplitButton` (primary action paired with an attached dropdown inside one unified casing). `OreContextMenuArea(items) { … }` opens the same kind of menu with a right click. Arrow keys, Enter and Escape work in both. The shortcut label is only text; register the key binding yourself, and check Ctrl-style shortcuts with `isCtrlOrCmdPressed` so that macOS gets Cmd.

Menus share `OreTooltip`'s lightweight flat floating card (subtle 2 dp rounding to mark temporary popups, 1 px hairline, single soft downward shadow, no zebra striping). Set `dividerBefore = true` to separate groups with a 1 px hairline, and mark dangerous commands with `danger = true` for solid danger-fill hover feedback. Menus open with no pre-highlighted row (`initialIndex = -1` by default) and highlight on hover or arrow-key navigation; a select's dropdown marks its current choice with a checkmark and leading indicator bar and takes the width of its field.

## Tooltips

![A tooltip with a second tooltip opened from inside it](../assets/ore-tooltips-en.png)

```kotlin
@Composable
fun MendingHint() {
    OreTooltip(tooltip = {
        OreText("Mending", style = OreTheme.typography.title)
        OreText("Repairs this item with experience.")
        OreTooltip(tooltip = {
            OreText("Each experience orb you pick up repairs the item instead of raising your level.")
        }) {
            OreText("How does it work? →")
        }
    }) {
        OreButton("Mending", onClick = {}, style = OreButtonStyle.Secondary)
    }
}
```

The default `OreTooltipMode.Delayed` opens as soon as the pointer arrives. Keep the pointer still until the green line fills (`lockDelayMillis`, 600 ms by default) and the tooltip locks; you can then move into it to click buttons or open the next layer. Once locked, `exitDelayMillis` (350 ms by default) gives you time to cross the gap. Tooltips can hold any composable, including item icons.

For a hint that only follows its trigger, use `OreTooltipMode.Immediate`:

```kotlin
OreTooltip("Refresh the list", mode = OreTooltipMode.Immediate) {
    OreButton("Refresh", onClick = { refresh() })
}
```

An immediate hint opens on hover and closes as soon as the pointer leaves the trigger; it never locks. `OreIconButton` labels its action this way. For click-toggled floating panels hosting forms or sliders, use `OrePopover`; for click-toggled help icon tips with interactive links, use `OreToggletip`.

## Windows and dialogs

![A floating window over its page](../assets/ore-window-en.png)

```kotlin
@Composable
fun WindowExample() {
    var open by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxSize()) {
        OreButton("Open details", onClick = { open = true })
        if (open) OreWindow("Details", onClose = { open = false }) {
            OreText("Drag the title to move. Drag an edge or corner to resize.")
        }
    }
}
```

A window stays inside its `Box`, and the page around it keeps working. When the player must answer before continuing, use `OreDialog` instead.

## Trees and lists

![A tree with two expanded branches and a selected row](../assets/ore-tree-en.png)

```kotlin
@Composable
fun SettingsTree() {
    val nodes = listOf(
        OreTreeNode("world", "World", listOf(
            OreTreeNode("general", "General"),
            OreTreeNode("render", "Rendering", listOf(
                OreTreeNode("lighting", "Lighting"),
                OreTreeNode("particles", "Particles"),
            )),
        )),
        OreTreeNode("packs", "Resource packs"),
    )
    var selected by remember { mutableStateOf<String?>("lighting") }
    var expanded by remember { mutableStateOf(setOf("world", "render")) }
    OreTreeView(nodes, selected, { selected = it }, expanded,
        { id, open -> expanded = if (open) expanded + id else expanded - id })
}
```

Tree rows are created lazily, so ten thousand entries scroll smoothly; pass `striped = true` to enable subtle zebra row striping. For flat lists, put `OreListItem` rows (pass `onClick = null` for read-only display rows, and optional `striped = index % 2 == 1`) in a `LazyColumn` and add an `OreScrollbar` / `OreHorizontalScrollbar` (pass `style = OreScrollbarStyle.Minimal` for the default quiet recessed bar, or `OreScrollbarStyle.Classic` for the beveled Ore keycap scrollbar; horizontal scrollables also support `Shift + wheel`). For multi-column datasets, compose `OreDataTable` (lightweight base table), `OreSingleSelectDataTable` (built-in `OreRadioButton` selection column), or `OreMultiSelectDataTable` (checkbox selection + persistent or replace-toolbar batch bar), all sharing the same sorting and virtualized core (paired with `OrePagination` for paged slices); for path navigation, use `OreBreadcrumb`; for copyable text, use `OreCodeSnippet` (multi-line mode supports `softWrap` for horizontal scroll vs. word wrap and bounded vertical scrolling when expanded); for async states, use `OreLoading` and `OreInlineLoading`; and for text links with optional confirmation modals, use `OreLink` + `ProvideConfirmUriHandler`.

## Colors and text

- `OreTheme` supplies Ore's colors, `OreTypography`, and both bundled fonts (`OreTheme.fonts.pixel` and `OreTheme.fonts.modern`); controls read a color as `OreTheme.colors[OreColors.panel]`. The colors come from the player's scheme, and `design = OreDesign("yourmod")` gives a screen schemes of its own; see [Color schemes](themes.md).
- By default (`OreFontStyle.Pixel`), text uses the bundled **Compixel** font (`compixel:font/compixel.ttf`): Monocraft for the characters it has, and GNU Unifont for the other characters of Minecraft's languages, matching Java Edition's native pixel look. For headings, cards, or screens that call for a squared modern aesthetic, switch to the second built-in font **Compixel Modern** (`compixel:font/compixel_modern.ttf`, combining Chakra Petch Medium and IBM Plex Sans SC Medium under SIL OFL-1.1) locally with `OreTheme(fontStyle = OreFontStyle.Modern)` or per-text with `OreText(..., fontFamily = OreTheme.fonts.modern)`.
- `OreSlot` is an 18 dp slot cell with a 16 dp content pocket; wrap contiguous grids in `OreSlotGroup` for a borderless carved bay with crisp 2 dp (`1 dp + 1 dp`) gridlines at exact 18 dp Minecraft slot pitch. [Container screens](inventory.md) use it for real menu slots.

## Try every component in game

Add the development artifact to your run, launch the game and press **F8**:

```groovy
localRuntime "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}:development"
```

![The F8 component preview in Minecraft](../assets/preview-en.png)
