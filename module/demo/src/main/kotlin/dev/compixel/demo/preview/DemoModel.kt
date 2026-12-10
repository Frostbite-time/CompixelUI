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
    // --- Extended component showcase pages (appended to preserve existing ordinals) ---
    Overview,
    Accordion,
    Progress,
    Notifications,
    Tabs,
    UiShell,
    Modal,
    Breadcrumb,
    CodeSnippet,
    DataTable,
    Link,
    Loading,
    Pagination,
    Popover,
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
    // Default pixel font (Compixel.ttf) or opt-in modern squared font (CompixelModern.ttf).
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
    // Open directly onto the Components Overview gallery.
    var page by mutableStateOf(DemoPage.Overview)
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
    var listDensityMode by mutableIntStateOf(1) // 0 = single-line, 1 = detailed + actions, 2 = read-only
    var colorShowAlpha by mutableStateOf(true)
    var mixedSelection by mutableStateOf(setOf(0, 2))
    var tooltipClicks by mutableIntStateOf(0)
    var windowOpen by mutableStateOf(true)
    val windowState =
        dev.compixel.ui.ore.overlay.OreWindowState(
            initialPosition = DpOffset(180.dp, 128.dp),
            initialSize = DpSize(248.dp, 168.dp),
        )
    var uiShellTab by mutableIntStateOf(0)
    var accordionOpen by mutableStateOf(setOf(0, 1))
    var modalKind by mutableIntStateOf(0)
    var paginationPage by mutableIntStateOf(1)
    var paginationPageSize by mutableIntStateOf(20)
    var dataTableSelected by mutableStateOf<Set<Any>>(setOf("api-gateway"))
    var dataTableSelectionMode by mutableIntStateOf(2)
    var dataTableSingleSelected by mutableStateOf<Any?>("api-gateway")
    var dataTableFilter by mutableStateOf("")
    var dataTablePaused by mutableStateOf(emptySet<Any>())
    var popoverFilterOpen by mutableStateOf(false)
    var popoverOnlyUnread by mutableStateOf(true)
    var popoverIncludeArchived by mutableStateOf(false)
    var popoverAppliedSummary by mutableStateOf("")
    var codeSnippetWrap by mutableStateOf(false)
    var codeSnippetLastCopied by mutableStateOf("")
    var iconFilter by mutableStateOf("")
    var selectedGlyph by mutableStateOf(dev.compixel.ui.ore.display.OreGlyph.Gear)
    var iconShowShadow by mutableStateOf(true)

    /** Locale helper reading Compose [locale] state directly so lazy list items always recompose on language toggle. */
    fun tr(english: String, chinese: String): String = if (locale == "zh_cn") chinese else english
}
