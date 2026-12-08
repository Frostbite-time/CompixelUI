@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.demo.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreColorPicker
import dev.compixel.ui.ore.input.OreDoubleField
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreLongField
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.inventory.OreSlotGroup
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreCardStyle
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreScreen
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.layout.OreToolbar
import dev.compixel.ui.ore.layout.OreVerticalDivider
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.navigation.OreTabStyle
import dev.compixel.ui.ore.navigation.OreTreeNode
import dev.compixel.ui.ore.navigation.OreTreeView
import dev.compixel.ui.ore.overlay.OreContextMenuArea
import dev.compixel.ui.ore.overlay.OreDialog
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.overlay.OreWindow
import dev.compixel.ui.ore.scroll.OreScrollTrack
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.scroll.OreScrollbarStyle
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreChip
import dev.compixel.ui.ore.selection.OreChipGroup
import dev.compixel.ui.ore.selection.OreRadioButton
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreFontStyle
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

/** Default preview exercises the same Ore components shipped to consumer mods. */
@Composable
fun OreDemoScreen(
    model: DemoModel,
    tooltipItem: (@Composable (Modifier) -> Unit)? = null,
    slotItem: (@Composable (Int, Modifier) -> Unit)? = null,
    nativeContent: (@Composable (Modifier) -> Unit)? = null,
) {
    val zh = model.locale == "zh_cn"
    val hasNative = nativeContent != null
    val allEntries = remember(hasNative) { showcaseCatalog.filter { hasNative || !it.requiresNativeItems } }
    OreTheme(OreColors.scheme(model.scheme), fontStyle = model.fontStyle) {
        OreScreen(
            "CompixelUI",
            maxWidth = 640.dp,
            maxHeight = 460.dp,
            actions = {
                val isPixel = model.fontStyle == OreFontStyle.Pixel
                OreTooltip(
                    if (isPixel) model.tr("Font: Pixel · Click to switch to Modern", "当前字体：像素体 · 点击切换现代体")
                    else model.tr("Font: Modern · Click to switch to Pixel", "当前字体：现代体 · 点击切换像素体"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreButton(
                        if (isPixel) model.tr("Pixel", "像素体") else model.tr("Modern", "现代体"),
                        { model.fontStyle = if (isPixel) OreFontStyle.Modern else OreFontStyle.Pixel },
                        style = OreButtonStyle.InlineTonal,
                    )
                }
                val isDark = model.scheme == "default"
                OreTooltip(
                    if (isDark) model.tr("Theme: Dark · Click to switch to Light", "当前主题：深色 · 点击切换浅色")
                    else model.tr("Theme: Light · Click to switch to Dark", "当前主题：浅色 · 点击切换深色"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreButton(
                        if (isDark) model.tr("Dark", "深色") else model.tr("Light", "浅色"),
                        { model.scheme = if (isDark) "light" else "default" },
                        style = OreButtonStyle.InlineTonal,
                    )
                }
                OreTooltip(
                    if (zh) "当前语言：简体中文 · 点击切换 English" else "Language: English · Click to switch to 简体中文",
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreButton(
                        if (zh) "中文" else "EN",
                        { model.locale = if (zh) "en_us" else "zh_cn" },
                        style = OreButtonStyle.InlineTonal,
                    )
                }
            },
            footer = {
                val readyCount = allEntries.count { it.status == ShowcaseStatus.Ready }
                val plannedCount = allEntries.count { it.status == ShowcaseStatus.Planned }
                OreBadge("ORE UI", tone = OreTone.Primary)
                OreBadge("MIT", tone = OreTone.Neutral)
                OreText(
                    model.tr(
                        "$readyCount live · $plannedCount planned",
                        "$readyCount 已实现 · $plannedCount 待补占位",
                    ),
                    style = OreTheme.typography.caption,
                    color = OreTheme.colors[OreColors.mutedText],
                )
                Spacer(Modifier.weight(1f))
                FooterLinkIcon(
                    tooltip = model.tr("GitHub · Frostbite-time/CompixelUI", "GitHub · 开源仓库"),
                    description = "GitHub",
                    modifier = Modifier.demoBounds(model, "apply"),
                    onClick = {
                        model.pendingLink = DemoExternalLink.GitHub
                        model.dialog = true
                    },
                ) { tint ->
                    OreIcon(DemoGitHubIcon, Modifier.size(12.dp), color = tint, shadowColor = Color.Transparent)
                }
            },
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val sidebarWidth = if (maxWidth >= 320.dp) 118.dp else 88.dp
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val navigationScroll = rememberScrollState()
                    val filterText = if (model.page == DemoPage.Overview) model.query else model.navFilter
                    val filteredEntries = allEntries.filter { it.matches(filterText) }
                    val readyEntries = filteredEntries.filter { it.status == ShowcaseStatus.Ready }
                    val plannedEntries = filteredEntries.filter { it.status == ShowcaseStatus.Planned }
                    Column(
                        Modifier.width(sidebarWidth).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Carbon Side-Navigation Find box (also supplies `profile` bounds on Overview for acceptance
                        // tests).
                        OreTextField(
                            value = filterText,
                            onValueChange = { next ->
                                model.navFilter = next
                                if (model.page == DemoPage.Overview) model.query = next
                            },
                            modifier =
                                Modifier.fillMaxWidth()
                                    .then(
                                        if (model.page != DemoPage.Settings) Modifier.demoBounds(model, "profile")
                                        else Modifier
                                    ),
                            placeholder = model.tr("Find…", "查找…"),
                            leadingIcon = OreGlyph.MagnifyingGlass,
                        )
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                Modifier.fillMaxSize().padding(end = 7.dp).verticalScroll(navigationScroll),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                DemoNavEntry(
                                    selected = model.page == DemoPage.Overview,
                                    text = model.tr("Overview", "组件总览"),
                                    onClick = { model.page = DemoPage.Overview },
                                )
                                if (readyEntries.isNotEmpty()) {
                                    OreDivider(Modifier.padding(vertical = 3.dp))
                                    OreText(
                                        model.tr("COMPONENTS", "已实现组件"),
                                        Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        style = OreTheme.typography.caption,
                                        color = OreTheme.colors[OreColors.mutedText],
                                    )
                                    readyEntries.forEach { entry ->
                                        DemoNavEntry(
                                            selected = model.page == entry.page,
                                            text = entry.title(zh),
                                            onClick = { model.page = entry.page },
                                        )
                                    }
                                }
                                if (plannedEntries.isNotEmpty()) {
                                    OreDivider(Modifier.padding(vertical = 3.dp))
                                    OreText(
                                        model.tr("PLANNED (CARBON)", "待补齐占位"),
                                        Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        style = OreTheme.typography.caption,
                                        color = OreTheme.colors[OreColors.disabledText],
                                    )
                                    plannedEntries.forEach { entry ->
                                        val selected =
                                            model.page == DemoPage.Placeholder &&
                                                model.plannedComponent == entry.planned
                                        DemoNavEntry(
                                            selected = selected,
                                            text = entry.title(zh),
                                            onClick = {
                                                if (entry.planned != null) model.plannedComponent = entry.planned
                                                model.page = DemoPage.Placeholder
                                            },
                                        )
                                    }
                                }
                            }
                            OreScrollbar(navigationScroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                        }
                    }
                    OreVerticalDivider()
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        when (model.page) {
                            DemoPage.Overview -> ShowcaseOverviewPage(model, hasNative) { en, cn -> model.tr(en, cn) }
                            DemoPage.Settings -> SettingsPage(model)
                            DemoPage.Catalog -> CatalogPage(model)
                            DemoPage.Buttons -> ButtonsPage(model)
                            DemoPage.Icons -> IconsPage(model)
                            DemoPage.Fields -> FieldsPage(model)
                            DemoPage.Toggles -> TogglesPage(model)
                            DemoPage.Sliders -> SlidersPage(model)
                            DemoPage.Lists -> ListsPage(model)
                            DemoPage.Slots -> SlotsPage(model, slotItem)
                            DemoPage.Surfaces -> SurfacesPage(model)
                            DemoPage.Selection -> SelectionPage(model)
                            DemoPage.Menus -> MenusPage(model)
                            DemoPage.Numbers -> NumbersPage(model)
                            DemoPage.Colors -> ColorsPage(model)
                            DemoPage.Tree -> TreePage(model)
                            DemoPage.Tooltips -> TooltipsPage(model, tooltipItem)
                            DemoPage.Windows -> WindowsPage(model)
                            DemoPage.Items ->
                                if (nativeContent != null) nativeContent(Modifier.fillMaxSize()) else ButtonsPage(model)
                            DemoPage.Accordion -> AccordionPage(model)
                            DemoPage.Progress -> ProgressPage(model)
                            DemoPage.Notifications -> NotificationsPage(model)
                            DemoPage.Tabs -> TabsPage(model)
                            DemoPage.UiShell -> UiShellPage(model)
                            DemoPage.Modal -> ModalPage(model)
                            DemoPage.Placeholder ->
                                PlaceholderPage(model.plannedComponent, { model.page = DemoPage.Overview }, model)
                        }
                    }
                }
            }
        }
        if (model.dialog) {
            val link = model.pendingLink
            @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
            var copied by remember(link) { mutableStateOf(false) }
            OreDialog(
                model.tr("Open ${link.titleEn}?", "打开 ${link.titleZh}？"),
                { model.dialog = false },
                closeLabel = model.tr("Close", "关闭"),
                buttons = {
                    OreButton(
                        model.tr("Cancel", "取消"),
                        { model.dialog = false },
                        style = OreButtonStyle.Secondary,
                    )
                    OreButton(
                        if (copied) model.tr("Copied", "已复制") else model.tr("Copy link", "复制链接"),
                        {
                            clipboard.setText(AnnotatedString(link.url))
                            copied = true
                        },
                        style = OreButtonStyle.Outlined,
                        leadingIcon = if (copied) OreGlyph.Checkmark else OreGlyph.Copy,
                    )
                    OreButton(
                        model.tr("Open", "打开浏览器"),
                        {
                            openExternalUrl(link.url)
                            model.dialog = false
                        },
                        style = OreButtonStyle.Primary,
                        leadingIcon = OreGlyph.Link,
                    )
                },
            ) {
                OreText(
                    model.tr(
                        "You are about to open an external page in your default browser:",
                        "即将在系统默认浏览器中打开以下外部页面：",
                    ),
                    color = OreTheme.colors[OreColors.mutedText],
                )
                OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    OreText(
                        link.url,
                        Modifier.padding(6.dp),
                        style = OreTheme.typography.mono,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterLinkIcon(
    tooltip: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val colors = OreTheme.colors
    val tint = if (hovered) colors[OreColors.text] else colors[OreColors.mutedText]
    OreTooltip(tooltip, mode = OreTooltipMode.Immediate) {
        Box(
            modifier
                .size(18.dp)
                .background(if (hovered) colors[OreColors.rowHover] else Color.Transparent)
                .semantics { contentDescription = description }
                .clickable(interactions, indication = null, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            icon(tint)
        }
    }
}

private fun openExternalUrl(url: String) {
    if (!url.startsWith("https://")) return
    runCatching {
        if (java.awt.Desktop.isDesktopSupported()) {
            val desktop = java.awt.Desktop.getDesktop()
            if (desktop.isSupported(java.awt.Desktop.Action.BROWSE)) {
                desktop.browse(java.net.URI(url))
                return
            }
        }
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val cmd =
            when {
                "win" in os -> listOf("rundll32", "url.dll,FileProtocolHandler", url)
                "mac" in os -> listOf("open", url)
                else -> listOf("xdg-open", url)
            }
        ProcessBuilder(cmd).start()
    }
}

@Composable
private fun DemoNavEntry(selected: Boolean, text: String, onClick: () -> Unit) {
    OreTab(text, selected, onClick, Modifier.fillMaxWidth(), style = OreTabStyle.Sidebar)
}

@Composable
private fun SettingsPage(model: DemoModel) {
    val colors = OreTheme.colors
    val gameModes = listOf(model.tr("Survival", "生存"), model.tr("Creative", "创造"), model.tr("Spectator", "旁观"))
    var renderDistance by remember { mutableIntStateOf(12) }
    var autoSave by remember { mutableStateOf(true) }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Form & Settings", "组合表单示例"),
            subtitle =
                model.tr(
                    "Composite settings screen combining text fields, numeric steppers, selects, switches, and sliders.",
                    "综合展示文本框、数值步进、下拉选择、开关与滑块协同排版的完整设置页。",
                ),
            trailing = {
                OreButton(
                    model.tr("Reset defaults", "恢复默认"),
                    {
                        model.query = ""
                        model.formSelectChoice = 0
                        renderDistance = 12
                        model.enabled = true
                        autoSave = true
                        model.volume = 0.65f
                    },
                    style = OreButtonStyle.InlineTonal,
                )
            },
        )
        ShowcaseGroup(title = model.tr("World profile", "世界配置")) {
            OreTextField(
                model.query,
                { model.query = it },
                label = model.tr("Profile name", "配置名称"),
                placeholder = model.tr("Enter a profile name…", "输入配置名称…"),
                supportingText =
                    model.tr(
                        "Shown in the world launcher and exported presets.",
                        "用于世界列表展示及配置预设导出。",
                    ),
                modifier = Modifier.fillMaxWidth().demoBounds(model, "profile"),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    OreText(
                        model.tr("Default game mode", "默认游戏模式"),
                        style = OreTheme.typography.label,
                        color = colors[OreColors.mutedText],
                    )
                    OreSelect(
                        gameModes.indices.toList(),
                        model.formSelectChoice,
                        { model.formSelectChoice = it },
                        Modifier.fillMaxWidth(),
                        optionLabel = { gameModes[it] },
                    )
                }
                OreIntField(
                    renderDistance,
                    { renderDistance = it },
                    Modifier.weight(1f),
                    range = 4..32,
                    label = model.tr("Render chunks (4–32)", "视距区块（4–32）"),
                )
            }
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Audio & rendering", "音频与视觉效果")) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OreText(model.tr("Ambient audio", "环境音效"))
                        OreText(
                            model.tr("Enables master volume control below.", "开启后可调节下方主音量滑块。"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSwitch(model.enabled, { model.enabled = it })
                }
                OreDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OreText(model.tr("Master volume", "主音量"))
                        OreText(
                            "${(model.volume * 100).roundToInt()}%",
                            style = OreTheme.typography.mono,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSlider(model.volume, { model.volume = it }, enabled = model.enabled)
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(model.tr("Auto-save configuration", "自动保存配置"), Modifier.weight(1f))
                    OreSwitch(autoSave, { autoSave = it })
                }
            }
            OreCheckbox(
                model.enabled,
                { model.enabled = it },
                label = model.tr("Enable real-time preview effects", "启用实时预览效果"),
            )
        }
    }
}

@Composable
private fun CatalogPage(model: DemoModel) {
    val colors = OreTheme.colors
    val fixtures =
        listOf(
            Fixture.READY to model.tr("Ready", "正常"),
            Fixture.EMPTY to model.tr("Empty", "空状态"),
            Fixture.LOADING to model.tr("Loading", "加载中"),
            Fixture.ERROR to model.tr("Error", "错误"),
        )
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShowcasePageHeader(
            title = model.tr("Search & 100k Catalog", "搜索与十万级虚拟目录"),
            subtitle =
                model.tr(
                    "Virtualized search across 1k–100k rows with interactive Empty, Loading, and Error fixtures.",
                    "1k–100k 条目实时检索虚拟列表，支持现场切换正常 / 空 / 加载 / 错误视图。",
                ),
            apiTag = "LazyColumn",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreTextField(
                model.query,
                { model.query = it },
                placeholder = model.tr("Search entries (e.g. 42)…", "搜索条目（例如 42）…"),
                leadingIcon = OreGlyph.MagnifyingGlass,
                modifier = Modifier.weight(1.15f),
            )
            OreSegmentedButton(
                options = fixtures.map { it.second },
                selectedIndex = fixtures.indexOfFirst { it.first == model.fixture }.coerceAtLeast(0),
                onSelectionChange = { model.fixture = fixtures[it].first },
                modifier = Modifier.weight(1f),
            )
        }
        OreTabRow {
            listOf(1000, 10000, 100000).forEach { count ->
                OreTab("${count / 1000}k", model.count == count, { model.count = count }, Modifier.weight(1f))
            }
        }
        val indices =
            remember(model.query, model.count) {
                if (model.query.isBlank()) (0 until model.count).toList()
                else (0 until model.count).filter { "Entry $it".contains(model.query, ignoreCase = true) }
            }
        when {
            model.fixture == Fixture.LOADING -> {
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(OreGlyph.CycleArrows, Modifier.size(16.dp), colors[OreColors.accent], Color.Transparent)
                        OreText(model.tr("Loading catalog index…", "正在加载目录索引…"), color = colors[OreColors.mutedText])
                    }
                }
            }
            model.fixture == Fixture.ERROR -> {
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(
                            OreGlyph.ExclamationCircle,
                            Modifier.size(16.dp),
                            colors[OreColors.danger],
                            Color.Transparent,
                        )
                        OreText(model.tr("Unable to load entries", "无法加载目录条目"))
                        OreButton(
                            model.tr("Retry", "重试"),
                            { model.fixture = Fixture.READY },
                            style = OreButtonStyle.Primary,
                        )
                    }
                }
            }
            model.fixture == Fixture.EMPTY || indices.isEmpty() -> {
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(
                            OreGlyph.MagnifyingGlass,
                            Modifier.size(16.dp),
                            colors[OreColors.disabledText],
                            Color.Transparent,
                        )
                        OreText(model.tr("No entries found", "没有找到匹配条目"), color = colors[OreColors.mutedText])
                    }
                }
            }
            else -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OreText(
                        "${indices.size} " + model.tr("entries matched", "个匹配条目"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreText(
                        model.tr("Selected: #", "已选条目：#") + model.selected,
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
                val list = rememberLazyListState()
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Box(Modifier.fillMaxSize().padding(3.dp)) {
                        LazyColumn(
                            Modifier.fillMaxSize().padding(end = 9.dp).demoBounds(model, "list"),
                            state = list,
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            itemsIndexed(indices, key = { _, index -> index }) { position, index ->
                                DisposableEffect(index) { onDispose { model.visibleEntries.remove(index) } }
                                OreListItem(
                                    model.selected == index,
                                    { model.selected = index },
                                    Modifier.fillMaxWidth().onGloballyPositioned {
                                        model.visibleEntries[index] = it.boundsInRoot()
                                        if (position == list.firstVisibleItemIndex) model.firstVisibleEntry = index
                                    },
                                    striped = position % 2 == 1,
                                ) {
                                    OreIcon(DemoNetworkArt)
                                    OreText("Entry ${index.toString().padStart(5, '0')}", Modifier.weight(1f))
                                    OreText(
                                        "${(index * 37L % 4096) + 1}",
                                        style = OreTheme.typography.mono,
                                        color = colors[OreColors.mutedText],
                                    )
                                }
                            }
                        }
                        OreScrollbar(list, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun ButtonsPage(model: DemoModel) {
    var interactiveEnabled by remember { mutableStateOf(true) }
    var showIcons by remember { mutableStateOf(true) }
    var toggled by remember { mutableStateOf(true) }
    var clicks by remember { mutableIntStateOf(0) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Button", "按钮"),
            subtitle =
                model.tr(
                    "Tactile 3D keycap actions, flat outlined/ghost variants, quiet inline micro-buttons, and icon buttons.",
                    "3D 立体键帽按钮、扁平描边/幽灵按钮、行内轻按钮与图标按钮全变体。",
                ),
            apiTag = "OreButton · OreIconButton",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(interactiveEnabled, { interactiveEnabled = it }, label = model.tr("Enabled", "启用"))
            OreCheckbox(showIcons, { showIcons = it }, label = model.tr("Leading icons", "显示图标"))
            Spacer(Modifier.weight(1f))
            OreText(
                model.tr("Clicks: ", "点击次数：") + clicks,
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
        }
        ShowcaseGroup(
            title = model.tr("Standard styles", "标准按钮样式"),
            description =
                model.tr(
                    "Primary, Warning, Destructive, and Secondary share the 2dp lower ledge; Outlined and Ghost stay flat.",
                    "主按钮、警告、危险与次要按钮带 2dp 立体底沿；描边与幽灵按钮保持扁平。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Primary", "主要"),
                    { clicks++ },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Primary,
                    leadingIcon = if (showIcons) OreGlyph.Checkmark else null,
                )
                OreButton(
                    model.tr("Warning", "警告"),
                    { clicks++ },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Warning,
                    leadingIcon = if (showIcons) OreGlyph.ExclamationTriangle else null,
                )
                OreButton(
                    model.tr("Destructive", "危险删除"),
                    { clicks++ },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Destructive,
                    leadingIcon = if (showIcons) OreGlyph.Trash else null,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Secondary", "次要"),
                    { clicks++ },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Secondary,
                    leadingIcon = if (showIcons) OreGlyph.Gear else null,
                )
                OreButton(
                    model.tr("Outlined", "描边"),
                    { clicks++ },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Outlined,
                )
                OreButton(
                    model.tr("Ghost", "幽灵"),
                    { clicks++ },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Ghost,
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Toggleable & disabled states", "选中态与禁用态"),
            description =
                model.tr(
                    "Buttons support a persistent selected state for toolbars and crisp desaturated disabled styling.",
                    "按钮支持工具栏持久选中态与统一的柔和拉灰禁用态。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    if (toggled) model.tr("Selected (on)", "已选中（开）") else model.tr("Selected (off)", "未选中（关）"),
                    { toggled = !toggled },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    selected = toggled,
                    style = OreButtonStyle.Secondary,
                    leadingIcon = if (showIcons) OreGlyph.Pin else null,
                )
                OreButton(
                    model.tr("Disabled primary", "禁用主按钮"),
                    {},
                    Modifier.weight(1f),
                    enabled = false,
                    style = OreButtonStyle.Primary,
                )
                OreButton(
                    model.tr("Disabled secondary", "禁用次按钮"),
                    {},
                    Modifier.weight(1f),
                    enabled = false,
                    style = OreButtonStyle.Secondary,
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Inline micro-buttons", "行内紧凑微按钮"),
            description =
                model.tr(
                    "Quiet 14dp actions designed for list rows, card footers, and compact toolbars.",
                    "专为列表行尾、卡片底栏与工具栏设计的 14dp 轻量按钮。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OreButton(
                    model.tr("Inline primary", "行内主按钮"),
                    { clicks++ },
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlinePrimary,
                )
                OreIconButton(
                    OreGlyph.Plus,
                    model.tr("Inline primary icon", "行内主图标"),
                    { clicks++ },
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlinePrimary,
                )
                OreButton(
                    model.tr("Inline tonal", "行内轻按钮"),
                    { clicks++ },
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlineTonal,
                )
                OreIconButton(
                    OreGlyph.Gear,
                    model.tr("Inline tonal icon", "行内轻图标"),
                    { clicks++ },
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlineTonal,
                )
                OreButton(model.tr("Disabled", "禁用"), {}, enabled = false, style = OreButtonStyle.InlineTonal)
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Icon buttons & custom slot", "图标按钮与自定义绘制槽"),
            description =
                model.tr(
                    "OreIconButton renders built-in OreGlyphs or arbitrary Canvas artwork across every button style.",
                    "OreIconButton 支持全部内置矢量图标及自定义 Canvas 图标槽。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((glyph, style) in
                    listOf(
                        OreGlyph.Plus to OreButtonStyle.Primary,
                        OreGlyph.Pencil to OreButtonStyle.Secondary,
                        OreGlyph.ExclamationTriangle to OreButtonStyle.Warning,
                        OreGlyph.Trash to OreButtonStyle.Destructive,
                        OreGlyph.Funnel to OreButtonStyle.Outlined,
                        OreGlyph.Gear to OreButtonStyle.Ghost,
                    )) {
                    OreIconButton(glyph, glyph.name, { clicks++ }, enabled = interactiveEnabled, style = style)
                }
                OreVerticalDivider(Modifier.height(16.dp))
                for ((style, en) in
                    listOf(
                        OreButtonStyle.Primary to interactiveEnabled,
                        OreButtonStyle.Secondary to interactiveEnabled,
                        OreButtonStyle.Ghost to interactiveEnabled,
                        OreButtonStyle.Secondary to false,
                    )) {
                    OreIconButton(model.tr("Custom", "自定义"), { clicks++ }, enabled = en, style = style) { contentColor
                        ->
                        Canvas(Modifier.size(8.dp)) {
                            drawRect(contentColor, Offset(size.width * .375f, 0f), Size(size.width * .25f, size.height))
                            drawRect(
                                contentColor,
                                Offset(0f, size.height * .375f),
                                Size(size.width, size.height * .25f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldsPage(model: DemoModel) {
    var searchValue by remember { mutableStateOf("") }
    var helperValue by remember { mutableStateOf("overworld_main") }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Text input", "文本输入与表单对比"),
            subtitle =
                model.tr(
                    "Recessed 16dp text fields across default, helper, read-only, error, and disabled states.",
                    "16dp 内凹文本框（标准、辅助说明、只读、校验错误、禁用）与同框表单高度对比。",
                ),
            apiTag = "OreTextField",
        )
        ShowcaseGroup(title = model.tr("Text field states", "文本框状态")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreTextField(
                    searchValue,
                    { searchValue = it },
                    Modifier.weight(1f),
                    label = model.tr("With leading icon", "带前缀图标"),
                    placeholder = model.tr("Type to filter…", "输入过滤…"),
                    leadingIcon = OreGlyph.MagnifyingGlass,
                )
                OreTextField(
                    helperValue,
                    { helperValue = it },
                    Modifier.weight(1f),
                    label = model.tr("With helper text", "带辅助提示"),
                    supportingText = model.tr("Lowercase letters and underscores", "仅限小写字母与下划线"),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreTextField(
                    model.tr("Read-only snapshot", "只读快照值"),
                    {},
                    Modifier.weight(1f),
                    label = model.tr("Read only", "只读"),
                    readOnly = true,
                )
                OreTextField(
                    model.scrolledText,
                    { model.scrolledText = it },
                    modifier = Modifier.weight(1f).componentBounds(model, "field-error"),
                    label = model.tr("Error validation", "校验错误"),
                    placeholder = model.tr("Error state", "错误状态"),
                    supportingText = model.tr("Invalid value", "输入无效"),
                    isError = true,
                )
            }
            OreTextField(
                model.tr("Disabled input value", "禁用态内容"),
                {},
                Modifier.fillMaxWidth(),
                enabled = false,
                label = model.tr("Disabled", "禁用"),
            )
        }
        OreDivider()
        FormControlsComparisonSection(model)
    }
}

@Composable
private fun TogglesPage(model: DemoModel) {
    var uncheckedDemo by remember { mutableStateOf(false) }
    var triState by remember { mutableStateOf(ToggleableState.Indeterminate) }
    var standaloneChecked by remember { mutableStateOf(true) }
    var autoCraft by remember { mutableStateOf(true) }
    var soundAlerts by remember { mutableStateOf(false) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Checkbox & Toggle", "复选框与开关"),
            subtitle =
                model.tr(
                    "Boolean & tri-state OreCheckbox controls paired with tactile OreSwitch toggles.",
                    "二态 / 三态 OreCheckbox 复选框与立体滑块式 OreSwitch 开关全状态展示。",
                ),
            apiTag = "OreCheckbox · OreSwitch",
        )
        ShowcaseGroup(
            title = model.tr("Checkbox (OreCheckbox)", "复选框（OreCheckbox）"),
            description =
                model.tr(
                    "Click indeterminate to cycle Off → Indeterminate → On; compare enabled and disabled contrast.",
                    "点击三态框可在 未选 / 部分选中 / 全选 间循环切换，右侧对比禁用态。",
                ),
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OreText(
                            model.tr("Interactive", "可交互状态"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                        OreCheckbox(uncheckedDemo, { uncheckedDemo = it }, label = model.tr("Unchecked", "未选中"))
                        OreCheckbox(model.checked, { model.checked = it }, label = model.tr("Checked", "已选中"))
                        OreCheckbox(
                            triState,
                            {
                                triState =
                                    when (triState) {
                                        ToggleableState.Off -> ToggleableState.Indeterminate
                                        ToggleableState.Indeterminate -> ToggleableState.On
                                        ToggleableState.On -> ToggleableState.Off
                                    }
                            },
                            label = model.tr("Indeterminate (click)", "三态（点击切换）"),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OreCheckbox(standaloneChecked, { standaloneChecked = it })
                            OreText(
                                model.tr("Standalone (no label)", "无标签独立框"),
                                style = OreTheme.typography.caption,
                                color = colors[OreColors.mutedText],
                            )
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OreText(
                            model.tr("Disabled", "禁用状态"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                        OreCheckbox(false, {}, enabled = false, label = model.tr("Disabled (off)", "禁用（未选）"))
                        OreCheckbox(true, {}, enabled = false, label = model.tr("Disabled (on)", "禁用（已选）"))
                        OreCheckbox(
                            ToggleableState.Indeterminate,
                            {},
                            enabled = false,
                            label = model.tr("Disabled (mixed)", "禁用（部分）"),
                        )
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Toggle switch (OreSwitch)", "拨动开关（OreSwitch）"),
            description =
                model.tr(
                    "Instant on/off switches for live settings with clear 3D thumb travel and I/O track glyphs.",
                    "即时生效的设置开关，带立体拨块位移与 I/O 轨道符号。",
                ),
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OreText(model.tr("Live notifications", "实时通知"))
                        OreText(
                            model.tr("Currently: ", "当前状态：") +
                                if (model.switched) model.tr("ON", "开启") else model.tr("OFF", "关闭"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSwitch(model.switched, { model.switched = it })
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(model.tr("Auto-craft missing components", "自动合成缺失组件"), Modifier.weight(1f))
                    OreSwitch(autoCraft, { autoCraft = it })
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(model.tr("Play completion chime", "完成时播放提示音"), Modifier.weight(1f))
                    OreSwitch(soundAlerts, { soundAlerts = it })
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText(model.tr("Disabled (off)", "禁用（关）"), color = colors[OreColors.disabledText])
                        OreSwitch(false, {}, enabled = false)
                    }
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText(model.tr("Disabled (on)", "禁用（开）"), color = colors[OreColors.disabledText])
                        OreSwitch(true, {}, enabled = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlidersPage(model: DemoModel) {
    var stepped by remember { mutableFloatStateOf(3f) }
    var chunks by remember { mutableFloatStateOf(12f) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Slider", "滑块"),
            subtitle =
                model.tr(
                    "Continuous and discrete snapping sliders with framed tracks and tactile 3D thumbs.",
                    "连续滑动与分段磁吸滑块，配备四边完整轨道与立体键帽拖柄。",
                ),
            apiTag = "OreSlider",
        )
        ShowcaseGroup(
            title = model.tr("Continuous slider", "连续滑块"),
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (preset in listOf(0f, 0.5f, 1f)) {
                        OreButton(
                            "${(preset * 100).toInt()}%",
                            { model.slider = preset },
                            style = OreButtonStyle.InlineTonal,
                        )
                    }
                    OreText(
                        "${(model.slider * 100).roundToInt()}%",
                        style = OreTheme.typography.mono,
                        color = colors[OreColors.accent],
                    )
                }
            },
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                OreText(
                    model.tr("Enabled", "可用"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
                OreSlider(model.slider, { model.slider = it })
                OreText(
                    model.tr("Disabled", "禁用"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.disabledText],
                )
                OreSlider(model.slider, { model.slider = it }, enabled = false)
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Discrete stepped sliders", "分段吸附滑块"),
            description =
                model.tr(
                    "Drag smoothly under the cursor; releasing snaps magnetically to the nearest stop.",
                    "拖动时跟手顺滑，松手后磁吸至最近刻度。",
                ),
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OreText(model.tr("Priority level (0–10, 10 steps)", "优先级（0–10，10 步）"))
                    OreText("${stepped.roundToInt()}", style = OreTheme.typography.mono)
                }
                OreSlider(stepped, { stepped = it }, valueRange = 0f..10f, steps = 10)
                OreDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OreText(model.tr("Simulation distance (4–16, 4 steps)", "模拟视距（4–16，4 步）"))
                    OreText("${chunks.roundToInt()} " + model.tr("chunks", "区块"), style = OreTheme.typography.mono)
                }
                OreSlider(chunks, { chunks = it }, valueRange = 4f..16f, steps = 4)
                OreDivider()
                OreText(
                    model.tr("Disabled discrete", "禁用分段滑块"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.disabledText],
                )
                OreSlider(stepped, { stepped = it }, valueRange = 0f..10f, steps = 10, enabled = false)
            }
        }
    }
}

private data class DemoDeviceRow(
    val id: Int,
    val nameEn: String,
    val nameZh: String,
    val detailEn: String,
    val detailZh: String,
    val metric: String,
    val glyph: OreGlyph?,
    val enabled: Boolean = true,
)

private val demoListRows =
    listOf(
        DemoDeviceRow(0, "ME Controller", "ME 控制器", "Main bus · 32 / 32 ch", "主干线 · 32 / 32 频道", "ONLINE", null),
        DemoDeviceRow(
            1,
            "64k Storage Drive",
            "64k 存储驱动器",
            "10 cells · 78% used",
            "10 元件 · 已用 78%",
            "78%",
            OreGlyph.Folder,
        ),
        DemoDeviceRow(2, "Molecular Assembler", "分子装配室", "6 co-processors active", "6 协处理器运行中", "142/s", OreGlyph.Gear),
        DemoDeviceRow(3, "Import Bus #04", "输入总线 #04", "Quarry ore intake", "采石场原矿输入口", "64/t", OreGlyph.Download),
        DemoDeviceRow(4, "Export Bus #11", "输出总线 #11", "Smelter fuel feeder", "熔炉燃料供给线", "16/t", OreGlyph.Upload),
        DemoDeviceRow(
            5,
            "Quantum Ring Link",
            "量子环链路",
            "Offline — missing singularity",
            "离线 — 缺少奇点",
            "OFF",
            OreGlyph.Lock,
            enabled = false,
        ),
        DemoDeviceRow(6, "Pattern Provider #01", "样板供应器 #01", "Mekanism Infuser", "通用机械灌注机", "IDLE", OreGlyph.Document),
        DemoDeviceRow(
            7,
            "Pattern Provider #02",
            "样板供应器 #02",
            "Chemical Crystallizer",
            "化学结晶器",
            "BUSY",
            OreGlyph.Document,
        ),
        DemoDeviceRow(
            8,
            "Crafting CPU Alpha",
            "合成核心 Alpha",
            "256k storage · 8 threads",
            "256k 容量 · 8 线程",
            "RUN",
            OreGlyph.Play,
        ),
        DemoDeviceRow(9, "Crafting CPU Beta", "合成核心 Beta", "64k storage · idle", "64k 容量 · 空闲", "IDLE", OreGlyph.Pause),
        DemoDeviceRow(10, "Wireless Access Point", "无线访问点", "Range 256m · 4 boosters", "范围 256m · 4 增幅器", "256m", null),
        DemoDeviceRow(
            11,
            "Legacy Relay (Locked)",
            "旧式中继节点（已锁定）",
            "Disabled by security terminal",
            "已被安全终端禁用",
            "LOCK",
            OreGlyph.Lock,
            enabled = false,
        ),
        DemoDeviceRow(
            12,
            "Fluid Storage Cell",
            "流体存储元件",
            "Water · Lava · Oxygen",
            "水 · 岩浆 · 氧气",
            "64%",
            OreGlyph.Bookmark,
        ),
        DemoDeviceRow(13, "Spatial IO Port", "空间 IO 端口", "Standby · cell loaded", "待机 · 已装入元件", "RDY", OreGlyph.Save),
        DemoDeviceRow(
            14,
            "Level Emitter #07",
            "标准发信器 #07",
            "Threshold: 4,096 Certus",
            "阈值：4,096 赛特斯",
            "HIGH",
            OreGlyph.Star,
        ),
        DemoDeviceRow(
            15,
            "P2P Tunnel (FE)",
            "P2P 通道（能量）",
            "Output · 12.4 kFE/t",
            "输出 · 12.4 kFE/t",
            "12k",
            OreGlyph.Link,
        ),
    )

@Composable
private fun ListsPage(model: DemoModel) {
    val colors = OreTheme.colors
    var inspectedRow by remember { mutableStateOf<Int?>(null) }
    val list = rememberLazyListState()
    val selectedDevice = demoListRows.firstOrNull { it.id == model.selected } ?: demoListRows.first()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShowcasePageHeader(
            title = model.tr("Contained list", "容器列表"),
            subtitle =
                model.tr(
                    "Borderless zebra or plain rows with leading accent selection bar, disabled rows, and trailing actions.",
                    "无边框斑马纹 / 纯净行、左侧选中强调条、禁用行与行尾紧凑操作，专注 OreListItem 体验。",
                ),
            apiTag = "OreListItem",
            trailing = {
                OreText(
                    "${demoListRows.size} " + model.tr("rows", "项"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
            },
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreSegmentedButton(
                options = listOf(model.tr("Zebra striped", "斑马纹"), model.tr("Plain", "无斑马纹")),
                selectedIndex = if (model.listZebra) 0 else 1,
                onSelectionChange = { model.listZebra = it == 0 },
                modifier = Modifier.weight(1f),
            )
            OreSegmentedButton(
                options = listOf(model.tr("Single-line", "紧凑单行"), model.tr("Detailed + actions", "双行 + 行内操作")),
                selectedIndex = model.listDensityMode,
                onSelectionChange = { model.listDensityMode = it },
                modifier = Modifier.weight(1.25f),
            )
        }
        OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
            Box(Modifier.fillMaxSize().padding(3.dp)) {
                LazyColumn(
                    Modifier.fillMaxSize().padding(end = OreTheme.metrics.scrollbarWidth + 3.dp),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    itemsIndexed(demoListRows, key = { _, row -> row.id }) { index, device ->
                        val isSelected = model.selected == device.id
                        OreListItem(
                            selected = isSelected,
                            onClick = { model.selected = device.id },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = device.enabled,
                            striped = model.listZebra && index % 2 == 1,
                        ) {
                            if (device.glyph == null) {
                                OreIcon(DemoNetworkArt, Modifier.size(12.dp))
                            } else {
                                OreIcon(device.glyph, Modifier.size(11.dp), shadowColor = Color.Transparent)
                            }
                            if (model.listDensityMode == 0) {
                                OreText(
                                    model.tr(device.nameEn, device.nameZh),
                                    Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                OreText(
                                    device.metric,
                                    style = OreTheme.typography.mono,
                                    color =
                                        if (device.enabled) colors[OreColors.mutedText]
                                        else colors[OreColors.disabledText],
                                )
                            } else {
                                Column(Modifier.weight(1f)) {
                                    OreText(
                                        model.tr(device.nameEn, device.nameZh),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    OreText(
                                        model.tr(device.detailEn, device.detailZh),
                                        style = OreTheme.typography.caption,
                                        color =
                                            if (device.enabled) colors[OreColors.mutedText]
                                            else colors[OreColors.disabledText],
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OreText(
                                    device.metric,
                                    style = OreTheme.typography.mono,
                                    color =
                                        if (device.enabled) colors[OreColors.mutedText]
                                        else colors[OreColors.disabledText],
                                )
                                OreButton(
                                    model.tr("Inspect", "查看"),
                                    {
                                        model.selected = device.id
                                        inspectedRow = device.id
                                    },
                                    enabled = device.enabled,
                                    style =
                                        if (isSelected) OreButtonStyle.InlinePrimary else OreButtonStyle.InlineTonal,
                                )
                            }
                        }
                    }
                }
                OreScrollbar(list, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreText(
                model.tr("Selected: ", "当前选中：") + model.tr(selectedDevice.nameEn, selectedDevice.nameZh),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
            if (inspectedRow != null) {
                val target = demoListRows.firstOrNull { it.id == inspectedRow }
                if (target != null) {
                    OreText(
                        model.tr("Inspected: ", "已查看：") + model.tr(target.nameEn, target.nameZh),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.accent],
                    )
                }
            }
        }
    }
}

@Composable
private fun SlotsPage(model: DemoModel, item: (@Composable (Int, Modifier) -> Unit)?) {
    val slotSize = 18.dp
    val maximum = 9
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val groupsPerRow = if (maxWidth >= 280.dp) 2 else 1
        val groupWidth = (maxWidth - 22.dp - 12.dp * (groupsPerRow - 1)) / groupsPerRow
        val columns = (groupWidth / slotSize).toInt().coerceIn(4, 9)
        val groups =
            listOf(
                Triple(model.tr("Normal slots", "普通槽位组"), false, false),
                Triple(model.tr("Marked slots", "标记槽位组"), true, false),
                Triple(model.tr("Hover state", "悬停状态组"), false, true),
                Triple(model.tr("Marked + hover", "标记与悬停组"), true, true),
            )
        ShowcaseScrollPage {
            ShowcasePageHeader(
                title = model.tr("Inventory slots", "物品槽位网格"),
                subtitle =
                    model.tr(
                        "18dp pitch OreSlotGroup grids showing normal, marked, hovered, and paged slot states.",
                        "18dp 节距 OreSlotGroup 槽位组，覆盖普通、标记、悬停与分页滚条交互。",
                    ),
                apiTag = "OreSlot · OreSlotGroup",
            )
            groups.chunked(groupsPerRow).forEachIndexed { rowIndex, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { groupIndex, (title, marked, highlight) ->
                        var hovered by remember { mutableStateOf<Int?>(null) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            OreText(
                                title,
                                style = OreTheme.typography.caption,
                                color = OreTheme.colors[OreColors.mutedText],
                            )
                            OreSlotGroup {
                                Column {
                                    repeat(2) { y ->
                                        Row {
                                            repeat(columns) { x ->
                                                val index = y * columns + x
                                                OreSlot(
                                                    Modifier.size(slotSize)
                                                        .onPointerEvent(PointerEventType.Enter) { hovered = index }
                                                        .onPointerEvent(PointerEventType.Exit) {
                                                            if (hovered == index) hovered = null
                                                        },
                                                    marked = marked,
                                                    highlighted =
                                                        index == (hovered ?: if (highlight) columns + 2 else -1),
                                                ) {
                                                    if (index % 5 == 0) {
                                                        if (item != null)
                                                            item(
                                                                (rowIndex * groupsPerRow + groupIndex) * 2 * columns +
                                                                    index,
                                                                Modifier.size(14.dp),
                                                            )
                                                        else
                                                            OreIcon(
                                                                OreGlyph.entries[index % OreGlyph.entries.size],
                                                                Modifier.size(10.dp),
                                                            )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            OreDivider()
            ShowcaseGroup(
                title = model.tr("Paged slot grid (OreScrollTrack)", "分页槽位（OreScrollTrack）"),
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText(
                            model.tr("Page", "页") + " ${model.scrollPage + 1}/${maximum + 1}",
                            style = OreTheme.typography.mono,
                            color = OreTheme.colors[OreColors.mutedText],
                        )
                        OreIconButton(
                            OreGlyph.Minus,
                            model.tr("Previous page", "上一页"),
                            { model.scrollPage-- },
                            enabled = model.scrollPage > 0,
                            style = OreButtonStyle.InlineTonal,
                        )
                        OreIconButton(
                            OreGlyph.Plus,
                            model.tr("Next page", "下一页"),
                            { model.scrollPage++ },
                            Modifier.componentBounds(model, "slots-next"),
                            enabled = model.scrollPage < maximum,
                            style = OreButtonStyle.InlineTonal,
                        )
                    }
                },
            ) {
                Row(
                    Modifier.height(slotSize * model.scrollRows + 3.dp).componentBounds(model, "slots-paged"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OreSlotGroup {
                        Column {
                            repeat(model.scrollRows) { y ->
                                Row {
                                    repeat(9) { x ->
                                        val index = model.scrollPage * model.scrollRows * 9 + y * 9 + x
                                        OreSlot(Modifier.size(slotSize), marked = index % 7 == 0) {
                                            if (index % 4 == 0)
                                                OreText((index + 1).toString(), style = OreTheme.typography.caption)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OreScrollTrack(
                        model.scrollPage,
                        maximum,
                        1f / (maximum + 1),
                        { model.scrollPage = it },
                        Modifier.fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SurfacesPage(model: DemoModel) {
    var toolbarMode by remember { mutableIntStateOf(0) }
    var selectableCard by remember { mutableStateOf(true) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Tiles, surfaces & scrollbars", "卡片、表面层级与滚动条"),
            subtitle =
                model.tr(
                    "Top-down 90° lit surfaces (Flat / Recessed / Raised), OreCard styles, OreToolbar, and OreScrollbar.",
                    "严格 90° 顶光表面（扁平 / 内凹 / 凸起）、三种 OreCard 卡片、交互工具栏与双风格滚动条。",
                ),
            apiTag = "OreSurface · OreCard",
        )
        ShowcaseGroup(title = model.tr("Interactive toolbar (OreToolbar)", "交互工具栏（OreToolbar）")) {
            OreToolbar {
                OreButton(
                    model.tr("Flowchart", "流程图"),
                    { toolbarMode = 0 },
                    style = OreButtonStyle.Secondary,
                    selected = toolbarMode == 0,
                )
                OreButton(
                    model.tr("Materials", "材料"),
                    { toolbarMode = 1 },
                    style = OreButtonStyle.Secondary,
                    selected = toolbarMode == 1,
                )
                OreButton(
                    model.tr("Layout", "排布"),
                    { toolbarMode = 2 },
                    style = OreButtonStyle.Outlined,
                    selected = toolbarMode == 2,
                )
                Spacer(Modifier.weight(1f))
                OreButton(
                    model.tr("Execute", "执行"),
                    {},
                    style = OreButtonStyle.Primary,
                    leadingIcon = OreGlyph.Play,
                )
            }
        }
        ShowcaseGroup(title = model.tr("Surface elevations (OreSurface)", "表面层级对比（OreSurface）")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreSurface(Modifier.weight(1f), style = OreSurfaceStyle.Flat) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(model.tr("Flat", "扁平表面"), style = OreTheme.typography.label)
                        OreText(
                            model.tr("1px border · 0dp depth", "1px 细边框 · 零高度"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
                OreSurface(
                    Modifier.weight(1f).componentBounds(model, "surface-inset"),
                    style = OreSurfaceStyle.Recessed,
                ) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(model.tr("Recessed", "内凹槽"), style = OreTheme.typography.label)
                        OreText(
                            model.tr("Top cast shadow well", "顶部投影下沉区"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
                OreSurface(Modifier.weight(1f), style = OreSurfaceStyle.Raised) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(model.tr("Raised", "凸起面"), style = OreTheme.typography.label)
                        OreText(
                            model.tr("Top highlight + ledge", "顶高光 + 底沿"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Cards & tiles (OreCard)", "卡片与结构化瓦片（OreCard）")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreCard(
                    Modifier.weight(1f).componentBounds(model, "surface-raised"),
                    style = OreCardStyle.Elevated,
                ) {
                    OreText(model.tr("Elevated (2dp)", "凸起卡片（2dp）"), style = OreTheme.typography.label)
                    OreText(
                        model.tr("Standalone tile", "独立凸起卡片"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
                OreCard(Modifier.weight(1f), style = OreCardStyle.Filled) {
                    OreText(model.tr("Filled (0dp)", "扁平卡片（0dp）"), style = OreTheme.typography.label)
                    OreText(
                        model.tr("Inspector card", "检查器内嵌卡片"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
                OreCard(
                    Modifier.weight(1f),
                    style = OreCardStyle.Outlined,
                    selected = selectableCard,
                    onClick = { selectableCard = !selectableCard },
                ) {
                    OreText(model.tr("Outlined tile", "描边可点卡片"), style = OreTheme.typography.label)
                    OreText(
                        if (selectableCard) model.tr("Selected (click)", "已选中（可点击）")
                        else model.tr("Click to select", "点击选中"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
            OreCard(
                Modifier.fillMaxWidth(),
                style = OreCardStyle.Filled,
                header = {
                    OreIcon(OreGlyph.Gear, Modifier.size(9.dp), shadowColor = Color.Transparent)
                    OreText(
                        model.tr("Card with header & footer", "带页眉与页脚的结构化卡片"),
                        Modifier.weight(1f),
                        style = OreTheme.typography.label,
                    )
                    OreBadge("LIVE", tone = OreTone.Primary)
                },
                footer = {
                    OreText(
                        model.tr("Status: Active", "状态：运行中"),
                        Modifier.weight(1f),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreButton(model.tr("Details", "详情"), {}, style = OreButtonStyle.InlineTonal)
                },
            ) {
                OreText(
                    model.tr(
                        "Structured tile supporting header, body, and footer regions.",
                        "支持页眉、主体与页脚三段式分区的结构化卡片。",
                    ),
                    color = colors[OreColors.mutedText],
                )
            }
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Scrollbar styles (OreScrollbar)", "滚动条样式对比（OreScrollbar）")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val minimalScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Minimal scrollbar", "简约扁平滚动条"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth().height(64.dp), style = OreSurfaceStyle.Recessed) {
                        Row(Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Column(
                                Modifier.weight(1f).verticalScroll(minimalScroll),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                repeat(12) { OreText(model.tr("Scrollable line ${it + 1}", "滚动示例第 ${it + 1} 行")) }
                            }
                            OreScrollbar(minimalScroll, Modifier.fillMaxHeight(), style = OreScrollbarStyle.Minimal)
                        }
                    }
                }
                val classicScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Classic Ore scrollbar", "经典立体滚动条"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth().height(64.dp), style = OreSurfaceStyle.Recessed) {
                        Row(Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Column(
                                Modifier.weight(1f).verticalScroll(classicScroll),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                repeat(12) { OreText(model.tr("Scrollable line ${it + 1}", "滚动示例第 ${it + 1} 行")) }
                            }
                            OreScrollbar(classicScroll, Modifier.fillMaxHeight(), style = OreScrollbarStyle.Classic)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionPage(model: DemoModel) {
    val choices =
        listOf(model.tr("Peaceful", "和平"), model.tr("Easy", "简单"), model.tr("Normal", "一般"), model.tr("Hard", "困难"))
    var dismissedTags by remember { mutableStateOf(setOf<Int>()) }
    val colors = OreTheme.colors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoColumns = maxWidth >= 320.dp
        ShowcaseScrollPage {
            ShowcasePageHeader(
                title = model.tr("Selection & Select", "选择控件集"),
                subtitle =
                    model.tr(
                        "Dropdown select, pixel-diamond radio group, segmented control, filter chips, and tri-state parent/child sync.",
                        "下拉框、像素菱形单选框、分段切换、多选/可关闭筛选标签与三态父子联动。",
                    ),
                apiTag = "Select · Radio · Segmented · Chip",
            )
            @Composable
            fun SelectAndRadioColumn(colModifier: Modifier) {
                Column(colModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShowcaseGroup(title = model.tr("Dropdown (OreSelect)", "下拉选择（OreSelect）")) {
                        OreSelect(
                            choices.indices.toList(),
                            model.choice,
                            { model.choice = it },
                            Modifier.fillMaxWidth().componentBounds(model, "choices-select"),
                            optionLabel = { choices[it] },
                        )
                        OreSelect(
                            choices.indices.toList(),
                            model.choice,
                            {},
                            Modifier.fillMaxWidth(),
                            enabled = false,
                            optionLabel = { "${choices[it]} (${model.tr("Disabled", "禁用")})" },
                        )
                    }
                    ShowcaseGroup(title = model.tr("Radio group (OreRadioButton)", "单选框组（OreRadioButton）")) {
                        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            choices.forEachIndexed { index, text ->
                                OreRadioButton(
                                    model.choice == index,
                                    { model.choice = index },
                                    Modifier.componentBounds(model, "radio-$index"),
                                    label = text,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OreRadioButton(false, {}, enabled = false, label = model.tr("Disabled", "禁用"))
                            OreRadioButton(true, {}, enabled = false, label = model.tr("Disabled selected", "禁用选中"))
                        }
                    }
                }
            }
            @Composable
            fun SegmentedChipsAndTriStateColumn(colModifier: Modifier) {
                Column(colModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShowcaseGroup(title = model.tr("Segmented (OreSegmentedButton)", "分段选择（OreSegmentedButton）")) {
                        OreSegmentedButton(
                            choices,
                            model.choice,
                            { model.choice = it },
                            Modifier.fillMaxWidth().componentBounds(model, "choices-tabs"),
                        )
                    }
                    ShowcaseGroup(title = model.tr("Filter chips (OreChipGroup)", "筛选标签（OreChipGroup）")) {
                        OreChipGroup {
                            choices.forEachIndexed { idx, text ->
                                val checked = idx in model.multiChipSelection
                                OreChip(
                                    text,
                                    checked,
                                    {
                                        model.multiChipSelection =
                                            if (checked) model.multiChipSelection - idx
                                            else model.multiChipSelection + idx
                                    },
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val tags =
                                listOf(model.tr("Ores", "矿石"), model.tr("Fluids", "流体"), model.tr("Enchanted", "附魔"))
                            tags.forEachIndexed { idx, tag ->
                                if (idx !in dismissedTags) {
                                    OreChip(
                                        label = tag,
                                        selected = idx == 0,
                                        onClick = {},
                                        leadingIcon = OreGlyph.Funnel,
                                        showCheckbox = false,
                                        onDismiss = { dismissedTags = dismissedTags + idx },
                                    )
                                }
                            }
                            if (dismissedTags.isNotEmpty()) {
                                OreButton(
                                    model.tr("Restore", "恢复"),
                                    { dismissedTags = emptySet() },
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        }
                    }
                    ShowcaseGroup(
                        title = model.tr("Tri-state group (OreCheckbox)", "三态父子联动（OreCheckbox）"),
                        description =
                            model.tr(
                                "Parent box reflects Off / Indeterminate / On.",
                                "父级框自动同步未选 / 部分选中 / 全选。",
                            ),
                    ) {
                        val state =
                            when (model.mixedSelection.size) {
                                0 -> ToggleableState.Off
                                3 -> ToggleableState.On
                                else -> ToggleableState.Indeterminate
                            }
                        OreCheckbox(
                            state,
                            { model.mixedSelection = if (state == ToggleableState.On) emptySet() else setOf(0, 1, 2) },
                            Modifier.componentBounds(model, "mixed"),
                            label = model.tr("All categories", "全部类别"),
                        )
                        listOf(
                                model.tr("Ore", "矿石"),
                                model.tr("Building blocks", "建筑方块"),
                                model.tr("Tools", "工具"),
                            )
                            .forEachIndexed { index, text ->
                                OreCheckbox(
                                    index in model.mixedSelection,
                                    { on ->
                                        model.mixedSelection =
                                            if (on) model.mixedSelection + index else model.mixedSelection - index
                                    },
                                    Modifier.padding(start = 14.dp),
                                    label = text,
                                )
                            }
                    }
                }
            }
            if (twoColumns) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SelectAndRadioColumn(Modifier.weight(0.88f))
                    SegmentedChipsAndTriStateColumn(Modifier.weight(1.12f))
                }
            } else {
                SelectAndRadioColumn(Modifier.fillMaxWidth())
                OreDivider()
                SegmentedChipsAndTriStateColumn(Modifier.fillMaxWidth())
            }
            OreText(
                model.tr("Current choice: ", "当前选项：") + choices[model.choice],
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
        }
    }
}

@Composable
private fun MenusPage(model: DemoModel) {
    var actionMenuOpen by remember { mutableStateOf(false) }
    var viewMenuOpen by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var sortAscending by remember { mutableStateOf(true) }
    val colors = OreTheme.colors
    val actions =
        listOf(
            OreMenuItem("copy", model.tr("Copy", "复制"), icon = OreGlyph.Copy, shortcut = "Ctrl+C") {
                model.menuAction = model.tr("Copied", "已复制")
            },
            OreMenuItem("rename", model.tr("Rename", "重命名"), icon = OreGlyph.Pencil) {
                model.menuAction = model.tr("Rename selected", "已选择重命名")
            },
            OreMenuItem("disabled", model.tr("Unavailable", "不可用"), enabled = false) {},
            OreMenuItem(
                "remove",
                model.tr("Remove", "删除"),
                icon = OreGlyph.Trash,
                destructive = true,
                dividerBefore = true,
            ) {
                model.menuAction = model.tr("Removed", "已删除")
            },
        )
    val viewOptions =
        listOf(
            OreMenuItem("grid", model.tr("Show slot grid", "显示槽位网格"), checked = showGrid) {
                showGrid = !showGrid
                model.menuAction = model.tr("Toggled slot grid", "已切换槽位网格")
            },
            OreMenuItem("sort", model.tr("Sort ascending", "升序排列"), checked = sortAscending) {
                sortAscending = !sortAscending
                model.menuAction = model.tr("Toggled sort order", "已切换排序方向")
            },
            OreMenuItem("pin", model.tr("Pin to toolbar", "固定到工具栏"), icon = OreGlyph.Pin, dividerBefore = true) {
                model.menuAction = model.tr("Pinned to toolbar", "已固定到工具栏")
            },
            OreMenuItem(
                "reset",
                model.tr("Reset view", "重置视图"),
                icon = OreGlyph.Undo,
                shortcut = "Ctrl+0",
                destructive = true,
                dividerBefore = true,
            ) {
                showGrid = true
                sortAscending = true
                model.menuAction = model.tr("View reset", "已重置视图")
            },
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Menu & Context menu", "弹出菜单与右键菜单"),
            subtitle =
                model.tr(
                    "Flat transient popups (2dp rounding, hairline border, single soft shadow) with icons, shortcuts, checks, dividers, and destructive hover.",
                    "扁平临时浮层（2dp 轻圆角、细描边与单层柔影），支持图标、快捷键、勾选、分组横线与危险项高亮。",
                ),
            apiTag = "OreMenu · OreContextMenuArea",
        )
        ShowcaseGroup(
            title = model.tr("Anchored menus (OreMenu)", "按钮触发菜单（OreMenu）"),
            description =
                model.tr(
                    "Arrow keys navigate; Enter activates; Escape closes.",
                    "方向键上下移动，回车执行，Esc 关闭。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OreButton(
                        model.tr("Open menu", "打开菜单"),
                        { actionMenuOpen = true },
                        Modifier.componentBounds(model, "menu-button"),
                        style = OreButtonStyle.Secondary,
                        trailingIcon = OreGlyph.ChevronDown,
                    )
                    OreMenu(actionMenuOpen, { actionMenuOpen = false }, actions)
                }
                Box {
                    OreButton(
                        model.tr("View options", "视图选项"),
                        { viewMenuOpen = true },
                        style = OreButtonStyle.Outlined,
                        leadingIcon = OreGlyph.Sliders,
                        trailingIcon = OreGlyph.ChevronDown,
                    )
                    OreMenu(viewMenuOpen, { viewMenuOpen = false }, viewOptions)
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Context menu region (OreContextMenuArea)", "右键菜单区域（OreContextMenuArea）"),
            description =
                model.tr(
                    "Right-click anywhere inside the target box below to spawn the menu at the cursor.",
                    "在下方目标区域任意位置点击鼠标右键，菜单将在指针处弹出。",
                ),
        ) {
            OreContextMenuArea(actions, Modifier.fillMaxWidth().height(84.dp).componentBounds(model, "menu-area")) {
                OreSurface(Modifier.fillMaxSize(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(
                            OreGlyph.EllipsisVertical,
                            Modifier.size(14.dp),
                            colors[OreColors.mutedText],
                            Color.Transparent,
                        )
                        OreText(model.tr("Right-click this area", "右键点击此区域"))
                        OreText(
                            model.tr("Supports keyboard navigation after opening", "弹出后可直接用键盘方向键操作"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OreText(
                    model.tr("Last action:", "最近触发操作："),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
                OreText(
                    model.menuAction.ifEmpty { "—" },
                    Modifier.componentBounds(model, "menu-result"),
                    style = OreTheme.typography.label,
                    color = if (model.menuAction.isEmpty()) colors[OreColors.mutedText] else colors[OreColors.accent],
                )
            }
        }
    }
}

@Composable
private fun NumbersPage(model: DemoModel) {
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Number input", "精确数值输入"),
            subtitle =
                model.tr(
                    "Int, 64-bit Long, and Double fields with stepper buttons, arrow/wheel stepping, and Shift/Ctrl multipliers.",
                    "整数、64 位长整数与双精度浮点输入框；Enter 提交、Esc 取消，方向键与滚轮支持 Shift/Ctrl 步进倍增。",
                ),
            apiTag = "OreInt / Long / DoubleField",
        )
        ShowcaseGroup(title = model.tr("64-bit integer & decimal", "64 位整数与高精度浮点")) {
            OreLongField(
                model.longValue,
                { model.longValue = it },
                Modifier.fillMaxWidth().componentBounds(model, "long-field"),
                label = model.tr("Signed 64-bit integer (OreLongField)", "64 位有符号整数（OreLongField）"),
            )
            OreText(
                model.tr("Committed: ", "当前提交值：") + model.longValue,
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
            OreDoubleField(
                model.doubleValue,
                { model.doubleValue = it },
                Modifier.fillMaxWidth().componentBounds(model, "double-field"),
                label = model.tr("Decimal / exponent (OreDoubleField)", "小数 / 科学计数法（OreDoubleField）"),
                step = .05,
                shiftStep = .5,
                controlStep = 5.0,
            )
            OreText(
                model.tr("Committed: ", "当前提交值：") + model.doubleValue,
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Integer steppers (OreIntField)", "整型步进框（OreIntField）")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OreIntField(
                    model.intValue,
                    { model.intValue = it },
                    Modifier.weight(1f),
                    range = 1..64,
                    label = model.tr("Bounded stack (1–64)", "限幅堆叠（1–64）"),
                )
                OreIntField(
                    model.intUnbounded,
                    { model.intUnbounded = it },
                    Modifier.weight(1f),
                    label = model.tr("Unbounded integer", "无上下限整数"),
                )
            }
            OreLongField(
                42,
                {},
                Modifier.fillMaxWidth(),
                enabled = false,
                label = model.tr("Disabled numeric field", "禁用态数值框"),
            )
        }
    }
}

@Composable
private fun ColorsPage(model: DemoModel) {
    val colors = OreTheme.colors
    val presets =
        listOf(
            Color(0xFF3368A6) to "Certus",
            Color(0xFF3A8026) to "Emerald",
            Color(0xFFB47E14) to "Amber",
            Color(0xFFB84248) to "Crimson",
            Color(0xCC3C8527) to "Translucent",
            Color(0xFFECEEF5) to "White",
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Color picker", "颜色与透明度选择"),
            subtitle =
                model.tr(
                    "HSV saturation/value plane, hue & opacity tracks, #RRGGBBAA hex input, and keyboard arrow nudging.",
                    "HSV 饱和度/明度色板、色相与透明度滑条、#RRGGBBAA 输入及键盘微调。",
                ),
            apiTag = "OreColorPicker",
        )
        OreColorPicker(
            model.color,
            { model.color = it },
            Modifier.fillMaxWidth().componentBounds(model, "color-picker"),
            showAlpha = model.colorShowAlpha,
            planeLabel = model.tr("Saturation and brightness", "饱和度与明度"),
            hueLabel = model.tr("Hue", "色相"),
            alphaLabel = model.tr("Opacity", "透明度"),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(
                model.colorShowAlpha,
                { model.colorShowAlpha = it },
                label = model.tr("Show opacity track", "显示透明度滑条"),
            )
            Spacer(Modifier.weight(1f))
            val r = (model.color.red * 255).roundToInt()
            val g = (model.color.green * 255).roundToInt()
            val b = (model.color.blue * 255).roundToInt()
            val a = (model.color.alpha * 100).roundToInt()
            OreText(
                "RGBA($r, $g, $b, $a%)",
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Quick palette swatches", "快捷预设色板")) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((swatch, name) in presets) {
                    val active = model.color == swatch
                    Row(
                        Modifier.background(if (active) colors[OreColors.rowSelected] else colors[OreColors.canvas])
                            .border(1.dp, if (active) colors[OreColors.accent] else colors[OreColors.border])
                            .clickable { model.color = swatch }
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(9.dp).background(swatch).border(1.dp, colors[OreColors.frameEdge]))
                        OreText(name, style = OreTheme.typography.caption)
                    }
                }
            }
        }
    }
}

private fun buildDemoTreeNodes(model: DemoModel): List<OreTreeNode> {
    if (model.largeTree) {
        // Real 3-level nested hierarchy (~1,000+ nodes: 16 Regions × 8 Sectors × 8 Nodes), NOT a flat list.
        return List(16) { r ->
            val regionId = if (r == 0) "world" else "region-$r"
            val regionLabel = if (r == 0) model.tr("World (Region 0)", "世界（区域 0）") else model.tr("Region $r", "区域 $r")
            OreTreeNode(
                regionId,
                regionLabel,
                List(8) { s ->
                    OreTreeNode(
                        "$regionId-s$s",
                        model.tr("Sector $r.$s", "扇区 $r.$s"),
                        List(8) { n ->
                            OreTreeNode(
                                "$regionId-s$s-n$n",
                                model.tr("Chunk node $r.$s.$n", "区块节点 $r.$s.$n"),
                                enabled = !(s == 2 && n == 3),
                            )
                        },
                    )
                },
            )
        }
    }
    return listOf(
        OreTreeNode(
            "world",
            model.tr("World", "世界配置"),
            listOf(
                OreTreeNode("general", model.tr("General", "通用设置")),
                OreTreeNode(
                    "render",
                    model.tr("Rendering", "图形渲染"),
                    listOf(
                        OreTreeNode("lighting", model.tr("Lighting", "光照系统")),
                        OreTreeNode("particles", model.tr("Particles", "粒子特效")),
                        OreTreeNode("shaders", model.tr("Shaders", "着色器管线")),
                    ),
                ),
                OreTreeNode(
                    "dimensions",
                    model.tr("Dimensions", "维度列表"),
                    listOf(
                        OreTreeNode("overworld", model.tr("Overworld", "主世界")),
                        OreTreeNode("nether", model.tr("The Nether", "下界")),
                        OreTreeNode("end", model.tr("The End", "末地")),
                    ),
                ),
                OreTreeNode("server", model.tr("Server (locked)", "服务器（已锁定）"), enabled = false),
            ),
        ),
        OreTreeNode(
            "packs",
            model.tr("Resource packs", "资源包"),
            listOf(
                OreTreeNode("pack-ore", model.tr("CompixelUI Ore Theme", "CompixelUI Ore 主题")),
                OreTreeNode("pack-icons", model.tr("16px SVG Icon Atlas", "16px 矢量图标集")),
                OreTreeNode("pack-fonts", model.tr("Compixel Pixel & Modern", "Compixel 像素 / 现代字体")),
            ),
        ),
        OreTreeNode(
            "network",
            model.tr("ME Storage Network", "ME 存储网络"),
            listOf(
                OreTreeNode("net-cells", model.tr("Storage Cells (10)", "存储元件（10）")),
                OreTreeNode("net-cpus", model.tr("Crafting CPUs (4)", "合成核心（4）")),
                OreTreeNode("net-buses", model.tr("Import / Export Buses", "输入 / 输出总线")),
            ),
        ),
    )
}

private fun collectBranchIds(nodes: List<OreTreeNode>, out: MutableSet<String>) {
    for (node in nodes) {
        if (node.children.isNotEmpty()) {
            out += node.id
            collectBranchIds(node.children, out)
        }
    }
}

@Composable
private fun TreePage(model: DemoModel) {
    val colors = OreTheme.colors
    val nodes = remember(model.locale, model.largeTree) { buildDemoTreeNodes(model) }
    val allBranchIds = remember(nodes) { buildSet { collectBranchIds(nodes, this) } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShowcasePageHeader(
            title = model.tr("Tree view", "树形视图"),
            subtitle =
                model.tr(
                    "Multi-level hierarchical tree with disclosure carets, contextual icons, disabled leaves, and full keyboard navigation.",
                    "多级层级树视图：支持折叠箭头、节点图标、禁用分支、键盘方向键展开/收起与大规模嵌套树。",
                ),
            apiTag = "OreTreeView",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreButton(
                model.tr("Expand all", "全部展开"),
                { model.expandedTree = allBranchIds },
                style = OreButtonStyle.InlineTonal,
            )
            OreButton(
                model.tr("Collapse all", "全部折叠"),
                { model.expandedTree = emptySet() },
                style = OreButtonStyle.InlineTonal,
            )
            OreCheckbox(model.treeZebra, { model.treeZebra = it }, label = model.tr("Zebra rows", "斑马纹"))
            OreCheckbox(
                model.largeTree,
                { next ->
                    model.largeTree = next
                    if (next) model.expandedTree = setOf("world", "world-s0")
                    else model.expandedTree = setOf("world", "render", "packs")
                },
                label = model.tr("Deep tree (1,000+)", "大规模嵌套树（1,000+）"),
            )
        }
        OreTreeView(
            nodes = nodes,
            selectedId = model.treeSelection,
            onSelectionChange = { model.treeSelection = it },
            expandedIds = model.expandedTree,
            onExpandedChange = { id, open ->
                model.expandedTree = if (open) model.expandedTree + id else model.expandedTree - id
            },
            modifier = Modifier.weight(1f).fillMaxWidth().componentBounds(model, "tree"),
            striped = model.treeZebra,
            nodeContent = { node ->
                val icon =
                    when {
                        !node.enabled -> OreGlyph.Lock
                        node.children.isNotEmpty() -> OreGlyph.Folder
                        else -> OreGlyph.Document
                    }
                OreIcon(icon, Modifier.size(10.dp), shadowColor = Color.Transparent)
                OreText(
                    node.label,
                    Modifier.weight(1f).componentBounds(model, "tree-${node.id}"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (node.children.isNotEmpty()) {
                    OreText(
                        "${node.children.size}",
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OreText(
                model.tr("Selected node: ", "已选节点：") + (model.treeSelection ?: "—"),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
            OreText(
                model.tr("←/→ expand & collapse · ↑/↓ move · Enter select", "←/→ 展开折叠 · ↑/↓ 移动 · Enter 选择"),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
        }
    }
}

@Composable
private fun TooltipsPage(model: DemoModel, item: (@Composable (Modifier) -> Unit)?) {
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Tooltip", "悬停提示"),
            subtitle =
                model.tr(
                    "Flat transient popups with directional caret, immediate hover mode, and multi-layer lockable tooltips.",
                    "带指向箭头的扁平悬停提示，支持即时响应模式与可锁定多层嵌套交互提示。",
                ),
            apiTag = "OreTooltip",
        )
        ShowcaseGroup(
            title = model.tr("Immediate tooltips (OreTooltipMode.Immediate)", "即时提示（OreTooltipMode.Immediate）"),
            description =
                model.tr(
                    "Appears right on hover and closes as soon as the pointer leaves.",
                    "悬停即刻弹出，指针移开立刻收起。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OreTooltip(
                    model.tr("This hint closes as soon as you leave the button.", "离开按钮时，这条提示立即关闭。"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreButton(model.tr("Immediate hint", "即时提示"), {}, style = OreButtonStyle.Secondary)
                }
                OreTooltip(
                    model.tr("Synchronize network state with server", "将当前网络状态与服务端同步"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreIconButton(OreGlyph.CycleArrows, model.tr("Sync", "同步"), {}, style = OreButtonStyle.Outlined)
                }
                OreTooltip(
                    model.tr("Tooltips automatically flip when near viewport edges.", "靠近窗口边缘时提示会自动翻转避让。"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreBadge(model.tr("HOVER INFO", "悬停说明"), tone = OreTone.Neutral, leadingIcon = OreGlyph.Help)
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Delayed & 3-layer nested tooltips (OreTooltipMode.Delayed)", "延迟锁定与三层嵌套提示"),
            description =
                model.tr(
                    "Locks once the bottom accent progress line fills, letting you move inside to inspect nested terms and actions.",
                    "底部主题色进度线走满后自动锁定，可将指针移入提示内部继续展开多层词条与按钮。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OreTooltip(
                    tooltip = {
                        OreText(
                            model.tr("First layer", "第一层提示"),
                            Modifier.componentBounds(model, "tooltip-level-1"),
                            style = OreTheme.typography.body,
                        )
                        OreText(
                            model.tr("This hint stays open while you explore its contents.", "鼠标在提示内部时会持续保持显示。"),
                            color = colors[OreColors.mutedText],
                        )
                        OreTooltip(
                            tooltip = {
                                OreText(
                                    model.tr("Second layer", "第二层提示"),
                                    Modifier.componentBounds(model, "tooltip-level-2"),
                                    style = OreTheme.typography.body,
                                )
                                OreTooltip(
                                    tooltip = {
                                        OreText(
                                            model.tr("Third layer", "第三层提示"),
                                            Modifier.componentBounds(model, "tooltip-level-3"),
                                        )
                                        OreButton(
                                            model.tr("Inspect", "查看"),
                                            { model.tooltipClicks++ },
                                            Modifier.componentBounds(model, "tooltip-action"),
                                            style = OreButtonStyle.InlinePrimary,
                                        )
                                    },
                                    modifier = Modifier.componentBounds(model, "tooltip-item"),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (item != null) item(Modifier.size(16.dp))
                                        else OreIcon(DemoNetworkArt, Modifier.size(14.dp))
                                        OreText(model.tr("Inspect this item", "查看这个物品"))
                                    }
                                }
                            },
                            modifier = Modifier.componentBounds(model, "tooltip-term"),
                        ) {
                            OreText(
                                model.tr("Hover this term for details →", "悬停这个词条查看详情 →"),
                                color = colors[OreColors.accent],
                            )
                        }
                    },
                    modifier = Modifier.componentBounds(model, "tooltip-anchor"),
                ) {
                    OreButton(model.tr("Hover here", "悬停这里"), {}, style = OreButtonStyle.Primary)
                }
                OreText(
                    model.tr("Nested inspections: ", "嵌套点击次数：") + model.tooltipClicks,
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreText(
                model.tr(
                    "Leaving before lock closes immediately; after locking, a brief grace period lets you cross cleanly into the next layer.",
                    "锁定前移出立即关闭；锁定后保留短暂宽限时间，方便鼠标平滑移入下一层。",
                ),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
        }
    }
}

@Composable
private fun WindowsPage(model: DemoModel) {
    val colors = OreTheme.colors
    var pinnedNote by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShowcasePageHeader(
                title = model.tr("Floating window", "浮动窗口"),
                subtitle =
                    model.tr(
                        "Non-modal draggable & 8-way resizable OreWindow overlaid on an interactive workspace.",
                        "非模态可拖拽、八向缩放的 OreWindow 浮窗，背景页面保持完整可交互。",
                    ),
                apiTag = "OreWindow",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OreButton(
                    model.tr("Open window", "打开窗口"),
                    { model.windowOpen = true },
                    Modifier.componentBounds(model, "window-open"),
                    style = OreButtonStyle.Primary,
                )
                OreButton(
                    model.tr("Reset layout", "重置位置"),
                    {
                        model.windowState.position = DpOffset(14.dp, 86.dp)
                        model.windowState.size = DpSize(244.dp, 138.dp)
                        model.windowOpen = true
                    },
                    style = OreButtonStyle.Secondary,
                )
                Spacer(Modifier.weight(1f))
                OreButton(
                    model.tr(
                        "Background click (${model.windowBackgroundClicks})",
                        "背景点击（${model.windowBackgroundClicks}）",
                    ),
                    { model.windowBackgroundClicks++ },
                    style = OreButtonStyle.Outlined,
                )
            }
            OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
                    OreText(
                        model.tr(
                            "Drag titlebar to move · drag any edge or corner to resize",
                            "拖动标题栏移动 · 拖动四边或四角缩放",
                        ),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
        }
        if (model.windowOpen)
            OreWindow(
                model.tr("Preview window", "预览浮窗"),
                { model.windowOpen = false },
                model.windowState,
                closeLabel = model.tr("Close", "关闭"),
                moveLabel = model.tr("Move window", "移动窗口"),
                resizeLabel = model.tr("Resize window", "缩放窗口"),
            ) {
                OreText(
                    model.tr("The page behind this window remains interactive.", "浮窗之外的背景页面仍可自由点击。"),
                    color = colors[OreColors.mutedText],
                )
                OreTextField(
                    model.query,
                    { model.query = it },
                    Modifier.fillMaxWidth().componentBounds(model, "window-field"),
                    placeholder = model.tr("Type here", "在此输入"),
                )
                OreCheckbox(pinnedNote, { pinnedNote = it }, label = model.tr("Keep on top", "保持置顶"))
            }
    }
}

@Composable
private fun Modifier.componentBounds(model: DemoModel, id: String): Modifier {
    DisposableEffect(model, id) { onDispose { model.bounds.remove(id) } }
    return onGloballyPositioned { model.bounds[id] = it.boundsInWindow() }
}

private fun Modifier.demoBounds(model: DemoModel, key: String): Modifier = onGloballyPositioned {
    model.bounds[key] = it.boundsInRoot()
}
