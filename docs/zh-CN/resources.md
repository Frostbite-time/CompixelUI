# 图片、图标与字体

[English](../en/resources.md) · [全部指南](../README.md)

在 Compose 中可直接使用 Minecraft 资源路径加载位图、单色 SVG 矢量图标与 TTF/OTF 字体。资源按当前资源包优先级解析，在多界面和 HUD 间自动共享，按 **F3+T** 重载资源包时原地更新且不丢失输入或滚动状态。

> 下列函数可从 `dev.compixel.forge.resources` 导入（支持字符串与原生资源标识）；不依赖 Minecraft 的共享模块可从 `dev.compixel.ui.resources` 导入（接收带命名空间的字符串路径）。省略命名空间时默认解析为 `minecraft:`。

## 位图图片：`painterResource`

将图片放到 `assets/examplemod/textures/gui/logo.png`，直接按完整路径（含扩展名、不含 `assets/`）加载为标准 Compose `Painter`：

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

    // 需要平滑缩放的高清插画可显式指定 FilterQuality（默认 None 保持像素锐利）
    Image(
        painter = painterResource("examplemod:textures/gui/banner.png", filterQuality = FilterQuality.Low),
        contentDescription = "Banner",
    )
}
```

除字符串外，也接受各版本的原生资源标识：

| Minecraft | 原生资源标识 |
| --- | --- |
| 1.20.1 | `ResourceLocation("examplemod", "textures/gui/logo.png")` |
| 1.21.1 | `ResourceLocation.fromNamespaceAndPath("examplemod", "textures/gui/logo.png")` |
| 26.x | `Identifier.fromNamespaceAndPath("examplemod", "textures/gui/logo.png")` |

资源缺失或损坏时会显示紫黑棋盘占位图并记录警告，重载修复后自动恢复。

## SVG 矢量图标：`OreIcon` 与 `vectorIconResource`

![内置 50 枚像素对齐 SVG 矢量图标展厅](../assets/icons-gallery-zh-CN.png)

### 使用内置图标与自定义 SVG

`OreGlyph` 提供 50 枚覆盖导航、操作、控件、状态、安全与文件的内置 SVG 图标；也可以直接传入你模组的单色 SVG 资源路径（如 `assets/examplemod/icons/16/wrench.svg`）；使用填充图形，变换仅支持简单的 `translate(...)`：

```kotlin
import dev.compixel.forge.resources.vectorIconResource
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon

// 内置图标（自动继承前景色、垂直投影与槽位尺寸）
OreIcon(OreGlyph.Save)
OreIcon(OreGlyph.Gear, modifier = Modifier.size(16.dp), color = OreTheme.colors[OreColors.indicator])
OreIcon(OreGlyph.Star, shadowColor = Color.Transparent) // 按需关闭垂影

// 模组自定义单色 SVG 路径
OreIcon("examplemod:icons/16/wrench.svg")

// 或手动加载为 VectorIcon
val wrench = vectorIconResource("examplemod:icons/16/wrench.svg")
```

若只需在代码中内联简单 16×16 像素图案，也可使用 `OrePixelArt` 配合 `OreIcon(art)`。

### 资源包覆写内置图标

全部 50 枚内置图标均通过资源包栈加载，路径为 `assets/compixel/icons/16/<iconId>.svg`。资源包放入同名 SVG 并按 **F3+T** 即可覆盖：

- **导航（12）**：`arrow-up`、`arrow-right`、`arrow-down`、`arrow-left`、`chevron-up`、`chevron-right`、`chevron-down`、`chevron-left`、`menu`、`overflow-horizontal`、`overflow-vertical`、`home`
- **基础操作（11）**：`add`、`subtract`、`close`、`checkmark`、`search`、`edit`、`delete`、`copy`、`undo`、`redo`、`renew`
- **控件与窗口（9）**：`settings`、`settings-adjust`、`filter`、`sort`、`play`、`pause`、`stop`、`maximize`、`minimize`
- **状态反馈（5）**：`checkmark-outline`、`information`、`error`、`warning`、`help`
- **开关与安全（7）**：`locked`、`unlocked`、`view`、`view-off`、`pin`、`bookmark`、`star`
- **文件与数据（6）**：`folder`、`document`、`save`、`download`、`upload`、`link`

## 内置像素字体与自定义字体

Ore 默认使用 **Compixel** 像素字体。要替换它，请将有效的 TTF 或 OTF 文件放在资源包的 `assets/compixel/font/compixel.ttf`，保留这个文件名，启用资源包后按 **F3+T**。Ore 直接读取字体文件，无需修改 Minecraft 的 `font/*.json`。文件缺失或损坏时，Ore 会回退到内置像素字体。

最后一个界面关闭后，Ore 会保留默认字体，直到下一次资源重载。重载后首次使用时才会重新读取当前资源包。通过 `fontResource` 加载的其他字体默认在最后一个使用者关闭时从资源缓存中移除。

![Minecraft 中的 Compixel 像素字体](../assets/font-pixel-zh-CN.png)

`OreTheme.fontFamily` 返回当前资源包生效后的字体。`OreTypography` 中未指定 `fontFamily` 的样式会自动使用它。要单独为一段文字指定字体，可以用 `fontResource` 加载自己的资源：

```kotlin
import dev.compixel.forge.resources.fontResource

val mono = fontResource("examplemod:font/terminal.ttf", fallback = OreTheme.fontFamily)
OreText("SYS-OK 0x4F2A", fontFamily = mono)
```

`fontResource` 返回标准 Compose `FontFamily`，文件缺失或损坏时自动回退到 `fallback`（默认 `FontFamily.Default`）。

## 扩展：自定义资源类型

如果希望把模组自己的文本或二进制资源也纳入同一套共享缓存与 `F3+T` 热重载，可定义一个稳定的 `ResourceType<T>` 单例，通过 `LocalResources.current` 读取：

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
