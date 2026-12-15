# Ore UI

[English](../en/ore-ui.md) · [全部指南](../README.md)

`ui-ore` 是 CompixelUI 内置的 Minecraft 风格组件库。CompixelUI 界面会自动应用主题，标准 Compose 布局、状态与修饰符照常使用；控件与标准 Compose 一致，只接收状态与回调。

## 组件一览

以下包均位于 `dev.compixel.ui.ore` 下：

| 包 | 组件 |
| --- | --- |
| `layout` | `OreScreen`、`OrePanel`、`OreSurface`、`OreCard`、`OreToolbar`、`OreSection`、`OreDivider`、`OreVerticalDivider` |
| `display` | `OreText`、`OreIcon`、`OreGlyph`、`OrePixelArt`、`OreBadge`、`OreCallout`、`OreProgressBar`、`OreCodeSnippet`、`OreLoading`、`OreInlineLoading`、`OreDataTable`、`OreSingleSelectDataTable`、`OreMultiSelectDataTable` |
| `button` | `OreButton`、`OreIconButton`、`OreMenuButton`、`OreSplitButton` |
| `input` | `OreTextField`、`OreIntField`、`OreLongField`、`OreDoubleField`、`OreSlider`、`OreColorPicker` |
| `selection` | `OreCheckbox`、`OreSwitch`、`OreRadioButton`、`OreSegmentedButton`、`OreSelect`、`OreChip`、`OreChipGroup` |
| `navigation` | `OreTab`、`OreTabRow`、`OreNavigationRail`、`OreNavigationRailItem`、`OreListItem`、`OreTreeView`、`OreLink`、`OreBreadcrumb`、`OrePagination` |
| `scroll` | `OreScrollbar`、`OreHorizontalScrollbar`、`OreScrollbarStyle`、`OreScrollTrack`、`OreHorizontalScrollTrack` |
| `overlay` | `OreMenu`、`OreContextMenuArea`、`OreTextContextMenu`、`OreTooltip`、`OrePopover`、`OreToggletip`、`OreDialog`、`OreConfirmLinkDialog`、`ProvideConfirmUriHandler`、`OreWindow` |
| `inventory` | `OreSlot`、`OreSlotGroup`、`OreSlotAmount`、`OreSlotAmountSize` |
| `theme` | `OreTheme`、`OreColors`、`OreSounds`、`OreTypography`、`OreMetrics`、`OreDesign` |
| `editor` | `OreColorEditor` |

## 屏幕外壳与工作区

![包含侧边导航栏、面包屑工具栏、数据卡片、内凹列表与底栏的反应堆控制台](../assets/ore-shell-zh-CN.png)

用 `OreScreen` 搭建界面外壳（自带居中、尺寸限制、背景遮罩、标题栏与底栏；传 `showTitleBar = false` 可自定义顶部），内部组合 `OreNavigationRail`、`OreToolbar`、`OreBreadcrumb`、`OreCard` 与 `OreSurface`（`Shell` / `Raised` / `Flat` / `Outlined` / `Recessed`）划分视觉层次：

```kotlin
OreScreen(
    title = "反应堆控制台",
    maxWidth = 376.dp,
    maxHeight = 224.dp,
    leading = { OreIcon(OreGlyph.Sliders) },
    actions = { OreBadge("运行中", tone = OreTone.Success) },
    onClose = ::requestClose,
    contentPadding = PaddingValues(0.dp),
    footer = {
        OreText("主核 · 20.0 TPS", Modifier.weight(1f), color = OreTheme.colors[OreColors.mutedText])
        OreButton("导出快照", onClick = {}, style = OreButtonStyle.InlineTonal)
        OreButton("同步配置", onClick = {}, style = OreButtonStyle.InlinePrimary)
    },
) {
    Row(Modifier.fillMaxSize()) {
        OreNavigationRail {
            OreNavigationRailItem({ OreIcon(OreGlyph.Home) }, "总览", selected = true, onClick = {})
            OreNavigationRailItem({ OreIcon(OreGlyph.Gear) }, "设置", selected = false, onClick = {})
        }
        Column(Modifier.weight(1f)) {
            OreToolbar {
                OreBreadcrumb(listOf("能源网", "一号主核", "实时总览"), onSelect = {}, modifier = Modifier.weight(1f))
                OreIconButton("刷新", onClick = {}, style = OreButtonStyle.Ghost) { OreIcon(OreGlyph.CycleArrows) }
            }
            // 卡片与内凹列表工作区 ...
        }
    }
}
```

导航栏默认使用 `Flat`。要让选中页签和右侧面板连成一体，可将上例改为 `OreNavigationRail(style = OreNavigationRailStyle.Docked) { … }`（导入 `dev.compixel.ui.ore.navigation.OreNavigationRailStyle`）。将它紧贴 `OreColors.panel` 底色的内容区，不要再加竖线或间距。`width` 不含可选的 1 dp 分隔线。嵌合样式下，分隔线沿选中行上下两边折回，内容侧敞开，不另加选中色条。键盘焦点独立描边。自定义嵌套列时，各项之间至少留 1 dp 给折线；首尾贴边时无需额外留白。可在「界面外壳与导航栏」展厅切换两种样式，并试选底部固定的「设置」。

## 按钮、输入与图标

![包含文本与数值输入框、滑块、复选框、开关与各级按钮的偏好设置面板](../assets/ore-controls-zh-CN.png)

```kotlin
var name by remember { mutableStateOf("Steve") }
var chunks by remember { mutableIntStateOf(16) }
var volume by remember { mutableFloatStateOf(0.72f) }
var subtitles by remember { mutableStateOf(true) }
var music by remember { mutableStateOf(true) }

OreTextField(name, { name = it }, label = "玩家名称", leadingIcon = { OreIcon(OreGlyph.Pencil) })
OreIntField(chunks, { chunks = it }, range = 2..32, label = "视距（区块）")
OreSlider(volume, { volume = it })
OreCheckbox(subtitles, { subtitles = it }, label = "显示字幕")
OreSwitch(music, { music = it })
Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    OreButton("主要", onClick = {}, style = OreButtonStyle.Primary)
    OreButton("警告", onClick = {}, style = OreButtonStyle.Warning)
    OreButton("次要", onClick = {}, style = OreButtonStyle.Secondary)
    OreButton("描边", onClick = {}, style = OreButtonStyle.Outlined, selected = true)
    OreButton("幽灵", onClick = {}, style = OreButtonStyle.Ghost)
    OreIconButton("删除", onClick = {}, style = OreButtonStyle.Danger) { OreIcon(OreGlyph.Trash) }
}
```

- **按钮样式**：`Primary`、`Warning`、`Danger`、`Secondary` 为立体键帽；`Outlined` 与 `Ghost` 适合工具栏；`InlinePrimary` 与 `InlineTonal` 为紧凑行内微按钮。
- **数值输入与取色**：`OreIntField`、`OreLongField`、`OreDoubleField` 支持范围校验以及方向键/滚轮步进；取色使用 `OreColorPicker`。
- **图标**：所有图标槽接受 `@Composable () -> Unit`，默认自动继承前景色与垂影。`OreIcon` 支持内置 50 枚 `OreGlyph`、SVG 路径（`OreIcon("mymod:icons/16/wrench.svg")`）、`VectorIcon`、`OrePixelArt` 与 `Painter`，详见[图片、图标与字体](resources.md)。

## 选择与筛选

![包含页签、分段按钮、下拉框、单选按钮、标签筛选组与三态复选框的选项界面](../assets/ore-choices-zh-CN.png)

```kotlin
val diffs = listOf("和平", "简单", "普通", "困难")
var selected by remember { mutableIntStateOf(2) }

OreTabRow {
    OreTab("常规", selected = false, onClick = {})
    OreTab("筛选与品质", selected = true, onClick = {})
}
OreSegmentedButton(diffs, selected, { selected = it })
OreSelect(diffs, diffs[selected], { selected = diffs.indexOf(it) })
OreChipGroup {
    OreChip("光照", selected = true, onClick = {})
    OreChip("云层", selected = true, onClick = {})
    OreChip("阴影", selected = false, onClick = {})
}
OreCheckbox(state = ToggleableState.Indeterminate, onClick = {}, label = "全选特效图层（2 / 3）")
```

## 菜单与气泡浮层

![从工具栏按钮展开的操作菜单与样板列表](../assets/ore-menu-zh-CN.png)

```kotlin
var expanded by remember { mutableStateOf(false) }
Box {
    OreButton("操作", onClick = { expanded = true }, style = OreButtonStyle.Primary, trailingIcon = { OreIcon(OreGlyph.ChevronDown) })
    OreMenu(expanded, { expanded = false }, listOf(
        OreMenuItem("copy", "复制样板", icon = { OreIcon(OreGlyph.Copy) }, shortcut = "Ctrl+C") {},
        OreMenuItem("rename", "重命名", icon = { OreIcon(OreGlyph.Pencil) }) {},
        OreMenuItem("share", "分享给队伍", enabled = false) {},
        OreMenuItem("delete", "删除样板", icon = { OreIcon(OreGlyph.Trash) }, danger = true, dividerBefore = true) {},
    ))
}
```

- 常见触发形式可直接用 `OreMenuButton`、拆分按钮 `OreSplitButton` 与右键菜单 `OreContextMenuArea(items) { ... }`。
- 菜单中的 `shortcut` 仅作展示；需要处理快捷键时，用 `isCtrlOrCmdPressed` 兼顾 Windows/Linux 的 Ctrl 与 macOS 的 Cmd。

![带指向箭头的筛选气泡浮层与标题栏点击提示](../assets/ore-popover-zh-CN.png)

需要弹出自定义表单、勾选或滑块时使用 `OrePopover`（支持 `caret = true` 指向箭头）；问号图标点击说明使用 `OreToggletip`：

```kotlin
Box {
    OreButton("筛选条件", onClick = { open = !open }, style = OreButtonStyle.Primary)
    OrePopover(expanded = open, onDismissRequest = { open = false }, caret = true) {
        OreCheckbox(craftableOnly, { craftableOnly = it }, label = "仅显示可合成物品")
        OreSlider(minStock, { minStock = it })
    }
}
```

## 提示

![悬停锁定后展开第二层说明的多层嵌套提示](../assets/ore-tooltips-zh-CN.png)

```kotlin
OreTooltip(tooltip = {
    OreText("经验修补", style = OreTheme.typography.title)
    OreText("使用拾取的经验球自动修复这件装备。")
    OreTooltip(tooltip = { OreText("拾取的经验会优先按 2 点耐久/经验修复已装备物品。") }) {
        OreText("如何生效？→", color = OreTheme.colors[OreColors.link])
    }
}) {
    OreButton("经验修补", onClick = {}, style = OreButtonStyle.Primary)
}
```

- 默认 `OreTooltipMode.Delayed` 在悬停停留至底部蓝色进度线走满后自动锁定，方便鼠标移入点击或展开多层嵌套提示。
- 只需随悬停即时显示、移出即关的简短提示，传 `mode = OreTooltipMode.Immediate`：

```kotlin
OreTooltip("刷新列表", mode = OreTooltipMode.Immediate) {
    OreIconButton("刷新", onClick = { refresh() }) { OreIcon(OreGlyph.CycleArrows) }
}
```

## 浮动窗口与对话框

![浮在监控界面上可自由拖拽与缩放的浮动窗口](../assets/ore-window-zh-CN.png)

`OreWindow` 在外层 `Box` 内可拖拽标题栏移动、拖拽边缘或四角调整大小，同时背景页面保持可交互（放在屏幕根部 `Box` 即可全屏拖动）：

```kotlin
Box(Modifier.fillMaxSize()) {
    OreButton("打开检视器", onClick = { open = true })
    if (open) OreWindow("节点检视器", onClose = { open = false }) {
        OreText("拖动标题栏移动，拖动边缘或四角调整大小。")
    }
}
```

![带遮罩的外部链接确认对话框](../assets/ore-dialog-zh-CN.png)

模态确认使用 `OreDialog`；若界面包含外部网址链接，在外层包裹 `ProvideConfirmUriHandler` 后，点击任意 `OreLink` 会自动弹出 `OreConfirmLinkDialog`（确认后再通过原版接口打开浏览器：1.20.1–26.2 为 `Util.getPlatform().openUri`，26.3+ 为 `Blaze3D.openUri`，默认仅放行 `http`/`https`）。也可在 `ComposeScreen` 中覆写 `openUri(uri: String)` 自定义处理。

若要脱离 `ui-ore` 编写完全自定义的浮层或模态弹窗，见[自定义浮层](overlays.md)。

## 数据表格、树形与列表

![带搜索框、列排序、多选批量操作栏与分页跳转的数据表格](../assets/ore-data-zh-CN.png)

- **数据表格**：基础表 `OreDataTable`、内置单选列 `OreSingleSelectDataTable` 与内置多选+批量栏 `OreMultiSelectDataTable` 共享同一排序与虚拟化列定义（`oreSortableColumn`）；配合 `OrePagination` 支持直接输入页码与下拉跳转。
- **列表与滚动条**：`OreListItem` 放进 `LazyColumn`（支持 `striped` 斑马纹），配合 `OreScrollbar` 或 `OreHorizontalScrollbar`（提供 `Minimal` 简约与 `Classic` 立体两种样式，横向容器支持 `Shift + 滚轮`）。

![展开两级并高亮当前选中节点的树形配置浏览器](../assets/ore-tree-zh-CN.png)

`OreTreeView` 按需创建行，轻松承载上万节点：

```kotlin
val nodes = listOf(
    OreTreeNode("world", "世界", listOf(
        OreTreeNode("general", "常规"),
        OreTreeNode("render", "渲染", listOf(OreTreeNode("lighting", "光照"), OreTreeNode("particles", "粒子"))),
    )),
    OreTreeNode("packs", "资源包"),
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

## 状态反馈、代码片段与链接

![包含状态通知条、语义徽章、行内加载态、可折叠代码片段与外部链接的诊断面板](../assets/ore-feedback-zh-CN.png)

- **通知与进度**：`OreCallout`、`OreBadge` 与 `OreProgressBar` 支持 6 种语义色调 `OreTone`（`Primary`、`Neutral`、`Info`、`Success`、`Warning`、`Danger`）；异步状态使用 `OreLoading` 与 `OreInlineLoading`。
- **代码片段**：`OreCodeSnippet` 提供行内、单行与可折叠多行模式，自带一键复制、`AnnotatedString` 着色以及 `softWrap` 自动换行/横向滚动切换。
- **主题与槽位**：通过 `OreDesign("yourmod")` 可为模组建立独立配色与音效方案，详见[配色](themes/colors.md)、[音效方案](themes/sounds.md)与[容器界面](inventory.md)。

## 在游戏中试用全部组件

在开发运行配置中加入 `development` 产物，进入游戏后按 **F8** 即可浏览全部内置组件展厅并实时切换深浅主题：

```groovy
localRuntime "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}:development"
```

![游戏中的 F8 组件展厅预览](../assets/preview-zh-CN.png)
