# 配色

[English](../../en/themes/colors.md) · [全部指南](../../README.md) · [音效方案](sounds.md)

CompixelUI 的配色系统采用**“模组归属 + 多层叠加 + 派生推导”**设计：玩家可以在游戏内实时切换和微调任意颜色并一键导出资源包，资源包作者可以通过 JSON 增量覆盖或新增配色，模组开发者既可以直接复用 `ui-ore` 的配色，也可以为自己的界面定义独立配色表。

## 内置配色

`OreColors` 内置两套开箱即用的配色方案：

| 方案路径 | 显示名 | 视觉特征 |
| --- | --- | --- |
| `default` | 深色（默认） | 冷炭靛灰面板（`#2D2F3C`）、深凹槽（`#242631`）、沉稳板岩灰次按钮（`#42434B`）、钢蓝主按钮（`#3368A6`）与亮蓝指示条（`#6EA9EE`） |
| `light` | 浅色 | 经典浅灰面板（`#C6C6C6`）、浅灰凹槽（`#B0B0B0`）、冷灰槽位（`#9A9CA6`）、祖母绿主按钮（`#3A8026`）与中性选中行（`#E2E2E2`） |

| 深色（`default`） | 浅色（`light`） |
| :---: | :---: |
| ![深色预设总览](../../assets/theme-dark-zh-CN.png) | ![浅色预设总览](../../assets/theme-light-zh-CN.png) |

## 游戏内配色编辑器

玩家无需手写 JSON，直接在游戏里即可切换方案、精调颜色并即时预览效果：

- **入口**：在 Minecraft 模组列表中点击 **CompixelUI → 配置（Config）**；或在任意模组界面中调用 `LocalColorEditor.current?.invoke()`（也可直接打开 `ColorEditorScreen(parent, design)`）。
- **4 页滑动预览**：编辑器左侧内嵌 4 页卡片式实时预览（支持拖动、滚轮、左右箭头与分页点切换），覆盖按钮、输入、选择、槽位、列表、树、提示条、代码片段与浮层等全部色位分组，改色立即生效。
- **单色与批量恢复**：右侧提供 HSV 色板、色相/不透明度滑条与 `#RRGGBB` / `#RRGGBBAA` 输入框；点击“恢复”还原当前色位，点击“全部恢复”清除当前方案的全部本地修改。
- **保存与导出**：本地修改保存在游戏目录的 `config/compixel-colors.json`。点击右上角**导出**可直接打包为 `resourcepacks/<名称>/` 下的标准 Minecraft 资源包，支持选择“覆盖当前方案”或“另存为新配色”，以及是否将其设为默认配色。

| 配色编辑器（深色） | 配色编辑器（浅色） |
| :---: | :---: |
| ![深色配色编辑器](../../assets/color-editor-dark-zh-CN.png) | ![浅色配色编辑器](../../assets/color-editor-light-zh-CN.png) |

## 资源包定制配色

资源包与整合包通过 JSON 文件即可新增或修改配色，按 `F3+T` 重载资源包后，已打开的界面会原地刷新且保留交互状态。

### 文件路径

每个配色归属（`namespace`，默认 `ui-ore` 对应 `compixel`）拥有独立目录：

```text
assets/<namespace>/compixel/
├── schemes.json                # 可选：指定默认方案与列表排序
└── schemes/
    ├── default.json            # 可选：增量覆盖内置 default 方案
    ├── light.json              # 可选：增量覆盖内置 light 方案
    └── slate_amber.json        # 新增自定义配色方案
```

### 配色文件格式（`schemes/<方案名>.json`）

```json
{
  "format": 1,
  "name": "琥珀岩板",
  "extends": "default",
  "colors": {
    "panel": "#282624",
    "canvas": "#1F1D1B",
    "primary": "#C97B2B",
    "indicator": "#F0A854"
  }
}
```

- `format`（必填）：固定为 `1`。
- `name`（可选）：编辑器下拉框中的显示名，可直接写文本或语言文件翻译键。
- `extends`（可选）：继承同一命名空间下的另一个方案（如 `"default"` 或 `"light"`）。
- `colors`（可选）：色位键名到十六进制颜色的映射，支持 `#RRGGBB` 与 `#RRGGBBAA`（Alpha 在末尾）。

### 索引文件格式（`schemes.json`）

```json
{
  "format": 1,
  "default": "slate_amber",
  "order": ["slate_amber", "default", "light"]
}
```

- `default`（可选）：玩家尚未手动选择方案时的默认配色。
- `order`（可选）：编辑器中的方案展示顺序，未列出的方案排在后面。

### 层级叠加与派生色规则

生效色值按优先级由低到高依次叠加：

1. `ColorSchema` 默认值
2. `extends` 父方案
3. 同名内置方案（如 `default` / `light`）
4. 各资源包中的同名 JSON（按资源包优先级叠加）
5. 玩家在游戏内编辑器中的本地修改（`config/compixel-colors.json`）

**派生色自动跟随**：`primaryHover`、`primaryPressed`、`primaryEdge`、`onPrimary`、`primaryContainer` 等状态色均由基础色自动推导。只修改 `"primary": "#C97B2B"`，所有依赖它的状态色都会自动重算；若某层显式覆写了派生色则会保留该值，除非更高优先级层改掉了它依赖的基础色。

## `OreColors` 色位参考

### 基础色位（48 个）

| 分组 | 色位键 | 默认深色 | 浅色预设 | 用途 |
| --- | --- | --- | --- | --- |
| `surfaces` | `backdrop` | `#14151DD9` | `#A4A4A4B8` | 全屏背景遮罩 |
| `surfaces` | `scrim` | `#00000099` | `#0000007A` | 模态对话框遮罩 |
| `surfaces` | `canvas` | `#242631` | `#B0B0B0` | 凹槽、列表托盘与滚动容器底面 |
| `surfaces` | `field` | `#242631` | `#B0B0B0` | 文本与数值输入框底面 |
| `surfaces` | `panel` | `#2D2F3C` | `#C6C6C6` | 主面板底面 |
| `surfaces` | `raised` | `#42434B` | `#D4D4D4` | 抬升卡片与工具条底面 |
| `surfaces` | `hovered` | `#4E505B` | `#E0E0E0` | 通用表面悬停底色 |
| `surfaces` | `pressed` | `#353743` | `#B8B8B8` | 通用表面按下底色 |
| `borders` | `border` | `#4C4F5D` | `#8B8B8B` | 发丝分割线、描边与树形引导线 |
| `borders` | `frameEdge` | `#0A090E` | `#2B2B2B` | 最外层窗口与立体按钮暗色外框 |
| `borders` | `panelRim` | `#FFFFFF1A` | `#FFFFFF66` | 外壳内部半透明包边 |
| `borders` | `panelLedge` | `#14151D` | `#555555` | 外壳底部垂直台阶 |
| `borders` | `highlight` | `#6D6D72` | `#FFFFFF` | 描边悬停高光与拖拽高亮 |
| `borders` | `shadow` | `#14151D` | `#6A6A6A` | 凹槽顶部内投影与暗缝 |
| `borders` | `wellLight` | `#525461` | `#EFEFEF` | 凹槽底部微弱反光沿 |
| `borders` | `disabledEdge` | `#4C4F5D` | `#8B8B8B` | 禁用态边框 |
| `borders` | `focus` | `#6EA9EE` | `#3A8026` | 键盘焦点环 |
| `borders` | `buttonFocus` | `#FFFFFF` | `#FFFFFF` | 立体键帽按钮的外侧焦点环 |
| `rows` | `rowZebra` | `#FFFFFF09` | `#0000000B` | 列表/表格隔行斑马纹 |
| `rows` | `rowHover` | `#FFFFFF18` | `#FFFFFF5C` | 行悬停叠加色 |
| `rows` | `rowSelected` | `#383B4D` | `#E2E2E2` | 列表/树/表格选中行底色 |
| `text` | `text` | `#ECEEF5` | `#222222` | 正文与主前景（图标默认继承） |
| `text` | `mutedText` | `#B0B4C6` | `#404040` | 次要说明文字 |
| `text` | `disabledText` | `#75798C` | `#5E5E5E` | 禁用文字 |
| `text` | `link` | `#6EA9EE` | `#3A8026` | 文本链接（`OreLink`） |
| `primary` | `primary` | `#3368A6` | `#3A8026` | 主按钮、开关与滑块填充色 |
| `primary` | `indicator` | `#6EA9EE` | `#3A8026` | 侧栏/页签激活指示条、勾选高亮边 |
| `secondary` | `secondary` | `#42434B` | `#D8D8D8` | 次要立体按钮底色 |
| `status` | `info` | `#2E6BB8` | `#245EA8` | 信息状态色 |
| `status` | `success` | `#2D7D46` | `#2E7D32` | 成功状态色 |
| `status` | `danger` | `#B84248` | `#B33B40` | 危险/错误状态色 |
| `status` | `warning` | `#B47E14` | `#B47E14` | 警告状态色 |
| `inline` | `inlineBg` | `#363846` | `#CECECE` | 行内轻按钮底色 |
| `inline` | `inlineHover` | `#454759` | `#DCDCDC` | 行内轻按钮悬停底色 |
| `inline` | `inlineEdge` | `#1D2029` | `#858585` | 行内轻按钮底部台阶 |
| `inline` | `inlineBorder` | `#14151D` | `#6A6A6A` | 行内轻按钮外框 |
| `inline` | `inlineRim` | `#FFFFFF24` | `#FFFFFFB8` | 行内轻按钮内沿 |
| `slots` | `slot` | `#20222D` | `#9A9CA6` | 物品槽位凹槽底色 |
| `slots` | `slotGrid` | `#323544` | `#C2C4CC` | 物品槽位内部网格线 |
| `slots` | `slotEdge` | `#14161F` | `#7E808A` | 物品槽位顶部阴影 |
| `slots` | `slotRim` | `#4F5262` | `#EFEFEF` | 槽位组外围亮边 |
| `slots` | `slotAmount` | `#FFFFFF` | `#FFFFFF` | 槽位堆叠数量文字 |
| `slots` | `slotAmountShadow` | `#413F54` | `#3F3F3F` | 槽位堆叠数量投影 |
| `controls` | `scrollTrack` | `#1C1E28` | `#9E9E9E` | 滚动条轨道 |
| `controls` | `scrollThumb` | `#4D5061` | `#6E6E6E` | 滚动条滑块 |
| `controls` | `switchTrack` | `#3D404F` | `#8C8C8C` | 开关关闭态轨道 |
| `controls` | `switchOffGlyph` | `#A8ADBF` | `#2B2B2B` | 开关关闭态 `O` 符号 |
| `controls` | `thumbOn` | `#595C6B` | `#D8D8D8` | 滑块/开关激活握把 |

### 自动派生色位（均可按需单独覆写）

| 分组 | 派生色位 | 跟随的基础色 |
| --- | --- | --- |
| `text` | `selection`、`linkHover`、`linkPressed` | `primary`、`link` |
| `primary` | `primaryHover`、`primaryPressed`、`primaryEdge`、`primaryHighlight`、`onPrimary`、`primaryContainer`、`onPrimaryContainer`、`onIndicator` | `primary`、`panel`、`indicator`、`text` |
| `secondary` | `secondaryHover`、`secondaryPressed`、`secondaryEdge`、`secondaryHighlight`、`onSecondary` | `secondary` |
| `status` | `infoContainer` / `onInfo` / `onInfoContainer`、`successContainer` / `onSuccess` / `onSuccessContainer`、`dangerHover` / `dangerPressed` / `dangerEdge` / `dangerHighlight` / `onDanger` / `dangerContainer` / `onDangerContainer`、`warningHover` / `warningPressed` / `warningEdge` / `warningHighlight` / `onWarning` / `warningContainer` / `onWarningContainer` | `panel`、`text` 与对应状态色 |
| `slots` | `markedSlot`、`slotHover`、`slotHoverEdge` | `slot`、`primary`、`indicator` |
| `controls` | `trackEmpty`、`trackEmptyLight`、`trackFilled`、`thumbOnHover`、`thumbOnHighlight`、`thumbOnLedge` | `switchTrack`、`primary`、`thumbOn` |

## 模组开发者进阶用法

### 1. 独立命名空间的 Ore 配色

默认情况下，界面通过 `OreDesign()` 共享 `compixel` 命名空间的配色。如果希望自己的模组沿用 `ui-ore` 控件但拥有独立的配色列表，传入带模组 ID 的 `OreDesign`：

```kotlin
class MyMachineScreen : ComposeScreen(
    title = Component.literal("机器面板"),
    design = OreDesign("examplemod"),
) {
    @Composable
    override fun Content() { /* ... */ }
}
```

此后该模组会在保留内置 `default` 与 `light` 的同时加载 `assets/examplemod/compixel/schemes/`，且可通过 `ColorEditorScreen(parent, OreDesign("examplemod"))` 单独调整配色。

### 2. 自定义 `ColorSchema` 与 `UiDesign`

若模组需要一套完全自定义的视觉色位，可继承 `ColorSchema` 并实现 `UiDesign`：

```kotlin
object MachineColors : ColorSchema("machine") {
    val panel = color("panel", "surfaces", Color(0xFF1E222A))
    val energy = color("energy", "accent", Color(0xFF3FA9F5))
    val energyHover = derived("energyHover", "accent", energy) { lerp(it[energy], Color.White, 0.12f) }
}

val LocalMachineColors = staticCompositionLocalOf { MachineColors.defaults }

class MachineDesign : UiDesign {
    override val colorOwner = ColorSchemeOwner("examplemod", MachineColors)

    @Composable
    override fun Decorate(content: @Composable () -> Unit) {
        val values = colorOwner.colors()
        CompositionLocalProvider(LocalMachineColors provides values) {
            OreTheme(
                colors = OreColors.values(
                    OreColors.panel to values[MachineColors.panel],
                    OreColors.primary to values[MachineColors.energy],
                ),
                content = content,
            )
        }
    }

    override fun preview(): @Composable () -> Unit = { /* 编辑器左侧预览 */ }
}
```

如需滑动卡片，在 Ore 主题的预览中用 `dev.compixel.ui.ore.theme.OrePreviewPager` 包裹各页。用 `rememberPagerState(pageCount = { 3 })` 创建翻页状态，再调用 `OrePreviewPager("预览", state) { page -> … }`。横向拖动、滚轮、页码指示和左右箭头均由库处理；需要跨页保留的状态放在卡片外，预览不要改动真实游戏配置。

在语言文件（如 `assets/examplemod/lang/zh_cn.json`）中补充翻译键即可在编辑器中显示本地化名称：
- 分组名：`color.<schema名>.group.<分组键>`（如 `color.machine.group.accent`）
- 色位名：`color.<schema名>.<色位键>`（如 `color.machine.energy`）
