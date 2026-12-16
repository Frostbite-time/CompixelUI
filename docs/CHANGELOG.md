# CompixelUI 0.3.1

All six Minecraft adapters now handle [popup and dialog input](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/overlays.md) before underlying controls and inventory slots.

- Closing a popup with a click no longer closes a dialog underneath on release.
- Dialogs protect the whole container. Non-modal panels protect the area they cover, including empty space.
- Screens intercept covered clicks, scrolling and native tooltips without moving JEI entries. Focused overlays take priority over inventory shortcuts.
- [Container screens](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/inventory.md) no longer need a manual slot toggle for standard overlays. Existing explicit slot restrictions still apply.

## CompixelUI 0.3.0

CompixelUI 0.3.0 was published only to Maven. Since there was no separate player release, the 0.3.1 notes include the changes from 0.3.0 below for players upgrading from 0.2.0.

Version 0.3.0 supported Forge 1.20.1 and NeoForge 1.21.1, 26.1.2, 26.2, 26.3 and 26.4, with both OpenGL and Vulkan support on 26.2–26.4.

### What's new since 0.2.0

- **Minecraft 26.4 & updated loader support**: added the NeoForge 26.4 adapter (`compixel-neoforge-26.4`, OpenGL and Vulkan, minimum NeoForge `26.4.0.16-beta`), refreshed all NeoForge adapters to the latest upstream builds (`21.1.268`, `26.1.2.130`, `26.2.0.95`, `26.3.0.119`, `26.4.0.31-beta`), and raised the minimum NeoForge version on 26.2 to `26.2.0.6-beta`.
- **Compose 1.13.0, Skiko 0.156.1 & unified runtime (`1.4.0`)**: upgraded to Compose Multiplatform `1.13.0` and upstream Skiko `0.156.1`, replacing the separate `compixel-runtime-standard` and `compixel-runtime-vulkan` bundles with a single `compixel-runtime` (`1.4.0`) bundle across all targets.
- **Redesigned Ore UI, SVG vector icons & 4-page color editor**: overhauled `ui-ore` and the in-game F8 showcase with an expanded control set (accordion, breadcrumb, callout, code snippet, color picker, context menus, data tables & pagination, icon/menu buttons, navigation rail, number editors, popovers, segmented buttons, selects, tree view and floating windows), 50 resource-pack-overridable pixel-aligned SVG vector icons (`OreGlyph` / `OreIcon` / `vectorIconResource`), refined pixel-font alignment and icon shadows, and a 4-page sliding preview carousel in the in-game color editor. See [Ore UI](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/ore-ui.md) and [Images, icons & fonts](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/resources.md).
- **Sound schemes & external URI handling**: added resource-pack-overridable UI sound schemes (`SoundSchema`, `SoundSchemes`, `LocalSoundSchemes`, `LocalSoundPlayer`) with `F3+T` live reload, and wired Compose's `LocalUriHandler` through `ComposeScreen.openUri` with confirmation dialogs. See [Sound schemes](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes/sounds.md).
- **Split overlay compositing & animation-mod compatibility**: moved Compose `Popup` and `Dialog` layers onto `PlatformLayersComposeScene` with an on-demand overlay texture submitted at `LOWEST` priority in `ScreenEvent.Render.Post` so popups, tooltips and dialogs composite above third-party screen overlays (such as JEI/REI/EMI). Screen frame preparation now runs in `ScreenEvent.Render.Pre` so screen animation mods do not corrupt cached native images. See [Custom overlays](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/overlays.md).
- **Keyboard focus bridge & dynamic pointer cursors**: bridged Compose focus to Minecraft's `Screen.getFocused()` for clean interoperability with native widgets and recipe viewers while keeping IME and inventory-shortcut suppression active only during text input; added dynamic native pointer cursors on Minecraft 26.x (`UiCursors` and Ore semantic cursors).
- **Container slot count formatting & rendering improvements**: separated slot count labels from item icons, added `SlotAmountFormatter` (`K`/`M`/`G`/`T`/`P`/`E` abbreviation by default) and `OreSlotAmountSize.Compact` for dense grids, aligned slot input/hover outlines across all adapters, and improved `OreSlot` layout and font caching. See [Container screens](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/inventory.md).
- **Development HotSwap live reload**: interactive `runClient` and `:desktop:run` sessions now attach a lightweight development-only JVM HotSwap agent so IntelliJ IDEA class reloads recompose active Compose screens in place. See [Contributing](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/contributing.md).

### Migrating from 0.2.0

- **Gradle dependencies & mod metadata**:
  - Update your CompixelUI dependency to `0.3.0` and set the `compixel` dependency `versionRange` in `mods.toml` / `neoforge.mods.toml` to `[0.3.0,)`.
  - Declare `org.jetbrains.kotlin:kotlin-stdlib`, `kotlinx-coroutines-core-jvm` and `kotlinx-serialization-core-jvm` explicitly on `compileOnly` (in addition to your development runtime classpath), and remove any direct references to the old `compixel-runtime-standard` / `compixel-runtime-vulkan` coordinates in favor of `compixel-runtime` (`1.4.0`). See [Getting started](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/getting-started.md) and [Compatibility](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/compatibility.md).
- **Color & sound scheme APIs (`ui-core` / `host`)**:
  - Update renamed color-scheme types and locals: `SchemeOwner` → `ColorSchemeOwner`, `SchemeCatalog` → `ColorSchemeCatalog`, `Schemes` → `ColorSchemes`, `LocalSchemes` → `LocalColorSchemes`, `SchemeStore` → `ColorSchemeStore`, and `UiDesign.owner` → `UiDesign.colorOwner` (with an optional `UiDesign.soundOwner`).
  - `UiFeedback` and `LocalUiFeedback` were removed in favor of `SoundSchema`, `SoundSchemes` and `LocalSoundPlayer`. See [Color schemes](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes/colors.md) and [Sound schemes](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/themes/sounds.md).
- **Container slots & counts**:
  - `compactAmount` was removed from `MenuSlotVisual` and `MenuSlotState`; pass a single formatted string in `amount`. `VanillaMenuSlotAdapter` now uses `SlotAmountFormatter.Default` (compact suffixes); pass `SlotAmountFormatter.Plain` if you prefer raw numbers, and use `amountSize = OreSlotAmountSize.Compact` for dense storage grids. When supplying custom `ItemIcon` snapshots alongside `OreSlot(amount = ...)`, set the stack count to `1` to avoid duplicate count text. See [Container screens](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/inventory.md).
- **Ore UI components (`dev.compixel.ui.ore`)**:
  - Because `ui-ore` underwent a full redesign in 0.3.0 (controls, signatures and color tokens), refer directly to the updated [Ore UI guide](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/ore-ui.md) and the F8 showcase when updating existing Ore screens.
- **Porting to Minecraft 26.4**:
  - Register menu screens with `DependentDeferredRegister.createMenuScreens(...)` instead of `RegisterMenuScreensEvent`, and register HUD layers with `RegisterHudLayersEvent` / `HudLayer` instead of `RegisterGuiLayersEvent` / `GuiLayer`. See [Compatibility](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/compatibility.md).
