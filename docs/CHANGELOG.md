# CompixelUI 0.3.2

All six Minecraft adapters include Ore numeric stepper modifier support and opt-in outside-press focus clearing.

- **Minecraft 26.4.1 compatibility**: widened the `compixel-neoforge-26.4` Minecraft version range to `[26.4,26.5)` and updated its development target to NeoForge `26.4.1.4-beta`, so the same archive runs on both Minecraft `26.4` and `26.4.1` (still requiring NeoForge `26.4.0.16-beta` or newer).
- **Numeric stepper click modifiers**: the `−` and `+` buttons in [Ore UI](https://github.com/Frostbite-time/CompixelUI/blob/main/docs/en/ore-ui.md) number editors (`OreIntField`, `OreLongField`, `OreDoubleField`) now apply `Shift` (`shiftStep`) and `Ctrl`/`Cmd` (`controlStep`) step multipliers on click, matching keyboard arrow and scroll-wheel behavior.
- **Opt-in outside-press focus control**: added `Modifier.clearFocusOnOutsidePress()` and `Modifier.keepFocusOnPress()` in `dev.compixel.ui` (coordinated automatically by `UiSession` / `OutsidePressFocusHost`). Controls without `clearFocusOnOutsidePress()` keep existing focus-retention behavior unchanged; marked controls clear focus on outside presses while preserving focus on `keepFocusOnPress()` actions and transferring focus cleanly to other inputs.
