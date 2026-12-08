# 配色

[English](../en/themes.md) · [全部指南](../README.md)

CompixelUI 界面的颜色来自配色。玩家可以在游戏里切换配色、修改任意颜色，资源包和整合包用 JSON 文件增加或修改配色。

颜色归各个模组所有：同一个模组的所有界面共用一份配色列表。直接使用 Ore 风格的界面用 CompixelUI 自己的列表，命名空间是 `compixel`。见[模组开发者](#模组开发者)。

## 内置配色

Ore 自带两套内置配色：

| 配色 | 外观 |
| --- | --- |
| 默认（深色） | 冷炭靛石面板（`#2D2F3C`）、无外框深凹槽（`#242631`）、沉稳板岩灰次按钮、赛特斯蓝主操作按钮 |
| 浅色 | 经典 Minecraft 原版 `#C6C6C6` 面板、`#B0B0B0` 凹槽、`#8B8B8B` 物品槽、祖母绿主按钮与干净中性选中行 |

![浅色配色下的 Ore 控件](../assets/ore-light.png)

以自己的名义使用 Ore 风格的模组，在自己的配色之外也提供这两套。

## 在游戏中修改颜色

各个模组决定从哪里打开颜色编辑器，例如标题栏上的调色板按钮。CompixelUI 自己的配色从模组列表里 CompixelUI 的**配置**按钮打开。编辑器在模组界面的预览旁列出它的颜色：

1. 在顶部选择配色。
2. 在列表里选一个颜色，用取色器修改。
3. **恢复**把选中的颜色还原为配色自己的颜色，**全部恢复**还原这套配色里改过的所有颜色。

跟随其他颜色的颜色，例如按钮的悬停色，列在**跟随其他颜色的色调**下，随所跟随的颜色变化。自己改过之后，它就保持你的颜色，直到恢复。

你的选择保存在 `config/compixel-colors.json` 里，叠加在所有资源包之上。

### 导出给资源包或整合包

**导出**会把你的颜色写成 `resourcepacks` 文件夹里的一个资源包文件夹，以你填写的名称命名：

| 选项 | 导出的资源包 |
| --- | --- |
| 覆盖「*某配色*」 | 把这套配色改成你的颜色。 |
| 另存为新配色 | 增加一套以这个名称命名的配色：从当前配色开始，带上你的颜色。 |
| 设为默认配色 | 同时把导出的配色设为玩家自己选择之前使用的配色。 |

启用这个资源包即可使用，也可以分享出去或放进整合包。

## 编写配色文件

配色是资源包里的一个 JSON 文件，位于 `assets/<命名空间>/compixel/schemes/<名称>.json`，命名空间就是模组 ID。名称一律小写，名称里的 `/` 对应一层子文件夹。

```text
你的资源包/
├── pack.mcmeta
└── assets/
    └── compixel/
        └── compixel/
            └── schemes/
                └── ocean.json
```

下面的文件为 CompixelUI 的界面增加一套"海洋"配色，从默认配色开始：

```json
{
  "format": 1,
  "name": "海洋",
  "extends": "default",
  "colors": {
    "panel": "#1F2A38",
    "raised": "#2A3A4E",
    "primary": "#2F7FB8"
  }
}
```

| 字段 | 必填 | 取值 | 作用 |
| --- | --- | --- | --- |
| `format` | 是 | `1` | 文件的格式版本。 |
| `name` | 否 | 名称，或语言文件里的翻译键 | 编辑器里显示的配色名；不写时显示文件名。 |
| `extends` | 否 | 同一模组的另一套配色，例如 `"default"` | 从那套配色的颜色开始。 |
| `colors` | 否 | 按名称列出的颜色 | 设置这些颜色。 |

颜色写成 `"#RRGGBB"`，或者带不透明度的 `"#RRGGBBAA"`：末两位从 `00`（完全透明）到 `FF`（完全不透明）。只写要改的颜色。

想修改已有的配色，就在资源包里放一个同名文件，例如内置浅色配色对应 `assets/compixel/compixel/schemes/light.json`。

### 跟随其他颜色的颜色

有些颜色按规则跟随别的颜色：文件改了 `primary`，主要按钮的悬停色、按下色、边框和按钮上的文字颜色都会跟着变。文件也可以直接设置这类颜色；更高优先级的资源包或玩家改了它所跟随的颜色后，它重新跟随。各个颜色跟随什么，见 [Ore 颜色名称](#ore-颜色名称)。

## 选择默认配色和顺序

`assets/<命名空间>/compixel/schemes.json` 决定玩家自己选择之前模组使用哪套配色，以及编辑器列表的顺序：

```json
{
  "format": 1,
  "default": "ocean",
  "order": ["ocean", "default", "light"]
}
```

| 字段 | 必填 | 取值 | 作用 |
| --- | --- | --- | --- |
| `format` | 是 | `1` | 文件的格式版本。 |
| `default` | 否 | 模组的一套配色 | 玩家自己选择之前使用的配色。 |
| `order` | 否 | 配色列表 | 编辑器先列出这些配色，模组的默认配色、内置配色和其他文件排在后面。 |

## 多个资源包如何叠加

一套配色的颜色按以下顺序逐层叠加：

1. 模组自己的颜色。
2. 它 `extends` 的配色（如有），按同样的方式叠加而成。
3. 内置配色自己的颜色。
4. 各个资源包里这套配色的文件：先是模组自带的那份，最后是优先级最高的资源包。
5. 玩家在颜色编辑器里的修改。

每个文件只改动自己写出的颜色。`name`、`extends` 以及 `schemes.json` 的各个字段，以设置了它的优先级最高的资源包为准。

## Ore 颜色名称

| 名称 | 出现在哪里 |
| --- | --- |
| `backdrop` | 界面后方盖住游戏画面的暗色蒙层 |
| `scrim` | 对话框后方的暗色蒙层 |
| `canvas` | 深凹槽、画布区与导航条底面 |
| `field` | 文本输入框底面 |
| `panel` | 主面板与窗口底面 |
| `raised` | 卡片、工具栏与抬起表面 |
| `hovered` | 悬停时的控件与表面 |
| `pressed` | 按下时的表面 |
| `border` | 1 dp 结构发丝边框与分隔线 |
| `frameEdge` | 外壳、按钮与输入框的 1 dp 深色外框 |
| `panelRim` | 面板外壳的 1 dp 柔和内包边 |
| `panelLedge` | 面板外壳与凸起卡片底部的立体台阶 |
| `highlight` | 90° 垂直顶光在外壳与凸起表面顶部的受光边 |
| `shadow` | 凹槽顶部的内投影与蚀刻暗缝 |
| `wellLight` | 凹槽底部的微弱反光沿 |
| `disabledEdge` | 禁用控件的边框 |
| `focus` | 扁平控件、输入框与列表的焦点环 |
| `buttonFocus` | 3D 立体键帽按钮的外圈聚焦环 |
| `rowZebra` | 列表、树与菜单的隔行斑马纹底色 |
| `rowHover` | 无边框列表、树与侧栏的悬停底色 |
| `rowSelected` | 列表、树、菜单、标签与侧栏的沉稳选中底色 |
| `text` | 正文和输入的文字 |
| `mutedText` | 次要说明、标签和占位文字 |
| `disabledText` | 禁用控件上的文字 |
| `link` | 文本超链接（`OreLink`）与面包屑溢出触发文字 |
| `primary` | 主要操作按钮、开启态开关、滑块与单选分段选中态 |
| `indicator` | 激活指示条、页签、列表/树选中条与高亮描边 |
| `secondary` | 沉稳触觉次要按钮键帽 |
| `info` | 信息横幅、信息徽章与信息态进度 |
| `success` | 成功横幅、成功徽章、复制成功边框与行内完成图标 |
| `danger` | 危险按钮、危险菜单项与错误状态 |
| `warning` | 警告操作按钮、警告徽章与提示横幅 |
| `inlineBg` / `inlineHover` / `inlineEdge` / `inlineBorder` / `inlineRim` | 行内轻按钮的各状态颜色 |
| `slot` | 物品槽底色 |
| `slotGrid` | `OreSlotGroup` 内部 2 dp（`1 dp + 1 dp`）网格分隔槽缝 |
| `slotEdge` | 槽位托盘顶部投影 |
| `slotRim` | 槽位托盘底部反光沿 |
| `slotAmount` | 物品槽上的数量 |
| `slotAmountShadow` | 物品槽数量下方一像素的投影 |
| `scrollTrack` | 无外框凹槽滚动通道 |
| `scrollThumb` | 滚动条滑块 |
| `switchTrack` / `switchOffGlyph` | 开关关闭态轨道底色与像素 `O` 图标 |
| `thumbOn` | 开关与滑块握把面色 |

下面这些颜色跟随别的颜色，直到文件或玩家设置它们：

| 名称 | 出现在哪里 | 跟随 |
| --- | --- | --- |
| `selection` | 输入框里选中的文字 | `primary` |
| `linkHover` / `linkPressed` | 链接悬停与按下状态 | `link` |
| `primaryHover` / `primaryPressed` / `primaryEdge` / `primaryHighlight` / `onPrimary` | 主按钮状态、台阶、高光与文字 | `primary` |
| `primaryContainer` / `onPrimaryContainer` | 主操作色柔和容器（扁平按钮选中态等）及其文字 | `panel`、`primary`、`indicator`、`text` |
| `onIndicator` | 绘制在 `indicator` 色块上的前景图标/文字（如 Chip 微型勾选框） | `indicator` |
| `secondaryHover` / `secondaryPressed` / `secondaryEdge` / `secondaryHighlight` / `onSecondary` | 次要按钮状态、台阶、高光与文字 | `secondary` |
| `onInfo` / `infoContainer` / `onInfoContainer` | 信息徽章前景、信息柔和容器及其文字 | `panel`、`info`、`text` |
| `onSuccess` / `successContainer` / `onSuccessContainer` | 成功徽章前景、成功柔和容器及其文字 | `panel`、`success`、`text` |
| `dangerHover` / `dangerPressed` / `dangerEdge` / `dangerHighlight` / `onDanger` | 危险按钮状态、台阶、高光与文字 | `danger` |
| `dangerContainer` / `onDangerContainer` | 错误柔和容器与高对比错误文字 | `panel`、`danger`、`text` |
| `warningHover` / `warningPressed` / `warningEdge` / `warningHighlight` / `onWarning` | 警告按钮状态、台阶、高光与白色前景 | `warning` |
| `warningContainer` / `onWarningContainer` | 警告柔和容器与警告文字 | `panel`、`warning`、`text` |
| `markedSlot` / `slotHover` / `slotHoverEdge` | 标记与悬停物品槽状态 | `slot`、`primary`、`indicator` |
| `trackEmpty` / `trackFilled` | 滑块与进度条轨道 | `switchTrack`、`primary` |
| `thumbOnHighlight` / `thumbOnLedge` | 激活握把高光与底台阶 | `thumbOn` |

## 在游戏中试用

把资源包放进游戏实例的 `resourcepacks` 文件夹并启用。改完文件后按 **F3+T** 重载：已打开的界面会直接更新颜色，并保留自己的状态。

改动没有生效时，检查：

1. 文件位于模组的命名空间下，即 `assets/<命名空间>/compixel/schemes/`。
2. 用的正是这套配色：在颜色编辑器里选中，或在 `schemes.json` 里设为默认。
3. 没有更高优先级的资源包、也没有颜色编辑器里的修改设置了同一个颜色。
4. `logs/latest.log` 里没有关于这个文件的 `Skipping` 或 `Ignoring`；有的话，后面会写明原因。

JSON 格式损坏或 `format` 不对的文件会被跳过；未知的字段或颜色、错误的取值只会单独被忽略。

## 模组开发者

### 让界面有自己的配色

界面默认使用 Ore 和 CompixelUI 的配色。写上模组的名称，它的界面就有一份自己的配色列表：

```kotlin
class StorageScreen :
    ComposeScreen(Component.literal("仓储"), design = OreDesign("examplemod")) {
    // 照常重写 Content
}
```

`ComposeMenuScreen`、`ComposeInventoryScreen` 和 `ComposeHudLayer` 同样接受 `design` 参数。想自带配色，就把文件放在 `src/main/resources/assets/examplemod/compixel/schemes/` 下，再用一个 `schemes.json` 选择默认配色和顺序。

### 打开颜色编辑器

界面提供 `LocalColorEditor`，调用它会在当前界面之上打开这个界面所用设计的颜色编辑器。HUD 层里它是 null。

```kotlin
LocalColorEditor.current?.let { openColorEditor -> OreButton("配色", openColorEditor) }
```

其他代码也可以直接打开 `ColorEditorScreen(parent, design)`。

### 声明自己的颜色

模组自己绘制的部分，请把它们的颜色声明在自己的颜色表里：

```kotlin
object StorageColors : ColorSchema("examplemod") {
    val window = color("window", "window", Color(0xE0101418))
    val text = color("text", "text", Color(0xFFF2F5F9))
    val accent = color("accent", "accent", Color(0xFF22C7F0))
    val accentHover = derived("accentHover", "accent", accent) { lerp(it[accent], Color.Black, .16f) }
}
```

- `color(key, group, default)` 声明一个颜色：它在配色文件里的名称、编辑器列出它时所在的分组，以及默认值。编辑器按声明的先后列出颜色。
- `derived(key, group, follows…) { rule }` 声明一个跟随别的颜色的颜色；规则只读取它所跟随的颜色。可选的 `default` 给它一个自己的颜色，直到它所跟随的颜色被改动。
- 编辑器从语言文件里取颜色和分组的名称：`color.examplemod.accent` 和 `color.examplemod.group.accent`，中间是颜色表的名称。

再给界面一套提供这些颜色的设计：

```kotlin
val LocalStorageColors = staticCompositionLocalOf { StorageColors.defaults }

object StorageDesign : UiDesign {
    override val colorOwner = ColorSchemeOwner("examplemod", StorageColors)

    @Composable
    override fun Decorate(content: @Composable () -> Unit) {
        val colors = colorOwner.colors()
        // 用到的 Ore 控件从你的颜色取色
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
    ComposeScreen(Component.literal("仓储"), design = StorageDesign)
```

- 用 `LocalStorageColors.current[StorageColors.accent]` 读取颜色。
- `colorOwner` 指定设计的配色文件和玩家选择所在的命名空间。它的默认配色是 `default`，没有文件定义它时就是颜色表的默认值；`ColorSchemeOwner("examplemod", StorageColors, default = "dark")` 则改从你的 `dark.json` 开始。
- `preview()` 返回给编辑器的一小块界面样例。编辑器在游戏线程调用它，所以在这里用 `ItemIcon.snapshot` 取出物品。预览最好与一个窗口差不多大：Minecraft 自动界面缩放下，1080p 屏幕留给它的高度约 230 个单位，更高的预览会滚动。
- `OreColors.values(...)` 精确设置 Ore 的颜色；其余的保持 Ore 的默认值，或跟随你设置的颜色。

`OreTheme(OreColors.scheme("light")) { … }` 使用固定颜色。Minecraft 之外的宿主通过 `LocalColorSchemes` 以 `ColorSchemes` 的形式提供配色文件和玩家选择（并通过 `LocalSoundSchemes` 以 `SoundSchemes` 的形式提供音效方案）。

## 音效主题

界面音效采用与颜色系统对称的 `SoundSchema` / `OreSounds` / `SoundSchemeOwner` / `SoundSchemes` 策略（不提供游戏内编辑页面）：

- Ore 全部音效角色（`click`、`button`、`toggle`、`tab`、`item`、`menu`、`section`、`step`）默认继承自 `click`，沿用 Minecraft 原版界面点击声（`minecraft:ui.button.click`，`volume = 0.25`、`pitch = 1.0`）。
- 资源包可在 `assets/<namespace>/compixel/sounds/<name>.json` 中覆写或扩展音效方案，并通过 `assets/<namespace>/compixel/sounds.json` 指定默认方案。每项既可填写原版/模组声音事件 ID（如 `"minecraft:block.lever.click"`），也可直接指向资源包内的 `.ogg` / `.wav` 音频路径（如 `"example:sounds/ui/click.ogg"`），写 `null` 或 `"none"` 表示静音，或用 `{ "id": "...", "volume": 0.3, "pitch": 1.1 }` 精细调节。按 `F3+T` 重载资源包会原地生效。
- 作用域内默认继承当前主题音效，可用 `OreTheme(sounds = OreTheme.sounds.with(OreSounds.click to customSound)) { … }` 或 `OreTheme(sounds = OreSounds.scheme("silent")) { … }` 局部覆写；单个控件也支持直接传 `sound = ...`（默认取当前 `OreTheme.sounds` 对应角色，传 `SoundSpec.None` 可单独静音）。
- 自定义控件通过 `LocalSoundPlayer.current.play(sound)` 播放音效；外链跳转使用 Compose 标准的 `LocalUriHandler.current.openUri(url)`，Minecraft 适配器默认委托原版接口（1.20.1–26.2 为 `Util.getPlatform().openUri`，26.3+ 为 `Blaze3D.openUri`），并支持在界面（覆写 `openUri(uri: String)`）或子树（`CompositionLocalProvider(LocalUriHandler provides ...)`）自定义处理者。
