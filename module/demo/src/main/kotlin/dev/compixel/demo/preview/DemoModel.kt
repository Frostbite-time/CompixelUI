package dev.compixel.demo.preview

import androidx.compose.runtime.*
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.theme.OreFontStyle

enum class Fixture {
    READY,
    EMPTY,
    LOADING,
    ERROR,
}

enum class DemoExternalLink(
    val titleEn: String,
    val titleZh: String,
    val url: String,
) {
    GitHub("GitHub", "GitHub 仓库", "https://github.com/Frostbite-time/CompixelUI")
}

/**
 * Gallery pages. The first 18 entries preserve their exact ordinal order for packaged GPU benchmark fixtures
 * (`BenchmarkScreen`).
 */
enum class DemoPage {
    Settings,
    Catalog,
    Buttons,
    Icons,
    Fields,
    Toggles,
    Sliders,
    Lists,
    Slots,
    Surfaces,
    Items,
    Selection,
    Menus,
    Numbers,
    Colors,
    Tree,
    Tooltips,
    Windows,
    // --- Extended IBM Carbon-style showcase pages (appended to preserve existing ordinals) ---
    Overview,
    Accordion,
    Progress,
    Notifications,
    Tabs,
    UiShell,
    Modal,
    Placeholder,
}

/** Carbon Core components not yet implemented in CompixelUI — shown as structured placeholders in the gallery. */
enum class PlannedComponent(
    val titleEn: String,
    val titleZh: String,
    val categoryEn: String,
    val categoryZh: String,
    val summaryEn: String,
    val summaryZh: String,
    val orePlanEn: String,
    val orePlanZh: String,
) {
    AiLabel(
        titleEn = "AI label",
        titleZh = "AI 标签",
        categoryEn = "Feedback",
        categoryZh = "反馈与状态",
        summaryEn = "Explainability indicator marking AI-generated or assisted content, paired with a detail popover.",
        summaryZh = "标识 AI 生成或辅助内容的可解释性标签，通常搭配点击详情气泡。",
        orePlanEn = "Evaluate whether needed for modded Minecraft UI; can map to an OreBadge variant + Toggletip.",
        orePlanZh = "评估模组场景是否需要；如需要可基于 OreBadge 变体 + Toggletip 实现。",
    ),
    Breadcrumb(
        titleEn = "Breadcrumb",
        titleZh = "面包屑",
        categoryEn = "Navigation",
        categoryZh = "导航",
        summaryEn =
            "Secondary trail showing the player's current location inside a deep hierarchy (e.g. ME network / folders).",
        summaryZh = "展示当前在深层层级中的路径（例如网络节点、配方树或配置目录），支持逐级回跳。",
        orePlanEn =
            "Planned: `OreBreadcrumb` using flat inline text links separated by `/` or `OreGlyph.ChevronRight`.",
        orePlanZh = "规划：`OreBreadcrumb`，使用扁平文本链接与 `/` 或右箭头分隔，长路径自动折叠溢出菜单。",
    ),
    CodeSnippet(
        titleEn = "Code snippet",
        titleZh = "代码片段",
        categoryEn = "Data display",
        categoryZh = "数据展示",
        summaryEn = "Monospace copyable block for NBT payloads, commands, JSON configs, or resource paths.",
        summaryZh = "带一键复制按钮的等宽代码块，适用于 NBT 数据、命令、JSON 配置或资源路径。",
        orePlanEn =
            "Planned: `OreCodeSnippet` inside `OreSurfaceStyle.Recessed` with `OreTypography.mono` and inline copy action.",
        orePlanZh = "规划：`OreCodeSnippet`，内凹槽容器 + `OreTypography.mono` 等宽字体 + 行内复制按钮。",
    ),
    DataTable(
        titleEn = "Data table",
        titleZh = "数据表格",
        categoryEn = "Data display",
        categoryZh = "数据展示",
        summaryEn =
            "Structured multi-column table with sortable headers, row selection, inline batch toolbar, and virtualization.",
        summaryZh = "支持表头排序、多选、批量操作工具栏与虚拟化滚动的多列结构化数据表。",
        orePlanEn =
            "Planned: `OreDataTable` built over `LazyColumn`, borderless zebra rows, and `OreToolbar` batch header.",
        orePlanZh = "规划：`OreDataTable`，基于 `LazyColumn` 虚拟化、无边框斑马纹行与 `OreToolbar` 批量操作条。",
    ),
    DatePicker(
        titleEn = "Date picker",
        titleZh = "日期/时间选择",
        categoryEn = "Inputs",
        categoryZh = "表单输入",
        summaryEn = "Calendar or structured time-interval selector for logs, backups, and scheduled automation.",
        summaryZh = "用于日志检索、备份回档或定时任务的日期/时间区间选择器。",
        orePlanEn = "Planned (low priority for MC): `OreDatePicker` or Minecraft tick/day duration selector.",
        orePlanZh = "规划（MC 场景低优先级）：可改为 Minecraft 游戏日 / Tick 时长选择器。",
    ),
    FileUploader(
        titleEn = "File uploader",
        titleZh = "文件上传",
        categoryEn = "Inputs",
        categoryZh = "表单输入",
        summaryEn =
            "File picker / dropzone listing selected schematics, presets, or resource packs with status and removal.",
        summaryZh = "用于导入蓝图、配置预设或资源包的文件选择区与已选文件列表。",
        orePlanEn = "Planned: `OreFileDropZone` + compact file status rows with remove/retry inline actions.",
        orePlanZh = "规划：`OreFileDropZone` 虚线/描边区域 + 文件条目行（支持移除与状态反馈）。",
    ),
    InlineLoading(
        titleEn = "Inline loading",
        titleZh = "行内加载",
        categoryEn = "Feedback",
        categoryZh = "反馈与状态",
        summaryEn =
            "Compact in-place progress state for async actions (saving preset, syncing server data, crafting calc).",
        summaryZh = "用于异步操作（保存预设、同步服务端、合成计算）的紧凑行内加载与完成态指示。",
        orePlanEn = "Planned: `OreInlineLoading` with crisp pixel spinner + active/finished/error state label.",
        orePlanZh = "规划：`OreInlineLoading`，像素旋转指示器 + 加载中 / 完成 / 失败状态文本。",
    ),
    Link(
        titleEn = "Link",
        titleZh = "文本链接",
        categoryEn = "Navigation",
        categoryZh = "导航",
        summaryEn =
            "Inline or standalone clickable text link with underline hover affordance and optional trailing icon.",
        summaryZh = "行内或独立的文字跳转链接，悬停带下划线反馈，可附带图标。",
        orePlanEn =
            "Planned: `OreLink` with accent foreground, hover underline, disabled state, and optional external glyph.",
        orePlanZh = "规划：`OreLink`，使用语义色文字、悬停下划线、禁用态与可选尾随图标。",
    ),
    ListComponent(
        titleEn = "List",
        titleZh = "基础列表",
        categoryEn = "Data display",
        categoryZh = "数据展示",
        summaryEn = "Typographic bulleted or ordered text list for documentation, tooltips, and quest objectives.",
        summaryZh = "用于说明文本、提示内容或任务目标的有序/无序排版列表。",
        orePlanEn =
            "Planned: `OreBulletList` / `OreOrderedList` with nested indentation and crisp square pixel bullets.",
        orePlanZh = "规划：`OreBulletList` / `OreOrderedList`，支持多级缩进与像素方块项目符号。",
    ),
    Loading(
        titleEn = "Loading",
        titleZh = "加载动画",
        categoryEn = "Feedback",
        categoryZh = "反馈与状态",
        summaryEn = "Dedicated spinner overlay or block loader while waiting on world/network snapshots.",
        summaryZh = "等待世界或网络快照加载时使用的独立像素加载指示器或遮罩层。",
        orePlanEn = "Planned: `OreLoadingSpinner` (pixel-snapped ring/blocks) with optional modal backdrop scrim.",
        orePlanZh = "规划：`OreLoadingSpinner`（像素对齐旋转块/环）与可选半透遮罩层。",
    ),
    MenuButtons(
        titleEn = "Menu buttons",
        titleZh = "菜单按钮 / 组合按钮",
        categoryEn = "Actions",
        categoryZh = "按钮与操作",
        summaryEn =
            "Button with chevron opening an attached `OreMenu`, plus split combo button (primary action + menu).",
        summaryZh = "点击直接展开 `OreMenu` 的下拉按钮，以及左侧默认执行 + 右侧展开菜单的拆分组合按钮。",
        orePlanEn = "Planned: `OreMenuButton` and `OreSplitButton` composing `OreButton` + `OreMenu` seamlessly.",
        orePlanZh = "规划：`OreMenuButton` 与 `OreSplitButton`，无缝衔接 `OreButton` 与扁平 `OreMenu`。",
    ),
    Pagination(
        titleEn = "Pagination",
        titleZh = "分页器",
        categoryEn = "Navigation",
        categoryZh = "导航",
        summaryEn = "Unified pagination bar with item range summary, page jump select, and previous/next controls.",
        summaryZh = "包含条目区间统计、页码跳转下拉框与上下页按钮的统一分页条。",
        orePlanEn = "Planned: `OrePagination` unifying ad-hoc paged controls (like Paged Slots) into one reusable bar.",
        orePlanZh = "规划：`OrePagination`，统一分页槽位与列表的页码跳转及上下页交互。",
    ),
    Popover(
        titleEn = "Popover",
        titleZh = "气泡浮层",
        categoryEn = "Overlays",
        categoryZh = "浮层与弹窗",
        summaryEn =
            "Click-triggered floating surface hosting arbitrary interactive content (filter forms, quick settings).",
        summaryZh = "点击触发的轻量扁平气泡浮层，可承载过滤表单、快捷设置等任意交互内容。",
        orePlanEn =
            "Planned: `OrePopover` sharing `OreFloatingOverlay` (2dp rounding, 1px hairline, single soft shadow, optional caret).",
        orePlanZh = "规划：`OrePopover`，复用 `OreFloatingOverlay`（2dp 轻圆角、1px 细线、单层底影、可选小箭头）。",
    ),
    ProgressIndicator(
        titleEn = "Progress indicator",
        titleZh = "步骤指示器",
        categoryEn = "Navigation",
        categoryZh = "导航",
        summaryEn = "Multi-step linear wizard bar showing completed, current, invalid, and upcoming steps.",
        summaryZh = "线性多步骤向导条，清晰区分已完成、进行中、出错与未开始的步骤。",
        orePlanEn =
            "Planned: `OreProgressIndicator` (horizontal/vertical) with step state icons and crisp 1dp connectors.",
        orePlanZh = "规划：`OreProgressIndicator`（支持横/纵向），配状态图标与 1dp 连接线。",
    ),
    StructuredList(
        titleEn = "Structured list",
        titleZh = "结构化列表",
        categoryEn = "Data display",
        categoryZh = "数据展示",
        summaryEn = "Lightweight multi-column key-value list without heavy table chrome — ideal for inspector specs.",
        summaryZh = "不带复杂表格功能的轻量多列键值列表，非常适合属性检查器与配方参数对比。",
        orePlanEn = "Planned: `OreStructuredList` with hairline row dividers and optional single-row radio selection.",
        orePlanZh = "规划：`OreStructuredList`，1px 细横线分隔多列数据，可选单选行模式。",
    ),
    Toggletip(
        titleEn = "Toggletip",
        titleZh = "点击提示",
        categoryEn = "Overlays",
        categoryZh = "浮层与弹窗",
        summaryEn = "Click-to-open rich info bubble (unlike hover `OreTooltip`) for help icons and interactive links.",
        summaryZh = "点击触发、点击外部或按 Esc 关闭的富文本说明气泡，适合帮助问号与可点击链接。",
        orePlanEn =
            "Planned: `OreToggletip` sharing `OreFloatingOverlay` + `OreTooltip` caret geometry with click-toggle focus.",
        orePlanZh = "规划：`OreToggletip`，复用 `OreFloatingOverlay` 与箭头几何，改为点击开关触发。",
    ),
}

/**
 * Adaptive integer-scale stepping for the CompixelUI component gallery on Minecraft hosts.
 *
 * Keeps Minecraft's own [guiScale] (`1f`) whenever the logical viewport already provides at least `[minWidthDp] ×
 * [minHeightDp]`, and otherwise picks the largest integer pixel scale `<= guiScale` that meets that usable floor.
 * Strictly keeping integer scales avoids blurry pixel fonts and prevents cliff-dropping density on 1080p/2K/4K windows
 * (e.g., `2560×1369` keeps `4×` instead of shrinking to `2×`).
 */
fun adaptiveGalleryGuiUnitsPerDp(
    framebufferWidth: Int,
    framebufferHeight: Int,
    guiScale: Int,
    minWidthDp: Int = 460,
    minHeightDp: Int = 300,
): Float {
    val maxScale = guiScale.coerceAtLeast(1)
    if (maxScale <= 1 || framebufferWidth <= 0 || framebufferHeight <= 0) return 1f
    for (scale in maxScale downTo 1) {
        if (framebufferWidth / scale >= minWidthDp && framebufferHeight / scale >= minHeightDp) {
            return if (scale == maxScale) 1f else scale.toFloat() / maxScale
        }
    }
    return 1f / maxScale
}

class DemoModel {
    // The built-in Ore scheme the gallery shows: default or light.
    var scheme by mutableStateOf("default")
    // Default Java Edition pixel font (Compixel.ttf) or opt-in modern squared font (CompixelModern.ttf).
    var fontStyle by mutableStateOf(OreFontStyle.Pixel)
    val itemBrowser = ItemBrowserModel()
    val bounds = mutableMapOf<String, androidx.compose.ui.geometry.Rect>()
    var locale by mutableStateOf("en_us")
    var query by mutableStateOf("")
    var navFilter by mutableStateOf("")
    var enabled by mutableStateOf(true)
    var volume by mutableFloatStateOf(0.65f)
    var fixture by mutableStateOf(Fixture.READY)
    var count by mutableIntStateOf(1000)
    var dialog by mutableStateOf(false)
    var pendingLink by mutableStateOf(DemoExternalLink.GitHub)
    var selected by mutableIntStateOf(0)
    // The catalog's first visible entry and the bounds of the entries laid out now, for the input checks.
    var firstVisibleEntry by mutableIntStateOf(0)
    val visibleEntries = mutableMapOf<Int, androidx.compose.ui.geometry.Rect>()
    // Open directly onto the IBM Carbon-style Components Overview gallery.
    var page by mutableStateOf(DemoPage.Overview)
    var plannedComponent by mutableStateOf(PlannedComponent.Breadcrumb)
    var overviewFilter by mutableIntStateOf(0)
    var intValue by mutableIntStateOf(20)
    var intUnbounded by mutableIntStateOf(20)
    var checked by mutableStateOf(true)
    var switched by mutableStateOf(true)
    var slider by mutableFloatStateOf(0.6f)
    var progressValue by mutableFloatStateOf(0.65f)
    var progressTone by mutableStateOf(OreTone.Primary)
    var scrolledText by mutableStateOf("")
    var formSelectChoice by mutableIntStateOf(1)
    var scrollPage by mutableIntStateOf(0)
    var scrollRows by mutableIntStateOf(4)
    var choice by mutableIntStateOf(2)
    var multiChipSelection by mutableStateOf(setOf(0, 1))
    var longValue by mutableLongStateOf(9_007_199_254_740_993L)
    var doubleValue by mutableDoubleStateOf(.25)
    var color by mutableStateOf(androidx.compose.ui.graphics.Color(0xCC3C8527))
    var menuAction by mutableStateOf("")
    var treeSelection by mutableStateOf<String?>(null)
    var expandedTree by mutableStateOf(setOf("world", "render", "packs"))
    var largeTree by mutableStateOf(false)
    var treeZebra by mutableStateOf(false)
    var listZebra by mutableStateOf(true)
    var listDensityMode by mutableIntStateOf(1) // 0 = single-line, 1 = detailed + actions
    var colorShowAlpha by mutableStateOf(true)
    var mixedSelection by mutableStateOf(setOf(0, 2))
    var tooltipClicks by mutableIntStateOf(0)
    var windowOpen by mutableStateOf(true)
    var windowBackgroundClicks by mutableIntStateOf(0)
    val windowState =
        dev.compixel.ui.ore.overlay.OreWindowState(
            initialPosition = DpOffset(14.dp, 86.dp),
            initialSize = DpSize(244.dp, 138.dp),
        )
    var uiShellTab by mutableIntStateOf(0)
    var accordionOpen by mutableStateOf(setOf(0, 1))
    var modalKind by mutableIntStateOf(0)

    /** Locale helper reading Compose [locale] state directly so lazy list items always recompose on language toggle. */
    fun tr(english: String, chinese: String): String = if (locale == "zh_cn") chinese else english
}
