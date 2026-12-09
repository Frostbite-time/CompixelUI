# Ore UI

[English](../en/ore-ui.md) · [全部指南](../README.md)

Ore UI 是 CompixelUI 的 Minecraft 风格组件集：像素字体、立体按钮、内嵌输入框和深色石质面板。CompixelUI 的界面会自动套用它的主题，标准的 Compose 布局、状态和修饰符照常使用。

和其他 Compose 组件一样，控件接收值和回调，状态由你的代码持有。

## 组件一览

下列包都位于 `dev.compixel.ui.ore` 之下。

| 包 | 组件 |
| --- | --- |
| `layout` | `OreScreen`、`OrePanel`、`OreSurface`、`OreCard`、`OreToolbar`、`OreSection`、`OreDivider`、`OreVerticalDivider` |
| `display` | `OreText`、`OreIcon`、`OreGlyph`、`OreBadge`、`OreCallout`、`OreProgressBar`、`OreCodeSnippet`、`OreLoading`、`OreInlineLoading`、`OreDataTable`、`OreSingleSelectDataTable`、`OreMultiSelectDataTable` |
| `button` | `OreButton`、`OreIconButton`、`OreMenuButton`、`OreSplitButton` |
| `input` | `OreTextField`、`OreIntField`、`OreLongField`、`OreDoubleField`、`OreSlider`、`OreColorPicker` |
| `selection` | `OreCheckbox`、`OreSwitch`、`OreRadioButton`、`OreSegmentedButton`、`OreSelect`、`OreChip`、`OreChipGroup` |
| `navigation` | `OreTab`、`OreTabRow`、`OreNavigationRail`、`OreNavigationRailItem`、`OreListItem`、`OreTreeView`、`OreLink`、`OreBreadcrumb`、`OrePagination` |
| `scroll` | `OreScrollbar`、`OreHorizontalScrollbar`、`OreScrollbarStyle`、`OreScrollTrack`、`OreHorizontalScrollTrack` |
| `overlay` | `OreMenu`、`OreContextMenuArea`、`OreTextContextMenu`、`OreTooltip`、`OrePopover`、`OreToggletip`、`OreDialog`、`OreConfirmLinkDialog`、`ProvideConfirmUriHandler`、`OreWindow` |
| `inventory` | `OreSlot`、`OreSlotGroup`、`OreSlotAmount` |
| `theme` | `OreTheme`、`OreColors`、`OreSounds`、`OreTypography`、`OreFonts`、`OreFontStyle`、`OreMetrics`、`OreDesign` |
| `editor` | `OreColorEditor` |

## 屏幕与标题栏

`OreScreen` 提供居中、尺寸限制和背景蒙层，内部用 `OrePanel` 绘制面板。两者都可以通过 `showTitleBar = false` 隐藏内置标题栏：

```kotlin
OreScreen(
    title = "仓储",
    showTitleBar = false,
    footer = { OreButton("关闭", onClick = onClose) },
) {
    // 自定义标题、工具栏或其他内容
    OreText("仓储内容")
}
```

隐藏标题栏后，标题、关闭按钮和分隔条腾出的空间都归内容使用；面板边框、内边距和 footer 保留。关闭按钮可以像上例一样放在 footer，或放进自己的工具栏。

## 按钮与输入

![包含文本框、滑块、复选框、开关和按钮的设置表单](../assets/ore-controls-zh-CN.png)

```kotlin
@Composable
fun ControlsExample() {
    var name by remember { mutableStateOf("Steve") }
    var volume by remember { mutableFloatStateOf(0.7f) }
    var subtitles by remember { mutableStateOf(true) }
    var music by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OreTextField(name, { name = it }, label = "玩家名称")
        OreText("音量")
        OreSlider(volume, { volume = it })
        OreCheckbox(subtitles, { subtitles = it }, label = "显示字幕")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OreSwitch(music, { music = it })
            OreText("音乐")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OreButton("保存", onClick = {}, style = OreButtonStyle.Primary)
            OreButton("取消", onClick = {})
            OreIconButton("删除", onClick = {}, style = OreButtonStyle.Danger) { OreIcon(OreGlyph.Trash) }
        }
    }
}
```

- 按钮样式有 `Secondary`（默认）、`Primary`、`Warning`、`Danger`、`Outlined`、`Ghost`、`InlinePrimary` 和 `InlineTonal`。主视觉操作样式（`Primary`、`Warning`、`Danger`、`InlinePrimary`）会自动附加与底座同色系的 1 dp 硬投影。
- `OreTextField` 提供基于 `TextFieldState` 的主重载（推荐在 Compose 1.13+ 中优先使用），同时保留受控 `value: String` 便捷重载。
- `OreIntField`、`OreLongField` 和 `OreDoubleField` 把数值限制在范围内，可用方向键和鼠标滚轮步进，按住 Shift 或 Ctrl（macOS 上为 Cmd）步长更大。
- `OreColorPicker` 编辑 `Color`：拖动色板和滑条，或直接输入十六进制颜色。
- 所有复合组件的图标槽均接受 `@Composable () -> Unit`（而非绑定枚举），自动向下传递前景色（`OreTheme.contentColor`）、语义垂影色与推荐尺寸。`OreIcon` 统一支持 5 种来源：内置 `OreGlyph` 枚举、外部 SVG 资源路径（`OreIcon("mymod:icons/16/foo.svg")`）、预解析 `VectorIcon`、16×16 字符点阵 `OrePixelArt`，以及位图 `Painter`（`OreIcon(painterResource("mymod:textures/gui/foo.png"))`，单色遮罩可传 `tint = OreTheme.contentColor` 自动继承着色与垂影）。

## 选择

![共享同一选项的组合按钮、下拉框和单选框](../assets/ore-choices-zh-CN.png)

```kotlin
@Composable
fun DifficultyOptions() {
    val options = listOf("和平", "简单", "普通", "困难")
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

`OreChipGroup` 将多个多选 `OreChip` 组合在同一内凹槽与 1 px 细竖缝内（与 `OreSegmentedButton`、`OreIntField` 保持统一视觉语法）。`OreCheckbox` 也接受 `ToggleableState`，可以做出带"部分选中"状态的全选框。

## 菜单

![从按钮打开的操作菜单](../assets/ore-menu-zh-CN.png)

```kotlin
@Composable
fun ActionMenu() {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OreButton("操作", onClick = { expanded = true })
        OreMenu(expanded, { expanded = false }, listOf(
            OreMenuItem("copy", "复制", icon = { OreIcon(OreGlyph.Copy) }, shortcut = "Ctrl+C") {},
            OreMenuItem("rename", "重命名", icon = { OreIcon(OreGlyph.Pencil) }) {},
            OreMenuItem("share", "分享", enabled = false) {},
            OreMenuItem("remove", "删除", icon = { OreIcon(OreGlyph.Trash) }, danger = true, dividerBefore = true) {},
        ))
    }
}
```

菜单和触发它的按钮放在同一个 `Box` 里，或直接使用内置托管展开态的 `OreMenuButton` 与连体拆分组合按钮 `OreSplitButton`。`OreContextMenuArea(items) { … }` 用右键打开同样的菜单。两者都支持方向键、回车和 Esc。快捷键文字只是显示用，按键绑定需要自己注册；Ctrl 类快捷键用 `isCtrlOrCmdPressed` 判断，macOS 上会换成 Cmd。

菜单与 `OreTooltip` 共享轻盈扁平的临时弹出层视觉（2 dp 轻微圆角以区别于常驻方形界面、1 px 极细轮廓线、单层柔和底影、无斑马纹）。设置 `dividerBefore = true` 可用 1 px 分割线区分命令组，标记 `danger = true` 的危险操作会在悬停/聚焦时切换为醒目的实心危险底色。菜单打开时默认不预高亮任何选项（`initialIndex = -1`），仅在悬停或方向键导航时高亮；选择框的下拉菜单会用对勾和左侧指示条标示当前已选项，并与选择框同宽。

## 提示

![从提示内部再打开第二层提示](../assets/ore-tooltips-zh-CN.png)

```kotlin
@Composable
fun MendingHint() {
    OreTooltip(tooltip = {
        OreText("经验修补", style = OreTheme.typography.title)
        OreText("用经验修复这件物品。")
        OreTooltip(tooltip = {
            OreText("拾取的经验球会先用于修复物品，而不是提升等级。")
        }) {
            OreText("如何生效？→")
        }
    }) {
        OreButton("经验修补", onClick = {}, style = OreButtonStyle.Secondary)
    }
}
```

默认的 `OreTooltipMode.Delayed` 在指针移入时立即显示；保持不动，等绿色进度线走完（`lockDelayMillis`，默认 600 毫秒）提示就会锁定，之后可以移入提示中点击按钮或打开下一层。锁定后，`exitDelayMillis`（默认 350 毫秒）为跨越间隙提供保留时间。提示里可以放任何可组合项，包括物品图标。

只需跟随父组件显示的提示，使用 `OreTooltipMode.Immediate`：

```kotlin
OreTooltip("刷新列表", mode = OreTooltipMode.Immediate) {
    OreButton("刷新", onClick = { refresh() })
}
```

立即模式的提示在指针移入时显示，指针一离开触发控件就关闭，不会锁定。`OreIconButton` 的操作说明就用这种提示。需要点击弹出并承载交互表单/滑块时使用 `OrePopover`；需要点击问号图标展开常驻说明气泡时使用 `OreToggletip`。

## 窗口与对话框

![浮在页面上的窗口](../assets/ore-window-zh-CN.png)

```kotlin
@Composable
fun WindowExample() {
    var open by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxSize()) {
        OreButton("打开详情", onClick = { open = true })
        if (open) OreWindow("详情", onClose = { open = false }) {
            OreText("拖动标题栏移动，拖动边缘或四角调整大小。")
        }
    }
}
```

窗口停留在所在的 `Box` 内，周围的页面仍可操作。需要玩家先作答才能继续时，改用 `OreDialog`。

## 树形与列表

![展开两级并选中一行的树形列表](../assets/ore-tree-zh-CN.png)

```kotlin
@Composable
fun SettingsTree() {
    val nodes = listOf(
        OreTreeNode("world", "世界", listOf(
            OreTreeNode("general", "常规"),
            OreTreeNode("render", "渲染", listOf(
                OreTreeNode("lighting", "光照"),
                OreTreeNode("particles", "粒子"),
            )),
        )),
        OreTreeNode("packs", "资源包"),
    )
    var selected by remember { mutableStateOf<String?>("lighting") }
    var expanded by remember { mutableStateOf(setOf("world", "render")) }
    OreTreeView(nodes, selected, { selected = it }, expanded,
        { id, open -> expanded = if (open) expanded + id else expanded - id })
}
```

树的行按需创建，上万个条目也能流畅滚动；传入 `striped = true` 可开启柔和斑马纹。普通列表可以把 `OreListItem`（留空 `onClick = null` 即为只读行，可选 `striped = index % 2 == 1`）放进 `LazyColumn`，再配一个 `OreScrollbar` / `OreHorizontalScrollbar`（默认 `OreScrollbarStyle.Minimal` 为简约凹槽样式，也可切为经典倒角 Ore 风格的 `OreScrollbarStyle.Classic`，横向容器自动支持 `Shift + 滚轮` 滚动）。多列数据表按组合提供基础表 `OreDataTable`、内置单选框列的 `OreSingleSelectDataTable` 与内置多选复选框+常驻批量操作栏的 `OreMultiSelectDataTable`（共享同一排序/虚拟化内核，可配 `OrePagination` 分页）；层级路径用 `OreBreadcrumb`，代码一键复制用 `OreCodeSnippet`（多行模式支持 `softWrap` 切换横向滚动/自动换行与展开后定高纵向滚动），加载态用 `OreLoading` / `OreInlineLoading`，纯文本外链与确认框用 `OreLink` + `ProvideConfirmUriHandler`。

## 配色与文字

- `OreTheme` 提供 Ore 的颜色、`OreTypography` 以及两套内置字体（`OreTheme.fonts.pixel` 与 `OreTheme.fonts.modern`），控件用 `OreTheme.colors[OreColors.panel]` 读取颜色。颜色来自玩家选择的配色，传入 `design = OreDesign("yourmod")` 的界面有自己的配色；详见[配色](themes.md)。
- 默认（`OreFontStyle.Pixel`）使用内置的 **Compixel** 像素字体（`compixel:font/compixel.ttf`，Monocraft + GNU Unifont），贴合 Minecraft Java 版原生像素观感。在需要展现现代化、硬朗方角风格的标题或页面中，可通过 `OreTheme(fontStyle = OreFontStyle.Modern)` 或单个文本的 `OreText(..., fontFamily = OreTheme.fonts.modern)` 按需切换为内置的 **Compixel Modern** 字体（`compixel:font/compixel_modern.ttf`，由 Chakra Petch Medium 与 IBM Plex Sans SC Medium 合并而成，SIL OFL-1.1 许可）。
- `OreSlot` 是 18 dp 的槽位单元，内容区 16 dp；成片网格套入 `OreSlotGroup` 后自动呈现无多余黑框的内凹托盘，相邻槽位之间保持清晰的 2 dp（`1 dp + 1 dp`）槽缝并严格贴合原版 18 dp 步距。[容器界面](inventory.md)用它显示真实的菜单槽位。

## 在游戏中试用全部组件

把开发产物加入运行配置，启动游戏后按 **F8**：

```groovy
localRuntime "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}:development"
```

![游戏中的 F8 组件预览](../assets/preview-zh-CN.png)
