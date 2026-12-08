# CompixelUI `icons/16` Tier

## Why is this directory named `16`?

`16` denotes the **target UI content-area tier (`16×16dp`)** — such as the `16×16dp` front face of a standard `18×20dp` `OreIconButton` (where icons render at `12dp` so both the glyph and its vertical drop shadow keep crisp breathing room inside the `1dp` inner rim) and standard `16×16dp` slots.

**It does not require the SVG files themselves to use a `16×16` `viewBox`.**

The bundled SVGs use a `24×24` `viewBox` (2-unit strokes), which maps to exact integer device pixels when drawn at `12dp` across Minecraft's common GUI scales (`1×` = 12px, `2×` = 24px 1:1, `3×` = 36px with 3px strokes, `4×` = 48px).

## Replacing icons via resource packs

- Override any icon by placing a monochrome SVG at `assets/compixel/icons/16/<id>.svg` in a resource pack and reloading resources (`F3+T`).
- Any valid SVG `viewBox` (`16×16`, `24×24`, `32×32`, or arbitrary curved vectors) is supported automatically.
- Do not bake drop shadows into the SVG — CompixelUI computes and tints the vertical drop shadow dynamically for dark/light themes, button styles, and disabled states.
