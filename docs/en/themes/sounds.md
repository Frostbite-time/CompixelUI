# Sound schemes

[简体中文](../../zh-CN/themes/sounds.md) · [All guides](../../README.md) · [Color schemes](colors.md)

CompixelUI's UI sound system mirrors its color system: built-in controls play semantic sound roles that can be customized via resource packs (including direct `.ogg` / `.wav` files), overridden for a UI subtree, or customized/muted per control.

## `OreSounds` roles & built-in schemes

`OreSounds` defines 1 base role and 7 derived roles, all defaulting to Minecraft's button click (`minecraft:ui.button.click`, `volume = 0.25`, `pitch = 1.0`):

| Key | Group | Kind | Used by |
| --- | --- | --- | --- |
| `click` | `general` | Base role | Baseline click sound; overriding it cascades to all derived roles not explicitly set |
| `button` | `actions` | Derived from `click` | `OreButton`, `OreIconButton`, `OreMenuButton` / `OreSplitButton` trigger buttons, `OreLink`, `OreToggletip`, `OreCodeSnippet` copy button |
| `toggle` | `selection` | Derived from `click` | `OreCheckbox`, `OreSwitch`, `OreRadioButton`, `OreSegmentedButton`, `OreChip` |
| `tab` | `navigation` | Derived from `click` | `OreTab`, `OreNavigationRailItem`, `OreBreadcrumb`, data table sort headers, pagination |
| `item` | `navigation` | Derived from `click` | `OreListItem`, `OreTreeView`, `OreCard`, data table row clicks |
| `menu` | `overlay` | Derived from `click` | `OreMenu`, `OreMenuItem`, `OreSelect`, `OreMenuButton` |
| `section` | `layout` | Derived from `click` | `OreSection` collapsible headers |
| `step` | `input` | Derived from `click` | Stepped `OreSlider`, `OreIntField` / `OreLongField` / `OreDoubleField` stepper buttons |

`OreSounds` ships with two built-in schemes:

- **`default`**: all roles play `minecraft:ui.button.click`.
- **`silent`**: sets `click` to `SoundSpec.None`, muting every derived role.

## Customizing via resource packs

Resource packs and modpacks can replace UI sounds without writing code. Pressing `F3+T` reloads changes live.

### Directory layout

```text
assets/<namespace>/compixel/
├── sounds.json                 # Optional: default scheme and order
└── sounds/
    ├── default.json            # Override the default scheme
    └── mechanical.json         # Add a new custom sound scheme
```

The default `OreDesign()` reads from the `compixel` namespace; `OreDesign("examplemod")` reads from `assets/examplemod/compixel/sounds/`.

### Sound scheme file (`sounds/<name>.json`)

```json
{
  "format": 1,
  "name": "Mechanical",
  "extends": "default",
  "sounds": {
    "click": "minecraft:block.lever.click",
    "button": {
      "id": "examplemod:sounds/ui/keycap.ogg",
      "volume": 0.4,
      "pitch": 1.05
    },
    "toggle": {
      "id": "examplemod:audio/switch.wav",
      "volume": 0.35,
      "pitch": 1.0
    },
    "item": null
  }
}
```

Each role accepts three forms:

1. **String**: a sound event ID or audio asset path (`volume` defaults to `0.25`, `pitch` to `1.0`).
2. **Object**: `{ "id": "...", "volume": 0.25, "pitch": 1.0 }` (`volume` in `0.0..1.0`, `pitch` in `0.5..2.0`).
3. **Mute**: `null`, `""`, or `"none"`.

Use `assets/<namespace>/compixel/sounds.json` to pick the default scheme:

```json
{
  "format": 1,
  "default": "mechanical",
  "order": ["mechanical", "default", "silent"]
}
```

### Supported audio sources

All UI sounds respect the player's master volume and accept three formats:

| Example | Source kind | Notes |
| --- | --- | --- |
| `"minecraft:ui.button.click"` or `"examplemod:ui.confirm"` | Vanilla sound event ID | Inherits random variants and pitch rules from vanilla `sounds.json` |
| `"examplemod:sounds/ui/click.ogg"` | Direct `.ogg` under `sounds/` | Low-latency static cache, ideal for frequent clicks |
| `"examplemod:audio/click.ogg"` or `"examplemod:audio/click.wav"` | Direct `.ogg` / `.wav` asset | Drop audio files into a resource pack without editing `sounds.json` |

Missing or unreadable files log a single warning and fail silently without interrupting UI interaction; reloading resource packs retries them.

## Code overrides & custom playback

### 1. Subtree overrides

Use `OreTheme.sounds.with(...)` to override specific roles while inheriting the active resource-pack scheme (overriding `OreSounds.click` cascades to all derived roles not explicitly overridden):

```kotlin
val customSounds = OreTheme.sounds.with(
    OreSounds.button to SoundSpec("minecraft:ui.button.click", volume = 0.3f, pitch = 1.2f),
    OreSounds.toggle to SoundSpec("minecraft:block.note_block.hat", volume = 0.2f, pitch = 1.4f),
)

OreTheme(sounds = customSounds) {
    // Controls in this subtree use the overridden sounds
}
```

You can also apply the built-in silent preset directly: `OreTheme(sounds = OreSounds.scheme("silent")) { ... }`.

### 2. Per-control override or mute

Every interactive `ui-ore` widget and `OreMenuItem` exposes a `sound: SoundSpec` parameter:

```kotlin
OreButton("Forge", onClick = {}, sound = SoundSpec("minecraft:block.anvil.use", volume = 0.25f, pitch = 1.1f))
OreButton("Silent", onClick = {}, sound = SoundSpec.None)
```

### 3. Playing sounds in custom components

Read `LocalSoundPlayer.current` to trigger a theme role or custom `SoundSpec`:

```kotlin
val soundPlayer = LocalSoundPlayer.current
val sounds = OreTheme.sounds

Box(Modifier.clickable { soundPlayer.play(sounds, OreSounds.item) })
```

Duplicate sounds triggered within the same click event are deduplicated automatically to avoid harsh stacking in nested clickable areas.

### 4. Custom `SoundSchema`

When building a custom `UiDesign`, declare a `SoundSchema` and `SoundSchemeOwner` just like `ColorSchema` and expose it via `UiDesign.soundOwner`:

```kotlin
object TerminalSounds : SoundSchema("terminal") {
    val click = sound("click", "general", SoundSpec.DefaultClick)
    val confirm = derived("confirm", "actions", click) { it[click].copy(pitch = 1.15f) }
    val alert = sound("alert", "status", SoundSpec("minecraft:block.note_block.pling", volume = 0.3f, pitch = 0.8f))
}
```

Call `soundOwner.sounds()` inside `UiDesign.Decorate` to get resource-pack loading and `F3+T` reloading automatically.
