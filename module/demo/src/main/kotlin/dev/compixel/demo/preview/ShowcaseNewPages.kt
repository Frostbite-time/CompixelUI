package dev.compixel.demo.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreCodeSnippet
import dev.compixel.ui.ore.display.OreCodeSnippetStyle
import dev.compixel.ui.ore.display.OreDataTable
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreInlineLoading
import dev.compixel.ui.ore.display.OreLoading
import dev.compixel.ui.ore.display.OreLoadingSize
import dev.compixel.ui.ore.display.OreLoadingStatus
import dev.compixel.ui.ore.display.OreMultiSelectDataTable
import dev.compixel.ui.ore.display.OreSingleSelectDataTable
import dev.compixel.ui.ore.display.OreTableColumn
import dev.compixel.ui.ore.display.OreTableSort
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.display.oreSortableColumn
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreBreadcrumb
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OrePagination
import dev.compixel.ui.ore.overlay.OreConfirmLinkText
import dev.compixel.ui.ore.overlay.OrePopover
import dev.compixel.ui.ore.overlay.ProvideConfirmUriHandler
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private data class DemoPathNode(
    val id: String,
    val en: String,
    val zh: String,
    val isFolder: Boolean = true,
    val metaEn: String = "",
    val metaZh: String = "",
    val children: List<DemoPathNode> = emptyList(),
)

private val demoHierarchyRoot =
    DemoPathNode(
        id = "root",
        en = "This PC",
        zh = "此电脑",
        children =
            listOf(
                DemoPathNode(
                    id = "projects",
                    en = "Projects",
                    zh = "项目目录",
                    children =
                        listOf(
                            DemoPathNode(
                                id = "app",
                                en = "NotesApp",
                                zh = "笔记应用",
                                children =
                                    listOf(
                                        DemoPathNode(
                                            id = "src",
                                            en = "Source Code",
                                            zh = "源代码",
                                            children =
                                                listOf(
                                                    DemoPathNode(
                                                        id = "ui",
                                                        en = "UI Components",
                                                        zh = "界面组件",
                                                        children =
                                                            listOf(
                                                                DemoPathNode(
                                                                    id = "navigation",
                                                                    en = "Navigation",
                                                                    zh = "导航模块",
                                                                    children =
                                                                        listOf(
                                                                            DemoPathNode(
                                                                                id = "breadcrumb",
                                                                                en = "Breadcrumb",
                                                                                zh = "面包屑目录",
                                                                                children =
                                                                                    listOf(
                                                                                        DemoPathNode(
                                                                                            id = "themes",
                                                                                            en = "Style Presets",
                                                                                            zh = "样式预设",
                                                                                            children =
                                                                                                listOf(
                                                                                                    DemoPathNode(
                                                                                                        id =
                                                                                                            "dark-theme",
                                                                                                        en =
                                                                                                            "default_theme.json",
                                                                                                        zh =
                                                                                                            "default_theme.json",
                                                                                                        isFolder =
                                                                                                            false,
                                                                                                        metaEn =
                                                                                                            "Config · 2.4 KB",
                                                                                                        metaZh =
                                                                                                            "配置 · 2.4 KB",
                                                                                                    ),
                                                                                                    DemoPathNode(
                                                                                                        id =
                                                                                                            "light-theme",
                                                                                                        en =
                                                                                                            "light_theme.json",
                                                                                                        zh =
                                                                                                            "light_theme.json",
                                                                                                        isFolder =
                                                                                                            false,
                                                                                                        metaEn =
                                                                                                            "Config · 1.7 KB",
                                                                                                        metaZh =
                                                                                                            "配置 · 1.7 KB",
                                                                                                    ),
                                                                                                    DemoPathNode(
                                                                                                        id =
                                                                                                            "layout-tokens",
                                                                                                        en =
                                                                                                            "layout_tokens.css",
                                                                                                        zh =
                                                                                                            "layout_tokens.css",
                                                                                                        isFolder =
                                                                                                            false,
                                                                                                        metaEn =
                                                                                                            "Style · 890 B",
                                                                                                        metaZh =
                                                                                                            "样式 · 890 B",
                                                                                                    ),
                                                                                                ),
                                                                                        ),
                                                                                        DemoPathNode(
                                                                                            id = "breadcrumb-bar",
                                                                                            en = "BreadcrumbBar.kt",
                                                                                            zh = "BreadcrumbBar.kt",
                                                                                            isFolder = false,
                                                                                            metaEn = "Source · 5.4 KB",
                                                                                            metaZh = "源码 · 5.4 KB",
                                                                                        ),
                                                                                    ),
                                                                            ),
                                                                            DemoPathNode(
                                                                                id = "sidebar-kt",
                                                                                en = "Sidebar.kt",
                                                                                zh = "Sidebar.kt",
                                                                                isFolder = false,
                                                                                metaEn = "Source · 3.2 KB",
                                                                                metaZh = "源码 · 3.2 KB",
                                                                            ),
                                                                        ),
                                                                ),
                                                                DemoPathNode(
                                                                    id = "theme-kt",
                                                                    en = "Theme.kt",
                                                                    zh = "Theme.kt",
                                                                    isFolder = false,
                                                                    metaEn = "Source · 2.9 KB",
                                                                    metaZh = "源码 · 2.9 KB",
                                                                ),
                                                            ),
                                                    ),
                                                    DemoPathNode(
                                                        id = "utils",
                                                        en = "Utilities",
                                                        zh = "工具函数",
                                                        children =
                                                            listOf(
                                                                DemoPathNode(
                                                                    id = "date-format",
                                                                    en = "DateFormat.kt",
                                                                    zh = "DateFormat.kt",
                                                                    isFolder = false,
                                                                    metaEn = "Source · 1.5 KB",
                                                                    metaZh = "源码 · 1.5 KB",
                                                                ),
                                                                DemoPathNode(
                                                                    id = "file-hash",
                                                                    en = "FileHash.kt",
                                                                    zh = "FileHash.kt",
                                                                    isFolder = false,
                                                                    metaEn = "Source · 1.2 KB",
                                                                    metaZh = "源码 · 1.2 KB",
                                                                ),
                                                            ),
                                                    ),
                                                    DemoPathNode(
                                                        id = "main-kt",
                                                        en = "Main.kt",
                                                        zh = "Main.kt",
                                                        isFolder = false,
                                                        metaEn = "Source · 4.1 KB",
                                                        metaZh = "源码 · 4.1 KB",
                                                    ),
                                                ),
                                        ),
                                        DemoPathNode(
                                            id = "assets",
                                            en = "Static Assets",
                                            zh = "静态资源",
                                            children =
                                                listOf(
                                                    DemoPathNode(
                                                        id = "app-icon",
                                                        en = "app_icon.svg",
                                                        zh = "app_icon.svg",
                                                        isFolder = false,
                                                        metaEn = "Vector · 1.5 KB",
                                                        metaZh = "矢量 · 1.5 KB",
                                                    ),
                                                    DemoPathNode(
                                                        id = "splash-banner",
                                                        en = "splash_banner.png",
                                                        zh = "splash_banner.png",
                                                        isFolder = false,
                                                        metaEn = "Image · 48.2 KB",
                                                        metaZh = "图片 · 48.2 KB",
                                                    ),
                                                ),
                                        ),
                                        DemoPathNode(
                                            id = "package-json",
                                            en = "package.json",
                                            zh = "package.json",
                                            isFolder = false,
                                            metaEn = "Config · 1.8 KB",
                                            metaZh = "配置 · 1.8 KB",
                                        ),
                                    ),
                            ),
                            DemoPathNode(
                                id = "gallery",
                                en = "Photo Gallery",
                                zh = "相册整理",
                                children =
                                    listOf(
                                        DemoPathNode(
                                            id = "album-index",
                                            en = "album_index.json",
                                            zh = "album_index.json",
                                            isFolder = false,
                                            metaEn = "Config · 980 B",
                                            metaZh = "配置 · 980 B",
                                        ),
                                        DemoPathNode(
                                            id = "export-presets",
                                            en = "export_presets.cfg",
                                            zh = "export_presets.cfg",
                                            isFolder = false,
                                            metaEn = "Config · 1.4 KB",
                                            metaZh = "配置 · 1.4 KB",
                                        ),
                                    ),
                            ),
                            DemoPathNode(
                                id = "workspace-json",
                                en = "workspace.json",
                                zh = "workspace.json",
                                isFolder = false,
                                metaEn = "Config · 3.6 KB",
                                metaZh = "配置 · 3.6 KB",
                            ),
                        ),
                ),
                DemoPathNode(
                    id = "documents",
                    en = "Documents",
                    zh = "我的文档",
                    children =
                        listOf(
                            DemoPathNode(
                                id = "weekly-notes",
                                en = "weekly_notes.md",
                                zh = "weekly_notes.md",
                                isFolder = false,
                                metaEn = "Doc · 4.1 KB",
                                metaZh = "文档 · 4.1 KB",
                            ),
                            DemoPathNode(
                                id = "budget",
                                en = "budget_2026.csv",
                                zh = "budget_2026.csv",
                                isFolder = false,
                                metaEn = "Sheet · 12.4 KB",
                                metaZh = "表格 · 12.4 KB",
                            ),
                        ),
                ),
                DemoPathNode(
                    id = "readme",
                    en = "README.md",
                    zh = "README.md",
                    isFolder = false,
                    metaEn = "Doc · 5.6 KB",
                    metaZh = "文档 · 5.6 KB",
                ),
            ),
    )

private fun resolveNodePath(ids: List<String>): List<DemoPathNode> {
    val chain = mutableListOf(demoHierarchyRoot)
    var current = demoHierarchyRoot
    for (i in 1 until ids.size) {
        val next = current.children.firstOrNull { it.isFolder && it.id == ids[i] } ?: break
        chain += next
        current = next
    }
    return chain
}

@Composable
internal fun BreadcrumbPage(model: DemoModel) {
    val colors = OreTheme.colors
    var pathIds by remember { mutableStateOf(listOf("root", "projects", "app", "src")) }
    var selectedFileId by remember { mutableStateOf<String?>(null) }
    var collapseMode by remember { mutableIntStateOf(0) } // 0 = auto width, 1 = max 3, 2 = max 4
    var barWidthFraction by remember { mutableFloatStateOf(1f) }
    val chain = remember(pathIds) { resolveNodePath(pathIds) }
    val current = chain.last()
    val maxVisible: Int? =
        when (collapseMode) {
            0 -> null
            1 -> 3
            else -> 4
        }
    val selectedFile =
        remember(current, selectedFileId) {
            current.children.firstOrNull { !it.isFolder && it.id == selectedFileId }
        }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Breadcrumb", "面包屑"),
            subtitle =
                model.tr(
                    "Single-line path trail that automatically collapses into `...` when exceeding available width.",
                    "单行路径导航：宽度超出容器时自动折叠中间层级进 `...` 下拉菜单，也可指定最大可见级数。",
                ),
            apiTag = "OreBreadcrumb",
        )
        ShowcaseGroup(
            title = model.tr("File explorer drill-down", "文件浏览器风格层级钻取"),
            description =
                model.tr(
                    "Click folders below to browse deeper, click any ancestor or `...` in the address bar to jump back, or drag the width slider to test automatic width collapsing.",
                    "点击下方文件夹进入子级、点击文件选中，点击地址栏父级或 `...` 跨级回跳；拖动宽度滑块可实时查看超宽自动折叠效果。",
                ),
        ) {
            OreSegmentedButton(
                options =
                    listOf(
                        model.tr("Auto width", "自动折叠"),
                        model.tr("Max 3", "限 3 级"),
                        model.tr("Max 4", "限 4 级"),
                    ),
                selectedIndex = collapseMode,
                onSelectionChange = { collapseMode = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreText(
                    model.tr("Explorer width", "模拟窗口宽度"),
                    style = OreTheme.typography.label,
                    color = colors[OreColors.mutedText],
                )
                OreSlider(
                    value = barWidthFraction,
                    onValueChange = { barWidthFraction = it },
                    modifier = Modifier.weight(1f),
                    valueRange = 0.45f..1f,
                )
                OreText(
                    "${(barWidthFraction * 100).roundToInt()}%",
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreSurface(Modifier.fillMaxWidth(barWidthFraction), style = OreSurfaceStyle.Flat) {
                Column(Modifier.fillMaxWidth()) {
                    // Explorer address bar: [↑] [Home] [ Recessed OreBreadcrumb ]
                    Row(
                        Modifier.fillMaxWidth().padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreIconButton(
                            model.tr("Up one level", "返回上一级"),
                            {
                                if (pathIds.size > 1) {
                                    pathIds = pathIds.dropLast(1)
                                    selectedFileId = null
                                }
                            },
                            enabled = pathIds.size > 1,
                            style = OreButtonStyle.InlineTonal,
                        ) {
                            OreIcon(OreGlyph.ArrowUp)
                        }
                        OreIconButton(
                            model.tr("This PC", "此电脑"),
                            {
                                pathIds = listOf("root")
                                selectedFileId = null
                            },
                            enabled = pathIds.size > 1,
                            style = OreButtonStyle.InlineTonal,
                        ) {
                            OreIcon(OreGlyph.Home)
                        }
                        OreSurface(Modifier.weight(1f), style = OreSurfaceStyle.Recessed) {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 3.dp)) {
                                OreBreadcrumb(
                                    items = chain,
                                    onSelect = { index ->
                                        pathIds = pathIds.take(index + 1)
                                        selectedFileId = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    itemLabel = { model.tr(it.en, it.zh) },
                                    maxVisibleItems = maxVisible,
                                )
                            }
                        }
                    }
                    OreDivider()
                    // Explorer Details column header
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText(
                            model.tr("Name", "名称"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                        OreText(
                            model.tr("Type / Size", "类型 / 大小"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreDivider()
                    // Folder & file entries
                    current.children.forEachIndexed { index, entry ->
                        val isSelected = !entry.isFolder && selectedFileId == entry.id
                        OreListItem(
                            selected = isSelected,
                            onClick = {
                                if (entry.isFolder) {
                                    pathIds = pathIds + entry.id
                                    selectedFileId = null
                                } else {
                                    selectedFileId = entry.id
                                }
                            },
                            striped = index % 2 == 1,
                        ) {
                            OreIcon(
                                if (entry.isFolder) OreGlyph.Folder else OreGlyph.Document,
                                Modifier.size(10.dp),
                                color =
                                    if (entry.isFolder) colors[OreColors.indicator] else colors[OreColors.mutedText],
                            )
                            OreText(
                                model.tr(entry.en, entry.zh),
                                Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta =
                                if (entry.isFolder) {
                                    model.tr("${entry.children.size} items", "${entry.children.size} 项")
                                } else {
                                    model.tr(entry.metaEn, entry.metaZh)
                                }
                            OreText(
                                meta,
                                style = OreTheme.typography.caption,
                                color = colors[OreColors.mutedText],
                                maxLines = 1,
                            )
                            if (entry.isFolder) {
                                OreIcon(OreGlyph.ChevronRight, Modifier.size(7.dp), color = colors[OreColors.mutedText])
                            }
                        }
                    }
                    OreDivider()
                    // Explorer status bar
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val statusText =
                            if (selectedFile != null) {
                                model.tr(
                                    "${current.children.size} items · Selected: ${selectedFile.en}",
                                    "共 ${current.children.size} 项 · 已选中：${selectedFile.zh}",
                                )
                            } else {
                                model.tr(
                                    "${current.children.size} items · Click a folder to open",
                                    "共 ${current.children.size} 项 · 点击文件夹进入下一级",
                                )
                            }
                        OreText(
                            statusText,
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CodeSnippetPage(model: DemoModel) {
    val colors = OreTheme.colors
    var multiLineWrap by remember { mutableStateOf(false) }
    val copyText = model.tr("Copy", "复制")
    val copiedText = model.tr("Copied", "已复制")
    val expandText = model.tr("Show more", "展开全部")
    val collapseText = model.tr("Show less", "收起")

    val jsonSample =
        """
        {
          "format": 1,
          "name": "Soft UI Clicks",
          "extends": "default",
          "endpoint": "https://cdn.example.com/assets/themes/v3/sound-presets/soft-ui-clicks-manifest.json?locale=zh_cn&checksum=9f86d081",
          "sounds": {
            "click": "example:sounds/ui/soft_click.ogg",
            "toggle": { "id": "minecraft:block.lever.click", "volume": 0.25, "pitch": 1.1 },
            "step": "none",
            "menu": { "id": "minecraft:ui.button.click", "pitch": 0.95 },
            "confirm": { "id": "example:sounds/ui/confirm_chime.ogg", "volume": 0.4, "pitch": 1.0 },
            "cancel": { "id": "example:sounds/ui/cancel_tick.ogg", "volume": 0.3, "pitch": 0.85 }
          },
          "fallback": {
            "retryAttempts": 3,
            "timeoutMs": 5000,
            "cacheDir": "/var/cache/compixel/themes/presets/soft-ui-clicks/decoded-buffers",
            "hotReload": true
          }
        }
        """
            .trimIndent()

    val styledJson =
        remember(colors) {
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append("{") }
                withStyle(SpanStyle(color = colors[OreColors.indicator])) { append("\"host\"") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append(": ") }
                withStyle(SpanStyle(color = colors[OreColors.text])) { append("\"localhost\"") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append(", ") }
                withStyle(SpanStyle(color = colors[OreColors.indicator])) { append("\"port\"") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append(": ") }
                withStyle(SpanStyle(color = colors[OreColors.warning])) { append("8080") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append("}") }
            }
        }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Code snippet", "代码片段"),
            subtitle =
                model.tr(
                    "Copyable monospace snippets in Inline, SingleLine, and collapsible MultiLine variants supporting String and AnnotatedString.",
                    "提供行内、单行与可折叠多行三种等宽代码片段，支持纯文本与 AnnotatedString 富文本着色，一键复制纯净文本。",
                ),
            apiTag = "OreCodeSnippet",
        )
        ShowcaseGroup(
            title = model.tr("Inline & Single-line", "行内与单行代码片段"),
            description = model.tr("Click inline tokens or the trailing copy button.", "点击行内词条或右侧复制按钮即可写入剪贴板。"),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                OreText(model.tr("Reload packs with", "执行资源重载："), Modifier.align(Alignment.CenterVertically))
                OreCodeSnippet(
                    code = "F3 + T",
                    style = OreCodeSnippetStyle.Inline,
                    copyLabel = copyText,
                    copiedLabel = copiedText,
                )
                OreText(model.tr("or override", "或覆写路径"), Modifier.align(Alignment.CenterVertically))
                OreCodeSnippet(
                    code = "compixel:sounds/default.json",
                    style = OreCodeSnippetStyle.Inline,
                    copyLabel = copyText,
                    copiedLabel = copiedText,
                )
            }
            OreCodeSnippet(
                code =
                    "./gradlew :desktop:run --console=plain -PcompixelTargets=none --args=\"--theme=default --locale=zh_cn --scale=1.5\"",
                style = OreCodeSnippetStyle.SingleLine,
                copyLabel = copyText,
                copiedLabel = copiedText,
            )
            OreCodeSnippet(
                code = styledJson,
                style = OreCodeSnippetStyle.SingleLine,
                copyLabel = copyText,
                copiedLabel = copiedText,
            )
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Multi-line with fade & dual-axis scroll", "多行代码块（渐变展开与双向滚动）"),
            description =
                model.tr(
                    "Smooth bottom fade when collapsed, horizontal scrollbar for long lines, and bounded vertical scrolling when expanded.",
                    "折叠态底部柔和渐变过渡；未开启自动换行时支持横向滚动，展开超长代码后支持纵向滚动。",
                ),
            trailing = {
                OreCheckbox(
                    multiLineWrap,
                    { multiLineWrap = it },
                    label = model.tr("Word wrap", "自动换行"),
                )
            },
        ) {
            OreCodeSnippet(
                code = jsonSample,
                style = OreCodeSnippetStyle.MultiLine,
                collapsedMaxLines = 5,
                expandedMaxHeight = 132.dp,
                softWrap = multiLineWrap,
                copyLabel = copyText,
                copiedLabel = copiedText,
                expandLabel = expandText,
                collapseLabel = collapseText,
            )
        }
    }
}

private data class DemoServiceRow(
    val id: String,
    val nameEn: String,
    val nameZh: String,
    val cpu: Int,
    val memoryMb: Int,
    val statusEn: String,
    val statusZh: String,
    val tone: OreTone,
)

private val demoServices =
    listOf(
        DemoServiceRow("api-gateway", "API Gateway", "API 网关", 94, 480, "High", "高负载", OreTone.Warning),
        DemoServiceRow("auth-service", "Auth Service", "认证服务", 36, 120, "Running", "运行中", OreTone.Success),
        DemoServiceRow("search-index", "Search Indexer", "搜索索引", 68, 240, "Running", "运行中", OreTone.Success),
        DemoServiceRow("mail-worker", "Mail Worker", "邮件队列", 12, 60, "Idle", "空闲", OreTone.Neutral),
        DemoServiceRow("media-encoder", "Media Encoder", "媒体转码", 100, 520, "Overload", "过载", OreTone.Danger),
        DemoServiceRow("cache-store", "Cache Store", "缓存服务", 54, 320, "Running", "运行中", OreTone.Success),
        DemoServiceRow("backup-sync", "Backup Sync", "自动备份", 81, 160, "Syncing", "同步中", OreTone.Info),
        DemoServiceRow("log-collector", "Log Collector", "日志采集", 29, 110, "Running", "运行中", OreTone.Success),
        DemoServiceRow("metrics-hub", "Metrics Hub", "监控指标", 44, 190, "Running", "运行中", OreTone.Success),
        DemoServiceRow("cdn-edge", "CDN Edge", "边缘缓存", 63, 275, "Running", "运行中", OreTone.Success),
        DemoServiceRow("task-runner", "Task Runner", "定时调度", 18, 85, "Idle", "空闲", OreTone.Neutral),
    )

@Composable
internal fun DataTablePage(model: DemoModel) {
    val colors = OreTheme.colors
    var selectionMode by remember { mutableIntStateOf(2) } // 0 = None, 1 = Single, 2 = Multi
    var showSearch by remember { mutableStateOf(true) }
    var showSelectionBar by remember { mutableStateOf(true) }
    var sortable by remember { mutableStateOf(true) }
    var filter by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf<OreTableSort?>(null) }
    var singleSelected by remember { mutableStateOf<Any?>("api-gateway") }
    var pausedIds by remember { mutableStateOf(emptySet<Any>()) }

    val filtered =
        remember(filter, showSearch, model.locale) {
            val q = if (showSearch) filter.trim() else ""
            if (q.isEmpty()) demoServices
            else demoServices.filter { it.nameEn.contains(q, true) || it.nameZh.contains(q, true) }
        }

    fun togglePaused(ids: Collection<Any>) {
        if (ids.isEmpty()) return
        val allPaused = ids.all { it in pausedIds }
        pausedIds = if (allPaused) pausedIds - ids.toSet() else pausedIds + ids
    }

    val columns =
        listOf(
            if (sortable) {
                oreSortableColumn<DemoServiceRow, String>(
                    id = "name",
                    header = model.tr("Service", "服务名称"),
                    sortBy = { model.tr(it.nameEn, it.nameZh) },
                    weight = 1.6f,
                ) {
                    OreText(model.tr(it.nameEn, it.nameZh), maxLines = 1)
                }
            } else {
                OreTableColumn<DemoServiceRow>(
                    id = "name",
                    header = model.tr("Service", "服务名称"),
                    weight = 1.6f,
                ) {
                    OreText(model.tr(it.nameEn, it.nameZh), maxLines = 1)
                }
            },
            if (sortable) {
                oreSortableColumn<DemoServiceRow, Int>(
                    id = "cpu",
                    header = model.tr("CPU", "CPU"),
                    sortBy = { it.cpu },
                    width = 48.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.cpu}%", style = OreTheme.typography.mono)
                }
            } else {
                OreTableColumn<DemoServiceRow>(
                    id = "cpu",
                    header = model.tr("CPU", "CPU"),
                    width = 48.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.cpu}%", style = OreTheme.typography.mono)
                }
            },
            if (sortable) {
                oreSortableColumn<DemoServiceRow, Int>(
                    id = "memory",
                    header = model.tr("Mem", "内存"),
                    sortBy = { it.memoryMb },
                    width = 56.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.memoryMb}M", style = OreTheme.typography.mono, color = colors[OreColors.mutedText])
                }
            } else {
                OreTableColumn<DemoServiceRow>(
                    id = "memory",
                    header = model.tr("Mem", "内存"),
                    width = 56.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.memoryMb}M", style = OreTheme.typography.mono, color = colors[OreColors.mutedText])
                }
            },
            OreTableColumn<DemoServiceRow>(
                id = "status",
                header = model.tr("Status", "状态"),
                width = 54.dp,
                alignment = Alignment.End,
            ) { row ->
                val paused = row.id in pausedIds
                OreBadge(
                    text = if (paused) model.tr("Paused", "已暂停") else model.tr(row.statusEn, row.statusZh),
                    tone = if (paused) OreTone.Neutral else row.tone,
                )
            },
        )

    val toolbarSlot: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? =
        if (showSearch) {
            {
                OreTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    modifier = Modifier.weight(1f),
                    placeholder = model.tr("Filter services...", "筛选服务..."),
                    leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
                )
                OreText(
                    "${filtered.size} " + model.tr("rows", "项"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
            }
        } else {
            null
        }

    val activeSort = if (sortable) sort else null
    val apiTag =
        when (selectionMode) {
            0 -> "OreDataTable"
            1 -> "OreSingleSelectDataTable"
            else -> "OreMultiSelectDataTable"
        }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShowcasePageHeader(
            title = model.tr("Data table", "数据表格"),
            subtitle =
                model.tr(
                    "Shared table engine composed into base, single-select, and multi-select variants with configurable search, selection bar, and header sorting.",
                    "共享同一底层表格内核，按需组合基础表、单选表与多选表，支持灵活开关搜索栏、已选操作栏与表头排序。",
                ),
            apiTag = apiTag,
        )
        OreSegmentedButton(
            options =
                listOf(
                    model.tr("No selection", "无选择"),
                    model.tr("Single select", "单选"),
                    model.tr("Multi select", "多选"),
                ),
            selectedIndex = selectionMode,
            onSelectionChange = { selectionMode = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(showSearch, { showSearch = it }, label = model.tr("Search bar", "搜索框"))
            OreCheckbox(
                showSelectionBar,
                { showSelectionBar = it },
                enabled = selectionMode != 0,
                label = model.tr("Selection bar", "已选栏"),
            )
            OreCheckbox(sortable, { sortable = it }, label = model.tr("Header sort", "表头排序"))
        }
        when (selectionMode) {
            0 ->
                OreDataTable(
                    items = filtered,
                    columns = columns,
                    key = { it.id },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    sort = activeSort,
                    onSortChange = { sort = it },
                    toolbar = toolbarSlot,
                )
            1 ->
                OreSingleSelectDataTable(
                    items = filtered,
                    columns = columns,
                    key = { it.id },
                    selectedKey = singleSelected,
                    onSelectionChange = { singleSelected = it },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    sort = activeSort,
                    onSortChange = { sort = it },
                    toolbar = toolbarSlot,
                    selectionActions =
                        if (showSelectionBar) {
                            { selectedKey, clear ->
                                val isPaused = selectedKey != null && selectedKey in pausedIds
                                OreButton(
                                    if (isPaused) model.tr("Resume", "恢复") else model.tr("Pause", "暂停"),
                                    { selectedKey?.let { togglePaused(listOf(it)) } },
                                    enabled = selectedKey != null,
                                    style = OreButtonStyle.InlinePrimary,
                                    leadingIcon = { OreIcon(if (isPaused) OreGlyph.Play else OreGlyph.Pause) },
                                )
                                OreButton(
                                    model.tr("Clear", "取消"),
                                    clear,
                                    enabled = selectedKey != null,
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        } else {
                            null
                        },
                    selectionSummary = { key ->
                        val row = demoServices.firstOrNull { it.id == key }
                        if (row != null) {
                            model.tr("Selected: ${row.nameEn}", "已选：${row.nameZh}")
                        } else {
                            model.tr("None selected", "未选择")
                        }
                    },
                )
            else ->
                OreMultiSelectDataTable(
                    items = filtered,
                    columns = columns,
                    key = { it.id },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    selectedKeys = model.dataTableSelected,
                    onSelectionChange = { model.dataTableSelected = it },
                    sort = activeSort,
                    onSortChange = { sort = it },
                    toolbar = toolbarSlot,
                    batchActions =
                        if (showSelectionBar) {
                            { count, clear ->
                                val allPaused = count > 0 && model.dataTableSelected.all { it in pausedIds }
                                OreButton(
                                    if (allPaused) model.tr("Resume", "批量恢复") else model.tr("Pause", "批量暂停"),
                                    { togglePaused(model.dataTableSelected) },
                                    enabled = count > 0,
                                    style = OreButtonStyle.InlinePrimary,
                                    leadingIcon = { OreIcon(if (allPaused) OreGlyph.Play else OreGlyph.Pause) },
                                )
                                OreButton(
                                    model.tr("Cancel", "取消"),
                                    clear,
                                    enabled = count > 0,
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        } else {
                            null
                        },
                    selectionSummary = { n -> model.tr("$n selected", "已选 $n 项") },
                )
        }
    }
}

@Composable
internal fun LinkPage(model: DemoModel) {
    val colors = OreTheme.colors
    var clicks by remember { mutableIntStateOf(0) }
    val confirmText =
        OreConfirmLinkText(
            title = model.tr("Open external link?", "打开外部链接？"),
            description =
                model.tr(
                    "You are about to open an external page in your default browser:",
                    "即将在系统默认浏览器中打开以下外部页面：",
                ),
            cancel = model.tr("Cancel", "取消"),
            copy = model.tr("Copy link", "复制链接"),
            copied = model.tr("Copied", "已复制"),
            open = model.tr("Open", "打开浏览器"),
            close = model.tr("Close", "关闭"),
        )

    ProvideConfirmUriHandler(text = confirmText) {
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        ShowcaseScrollPage {
            ShowcasePageHeader(
                title = model.tr("Link & Link Confirmation", "文本链接与外链确认"),
                subtitle =
                    model.tr(
                        "Zero-chrome text links (OreLink) plus OreConfirmLinkDialog / ProvideConfirmUriHandler for unified external URL confirmation.",
                        "纯文本链接（OreLink）与配套外链确认框（ProvideConfirmUriHandler），统一接管按钮和链接的外链跳转。",
                    ),
                apiTag = "OreLink · ProvideConfirmUriHandler",
            )
            ShowcaseGroup(
                title = model.tr("Standalone & inline text links", "独立与行内文本链接"),
                description =
                    model.tr(
                        "Hover underlines standalone links; inline prose links stay underlined for clear affordance.",
                        "独立链接悬停显示下划线，行内正文链接保持下划线以区分普通文字。",
                    ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreLink(model.tr("Action link", "站内动作链接"), onClick = { clicks++ })
                    OreLink(
                        model.tr("CompixelUI GitHub", "CompixelUI 仓库"),
                        url = DemoExternalLink.GitHub.url,
                    )
                    OreLink(model.tr("Disabled link", "禁用链接"), onClick = {}, enabled = false)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OreText(model.tr("Read the", "完整说明请查看"), color = colors[OreColors.mutedText])
                    OreLink(
                        model.tr("theme documentation", "主题与音效文档"),
                        url = "https://github.com/Frostbite-time/CompixelUI/blob/0.3.0/docs/zh-CN/themes.md",
                        inline = true,
                    )
                    OreText(model.tr("for JSON formats.", "了解 JSON 配置格式。"), color = colors[OreColors.mutedText])
                }
                OreText(
                    model.tr("Internal link clicks: ", "动作链接点击次数：") + clicks,
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreDivider()
            ShowcaseGroup(
                title =
                    model.tr(
                        "Unified confirmation via ProvideConfirmUriHandler",
                        "通过 ProvideConfirmUriHandler 统一接管确认框",
                    ),
                description =
                    model.tr(
                        "Any OreButton or OreLink inside ProvideConfirmUriHandler gets an OreUI confirmation modal automatically — no dedicated LinkButton needed.",
                        "包裹在 ProvideConfirmUriHandler 内的任意 OreButton 或 OreLink 调用 LocalUriHandler 时都会自动弹出 OreUI 确认框。",
                    ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreButton(
                        model.tr("Open via Ghost button", "Ghost 按钮打开外链"),
                        onClick = { uriHandler.openUri(DemoExternalLink.GitHub.url) },
                        style = OreButtonStyle.Ghost,
                        trailingIcon = { OreIcon(OreGlyph.Link) },
                    )
                    OreButton(
                        model.tr("Open via Primary button", "主按钮打开外链"),
                        onClick = { uriHandler.openUri("https://carbondesignsystem.com/components/link/usage/") },
                        style = OreButtonStyle.Primary,
                        trailingIcon = { OreIcon(OreGlyph.Link) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun LoadingPage(model: DemoModel) {
    val colors = OreTheme.colors
    var simulateError by remember { mutableStateOf(false) }
    var actionStatus by remember { mutableStateOf<OreLoadingStatus?>(null) }
    var actionRun by remember { mutableIntStateOf(0) }
    var showOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(actionRun) {
        if (actionRun > 0) {
            actionStatus = OreLoadingStatus.Active
            delay(1100)
            actionStatus = if (simulateError) OreLoadingStatus.Error else OreLoadingStatus.Finished
        }
    }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Loading & Inline loading", "加载动画与行内加载"),
            subtitle =
                model.tr(
                    "Pixel spinner loaders, region overlays, and inline status feedback.",
                    "像素旋转加载、区域遮罩与行内三态反馈。",
                ),
            apiTag = "OreLoading · OreInlineLoading",
        )
        ShowcaseGroup(
            title = model.tr("Inline loading (OreInlineLoading)", "行内加载（OreInlineLoading）"),
            description =
                model.tr(
                    "Compact single-line async feedback (Active -> Finished / Error).",
                    "单行局部异步反馈（加载中 → 完成 / 失败）。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OreSegmentedButton(
                    options = listOf(model.tr("Success", "模拟成功"), model.tr("Error", "模拟失败")),
                    selectedIndex = if (simulateError) 1 else 0,
                    onSelectionChange = { simulateError = it == 1 },
                    modifier = Modifier.width(136.dp),
                )
                if (actionStatus == null) {
                    OreButton(
                        model.tr("Export report", "导出报表"),
                        { actionRun++ },
                        style = OreButtonStyle.Primary,
                    )
                } else {
                    OreInlineLoading(
                        status = actionStatus!!,
                        description =
                            when (actionStatus!!) {
                                OreLoadingStatus.Active -> model.tr("Exporting report...", "正在导出报表...")
                                OreLoadingStatus.Finished -> model.tr("Exported successfully", "导出成功")
                                OreLoadingStatus.Error -> model.tr("Network unreachable", "网络连接失败")
                            },
                    )
                    if (actionStatus != OreLoadingStatus.Active) {
                        OreLink(model.tr("Reset", "重置"), { actionStatus = null })
                    }
                }
            }
            OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreInlineLoading(OreLoadingStatus.Active, model.tr("Syncing...", "同步中..."))
                    OreInlineLoading(OreLoadingStatus.Finished, model.tr("Saved", "已保存"))
                    OreInlineLoading(OreLoadingStatus.Error, model.tr("Timed out", "连接超时"))
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Standalone & Overlay loading (OreLoading)", "独立加载与遮罩层（OreLoading）"),
            description =
                model.tr(
                    "Small / Medium / Large pixel-aligned spinners plus an optional scrim overlay that blocks interaction while loading.",
                    "提供小 / 中 / 大三种尺寸像素旋转器，并支持整块区域半透遮罩加载。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                OreLoading(size = OreLoadingSize.Small, label = model.tr("Small", "小"))
                OreLoading(size = OreLoadingSize.Medium, label = model.tr("Medium", "中"))
                OreLoading(size = OreLoadingSize.Large, label = model.tr("Large", "大"), tone = OreTone.Primary)
                Spacer(Modifier.weight(1f))
                OreButton(
                    if (showOverlay) model.tr("Hide overlay", "关闭遮罩") else model.tr("Preview overlay", "演示遮罩层"),
                    { showOverlay = !showOverlay },
                    style = OreButtonStyle.Secondary,
                )
            }
            Box(Modifier.fillMaxWidth().height(76.dp)) {
                OreSurface(Modifier.fillMaxSize(), style = OreSurfaceStyle.Recessed) {
                    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        OreText(model.tr("Project summary panel", "项目概览面板"), style = OreTheme.typography.label)
                        OreText(
                            model.tr(
                                "Underlying content stays visible behind the scrim while input is locked.",
                                "开启遮罩后底层内容隐约可见且输入被拦截。",
                            ),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
                if (showOverlay) {
                    OreLoading(
                        label = model.tr("Loading summary...", "正在载入数据..."),
                        size = OreLoadingSize.Medium,
                        overlay = true,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PaginationPage(model: DemoModel) {
    val total = 128
    val startIndex = ((model.paginationPage - 1) * model.paginationPageSize).coerceIn(0, total)
    val endIndex = (startIndex + model.paginationPageSize).coerceAtMost(total)
    val pageItemCount = (endIndex - startIndex).coerceAtLeast(0)
    val listState = rememberLazyListState()
    val showScrollbar by remember { derivedStateOf { listState.canScrollForward || listState.canScrollBackward } }
    LaunchedEffect(model.paginationPage, model.paginationPageSize) { listState.scrollToItem(0) }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Pagination", "分页器"),
            subtitle =
                model.tr(
                    "Unified pagination bar with per-page selector, item range readout, editable page jump field with dropdown picker, and previous/next controls.",
                    "包含每页条数切换、条目区间统计、支持直接输入与下拉选择的页码跳转框，以及上下翻页按钮的统一分页条。",
                ),
            apiTag = "OrePagination",
        )
        ShowcaseGroup(
            title = model.tr("Interactive paged slice", "分页列表联动演示"),
            description =
                model.tr(
                    "Type a page number and press Enter, pick from the chevron menu, or step pages; all items in the current page scroll inside the bounded list.",
                    "支持直接输入页码回车跳转、点击右侧箭头展开选择或上下翻页；当前页全部条目在限高列表内可滚动查看。",
                ),
        ) {
            OrePagination(
                page = model.paginationPage,
                totalItems = total,
                pageSize = model.paginationPageSize,
                onPageChange = { model.paginationPage = it },
                pageSizeOptions = listOf(10, 20, 50),
                onPageSizeChange = { nextSize ->
                    model.paginationPageSize = nextSize
                    model.paginationPage = 1
                },
                itemsRangeLabel = { s, e, t -> model.tr("$s-$e of $t", "第 $s–$e 项，共 $t 项") },
                pageSizeLabel = model.tr("Per page", "每页"),
                previousDescription = model.tr("Previous page", "上一页"),
                nextDescription = model.tr("Next page", "下一页"),
                pageMenuDescription = model.tr("Select page", "选择页码"),
            )
            OreSurface(Modifier.fillMaxWidth().height(168.dp), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        Modifier.fillMaxSize()
                            .padding(end = if (showScrollbar) OreTheme.metrics.scrollbarWidth else 0.dp),
                        state = listState,
                    ) {
                        items(pageItemCount, key = { offset -> startIndex + offset }) { offset ->
                            val number = startIndex + offset + 1
                            OreListItem(
                                headline = model.tr("Document #$number", "文档记录 #$number"),
                                supportingText =
                                    model.tr(
                                        "Page ${model.paginationPage} · Row ${offset + 1}",
                                        "第 ${model.paginationPage} 页 · 第 ${offset + 1} 条",
                                    ),
                                striped = offset % 2 == 1,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (showScrollbar) {
                        OreScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Empty dataset state", "空数据边界态"),
            description =
                model.tr("Gracefully disables step controls when totalItems == 0.", "当总数为 0 时安全禁用翻页控件并显示空提示。"),
        ) {
            OrePagination(
                page = 1,
                totalItems = 0,
                pageSize = 20,
                onPageChange = {},
                emptyLabel = model.tr("0 items", "暂无条目"),
            )
        }
    }
}

@Composable
internal fun PopoverPage(model: DemoModel) {
    val colors = OreTheme.colors
    var filterOpen by remember { mutableStateOf(false) }
    var quickOpen by remember { mutableStateOf(false) }
    var onlyUnread by remember { mutableStateOf(true) }
    var includeArchived by remember { mutableStateOf(false) }
    var threshold by remember { mutableFloatStateOf(0.5f) }
    var appliedSummary by remember { mutableStateOf("") }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Popover", "气泡浮层"),
            subtitle =
                model.tr(
                    "Controlled general-purpose floating surface (2 dp rounding, hairline border, soft shadow, optional caret) for interactive mini-forms and quick controls.",
                    "独立受控弹出气泡容器（2dp 轻圆角、细描边、单层柔影、可选指向箭头），可承载筛选表单、滑块与快捷操作。",
                ),
            apiTag = "OrePopover",
        )
        ShowcaseGroup(
            title = model.tr("Interactive form popover (with caret)", "交互表单气泡（带指向箭头）"),
            description =
                model.tr(
                    "Click the button to open; dismiss by clicking Apply, clicking outside, or pressing Escape.",
                    "点击按钮弹出，支持点击应用、点击外部空白处或按 Esc 关闭。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OreButton(
                        model.tr("Filter options", "筛选条件"),
                        { filterOpen = !filterOpen },
                        style = OreButtonStyle.Primary,
                        leadingIcon = { OreIcon(OreGlyph.Funnel) },
                    )
                    OrePopover(
                        expanded = filterOpen,
                        onDismissRequest = { filterOpen = false },
                        caret = true,
                        maxWidth = 196.dp,
                    ) {
                        OreText(model.tr("Filter messages", "筛选列表"), style = OreTheme.typography.title)
                        OreCheckbox(
                            checked = onlyUnread,
                            onCheckedChange = { onlyUnread = it },
                            label = model.tr("Unread only", "仅显示未读"),
                        )
                        OreCheckbox(
                            checked = includeArchived,
                            onCheckedChange = { includeArchived = it },
                            label = model.tr("Include archived", "包含已归档"),
                        )
                        OreDivider()
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OreButton(
                                model.tr("Reset", "重置"),
                                {
                                    onlyUnread = true
                                    includeArchived = false
                                },
                                style = OreButtonStyle.InlineTonal,
                            )
                            OreButton(
                                model.tr("Apply", "应用"),
                                {
                                    appliedSummary =
                                        model.tr(
                                            "Applied: unread=$onlyUnread, archived=$includeArchived",
                                            "已应用：仅未读=$onlyUnread，含归档=$includeArchived",
                                        )
                                    filterOpen = false
                                },
                                style = OreButtonStyle.InlinePrimary,
                            )
                        }
                    }
                }
                Box {
                    OreButton(
                        model.tr("Quick settings (no caret)", "快捷调节（无箭头）"),
                        { quickOpen = !quickOpen },
                        style = OreButtonStyle.Secondary,
                        leadingIcon = { OreIcon(OreGlyph.Sliders) },
                    )
                    OrePopover(
                        expanded = quickOpen,
                        onDismissRequest = { quickOpen = false },
                        caret = false,
                        maxWidth = 184.dp,
                    ) {
                        OreText(model.tr("Playback volume", "播放音量上限"), style = OreTheme.typography.label)
                        OreSlider(
                            value = threshold,
                            onValueChange = { threshold = it },
                            modifier = Modifier.width(156.dp),
                        )
                        OreText(
                            "${(threshold * 100).toInt()}%",
                            style = OreTheme.typography.mono,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
            }
            if (appliedSummary.isNotEmpty()) {
                OreText(appliedSummary, style = OreTheme.typography.caption, color = colors[OreColors.indicator])
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Relation to OreToggletip", "与 OreToggletip 的关系"),
            description =
                model.tr(
                    "OreToggletip is a click-toggle convenience built directly on OrePopover for help icons and persistent tips.",
                    "OreToggletip 直接基于 OrePopover 封装，专门用于问号图标点击展开的说明气泡。",
                ),
        ) {
            OreLink(
                model.tr("Jump to Tooltip & Toggletip showcase →", "前往「悬停提示与点击提示」页查看 OreToggletip →"),
                onClick = { model.page = DemoPage.Tooltips },
            )
        }
    }
}
