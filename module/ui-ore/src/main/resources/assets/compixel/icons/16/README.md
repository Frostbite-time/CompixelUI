# CompixelUI `icons/16` Tier / `icons/16` 图标规格

## Why is this directory named `16`?

`16` denotes the **target UI content-area tier (`16×16dp`)** — such as the `16×16dp` front face of a standard `18×20dp` `OreIconButton` (where icons render at `12dp` so both the glyph and its vertical drop shadow keep crisp breathing room inside the `1dp` inner rim) and standard `16×16dp` slots.

**It does not require the SVG files themselves to use a `16×16` `viewBox`.**

The bundled SVGs use a `24×24` `viewBox` (2-unit strokes), which maps to exact integer device pixels when drawn at `12dp` across Minecraft's common GUI scales (`1×` = 12px, `2×` = 24px 1:1, `3×` = 36px with 3px strokes, `4×` = 48px).

## Replacing icons via resource packs

- Override any icon by placing a monochrome SVG at `assets/compixel/icons/16/<id>.svg` in a resource pack and reloading resources (`F3+T`).
- A valid SVG `viewBox` (`16×16`, `24×24`, `32×32`, etc.) is supported automatically. Use filled geometry; only simple `translate(...)` transforms are supported.
- Do not bake drop shadows into the SVG — CompixelUI computes and tints the vertical drop shadow dynamically for dark/light themes, button styles, and disabled states.

---

## 为什么目录命名为 `16`？

`16` 表示**目标 UI 内容区档位（`16×16dp`）**——例如标准 `18×20dp` `OreIconButton` 的 `16×16dp` 正面区域（图标按 `12dp` 绘制，让字形与垂直投影在内描边内保持清晰留白）以及标准 `16×16dp` 槽位。

**这并不要求 SVG 文件本身使用 `16×16` 的 `viewBox`。**

内置 SVG 采用 `24×24` `viewBox`（2 单位笔画），按 `12dp` 绘制时在 Minecraft 常见界面缩放下均落在整数像素上（`1×` = 12px，`2×` = 24px 1:1，`3×` = 36px 对应 3px 笔画，`4×` = 48px）。

## 通过资源包替换图标

- 在资源包的 `assets/compixel/icons/16/<id>.svg` 放入单色 SVG，按 `F3+T` 重载即可覆盖对应图标。
- 自动支持有效的 `viewBox`（如 `16×16`、`24×24`、`32×32`）。使用填充图形，变换仅支持简单的 `translate(...)`。
- 请勿在 SVG 内烘焙投影——CompixelUI 会根据深浅主题、按钮样式与禁用态动态计算垂直投影。
