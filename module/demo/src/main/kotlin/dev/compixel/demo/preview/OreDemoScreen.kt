@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.demo.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.button.OreMenuButton
import dev.compixel.ui.ore.button.OreSplitButton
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
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.navigation.OreTabStyle
import dev.compixel.ui.ore.navigation.OreTreeNode
import dev.compixel.ui.ore.navigation.OreTreeView
import dev.compixel.ui.ore.overlay.OreConfirmLinkDialog
import dev.compixel.ui.ore.overlay.OreConfirmLinkText
import dev.compixel.ui.ore.overlay.OreContextMenuArea
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.overlay.OreToggletip
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.overlay.OreWindow
import dev.compixel.ui.ore.scroll.OreHorizontalScrollbar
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
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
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
        Box(Modifier.fillMaxSize()) {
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
                    OreBadge("ORE UI", tone = OreTone.Primary)
                    OreBadge("MIT", tone = OreTone.Neutral)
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
                        OreIcon(DemoGitHubIcon, Modifier.size(12.dp), color = tint)
                    }
                },
            ) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val sidebarWidth = if (maxWidth >= 320.dp) 118.dp else 88.dp
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val navigationScroll = rememberScrollState()
                        val filterText = if (model.page == DemoPage.Overview) model.query else model.navFilter
                        val filteredEntries = allEntries.filter { it.matches(filterText) }
                        Column(
                            Modifier.width(sidebarWidth).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Carbon Side-Navigation Find box (also supplies `profile` bounds on Overview for
                            // acceptance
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
                                leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
                            )
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                Column(
                                    Modifier.fillMaxSize().padding(end = 7.dp).verticalScroll(navigationScroll),
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                ) {
                                    DemoNavEntry(
                                        selected = model.page == DemoPage.Overview,
                                        text = model.tr("Overview", "总览"),
                                        onClick = { model.page = DemoPage.Overview },
                                    )
                                    if (filteredEntries.isNotEmpty()) {
                                        OreDivider(Modifier.padding(vertical = 3.dp))
                                        OreText(
                                            model.tr("SHOWCASES", "展厅列表"),
                                            Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            style = OreTheme.typography.caption,
                                            color = OreTheme.colors[OreColors.mutedText],
                                        )
                                        filteredEntries.forEach { entry ->
                                            DemoNavEntry(
                                                selected = model.page == entry.page,
                                                text = entry.title(zh),
                                                onClick = { model.page = entry.page },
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
                                DemoPage.Overview ->
                                    ShowcaseOverviewPage(model, hasNative) { en, cn -> model.tr(en, cn) }
                                DemoPage.Settings -> SettingsPage(model)
                                DemoPage.Catalog -> CatalogPage(model)
                                DemoPage.Buttons -> ButtonsPage(model)
                                DemoPage.Icons -> IconsPage(model)
                                DemoPage.Fields -> FieldsPage(model)
                                DemoPage.Toggles,
                                DemoPage.Sliders -> SwitchAndSliderPage(model)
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
                                    if (nativeContent != null) nativeContent(Modifier.fillMaxSize())
                                    else ButtonsPage(model)
                                DemoPage.Accordion -> AccordionPage(model)
                                DemoPage.Progress -> ProgressPage(model)
                                DemoPage.Notifications -> NotificationsPage(model)
                                DemoPage.Tabs -> TabsPage(model)
                                DemoPage.UiShell -> UiShellPage(model)
                                DemoPage.Modal -> ModalPage(model)
                                DemoPage.Breadcrumb -> BreadcrumbPage(model)
                                DemoPage.CodeSnippet -> CodeSnippetPage(model)
                                DemoPage.DataTable -> DataTablePage(model)
                                DemoPage.Link -> LinkPage(model)
                                DemoPage.Loading -> LoadingPage(model)
                                DemoPage.Pagination -> PaginationPage(model)
                                DemoPage.Popover -> PopoverPage(model)
                            }
                        }
                    }
                }
            }
            if (model.page == DemoPage.Windows && model.windowOpen) {
                DemoFloatingInspectorWindow(model)
            }
            if (model.dialog) {
                val link = model.pendingLink
                OreConfirmLinkDialog(
                    url = link.url,
                    onDismissRequest = { model.dialog = false },
                    text =
                        OreConfirmLinkText(
                            title = model.tr("Open ${link.titleEn}?", "打开 ${link.titleZh}？"),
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
                        ),
                )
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
    val soundPlayer = LocalSoundPlayer.current
    val clickSound = OreTheme.sounds[OreSounds.button]
    val tint = if (hovered) colors[OreColors.text] else colors[OreColors.mutedText]
    OreTooltip(tooltip, mode = OreTooltipMode.Immediate) {
        Box(
            modifier
                .size(18.dp)
                .background(if (hovered) colors[OreColors.rowHover] else Color.Transparent)
                .semantics { contentDescription = description }
                .clickable(interactions, indication = null, role = Role.Button) {
                    onClick()
                    soundPlayer.play(clickSound)
                },
            contentAlignment = Alignment.Center,
        ) {
            icon(tint)
        }
    }
}

@Composable
private fun DemoNavEntry(selected: Boolean, text: String, onClick: () -> Unit) {
    OreTab(text, selected, onClick, Modifier.fillMaxWidth(), style = OreTabStyle.Sidebar)
}

@Composable
private fun SettingsPage(model: DemoModel) {
    val colors = OreTheme.colors
    val layoutModes = listOf(model.tr("Compact", "紧凑"), model.tr("Standard", "标准"), model.tr("Comfortable", "宽松"))
    var autoSaveMinutes by remember { mutableIntStateOf(10) }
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
                        model.formSelectChoice = 1
                        autoSaveMinutes = 10
                        model.enabled = true
                        autoSave = true
                        model.volume = 0.65f
                    },
                    style = OreButtonStyle.InlineTonal,
                )
            },
        )
        ShowcaseGroup(title = model.tr("Workspace profile", "工作区配置")) {
            OreTextField(
                model.query,
                { model.query = it },
                label = model.tr("Profile name", "配置名称"),
                placeholder = model.tr("Enter a profile name…", "输入配置名称…"),
                supportingText =
                    model.tr(
                        "Shown in the launcher sidebar and exported presets.",
                        "用于启动列表展示及配置预设导出。",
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
                        model.tr("Interface density", "界面布局密度"),
                        style = OreTheme.typography.label,
                        color = colors[OreColors.mutedText],
                    )
                    OreSelect(
                        layoutModes.indices.toList(),
                        model.formSelectChoice,
                        { model.formSelectChoice = it },
                        Modifier.fillMaxWidth(),
                        optionLabel = { layoutModes[it] },
                    )
                }
                OreIntField(
                    autoSaveMinutes,
                    { autoSaveMinutes = it },
                    Modifier.weight(1f),
                    range = 1..60,
                    label = model.tr("Auto-save interval (min)", "自动保存间隔（分钟）"),
                )
            }
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Audio & preferences", "音频与偏好设置")) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OreText(model.tr("Notification sounds", "提示音效"))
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
                leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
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
                        OreIcon(
                            OreGlyph.CycleArrows,
                            Modifier.size(16.dp),
                            colors[OreColors.indicator],
                            Color.Transparent,
                        )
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
    var secondarySelected by remember { mutableStateOf(true) }
    var outlinedSelected by remember { mutableStateOf(true) }
    var ghostSelected by remember { mutableStateOf(true) }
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
        }
        ShowcaseGroup(
            title = model.tr("Standard styles", "标准按钮样式"),
            description =
                model.tr(
                    "Primary, Warning, Danger, and Secondary share the 2dp lower ledge; Outlined and Ghost stay flat.",
                    "主按钮、警告、危险与次要按钮带 2dp 立体底沿；描边与幽灵按钮保持扁平。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Primary", "主要"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Primary,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Checkmark) }) else null,
                )
                OreButton(
                    model.tr("Warning", "警告"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Warning,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.ExclamationTriangle) }) else null,
                )
                OreButton(
                    model.tr("Danger", "危险"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Danger,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Trash) }) else null,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Secondary", "次要"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Secondary,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Gear) }) else null,
                )
                OreButton(
                    model.tr("Outlined", "描边"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Outlined,
                )
                OreButton(
                    model.tr("Ghost", "幽灵"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Ghost,
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Selected toggle states", "工具栏选中态"),
            description =
                model.tr(
                    "Secondary elevates to Primary; Outlined adds a tinted fill and indicator border; Ghost stays borderless with a subtle tint.",
                    "Secondary 切换为主色立体键帽；Outlined 显示浅主色底与指示色描边；Ghost 保持无边框，仅以浅主色底标示选中。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    if (secondarySelected) model.tr("Secondary (on)", "次要（选中）")
                    else model.tr("Secondary (off)", "次要（未选）"),
                    { secondarySelected = !secondarySelected },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    selected = secondarySelected,
                    style = OreButtonStyle.Secondary,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Pin) }) else null,
                )
                OreButton(
                    if (outlinedSelected) model.tr("Outlined (on)", "描边（选中）") else model.tr("Outlined (off)", "描边（未选）"),
                    { outlinedSelected = !outlinedSelected },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    selected = outlinedSelected,
                    style = OreButtonStyle.Outlined,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Funnel) }) else null,
                )
                OreButton(
                    if (ghostSelected) model.tr("Ghost (on)", "幽灵（选中）") else model.tr("Ghost (off)", "幽灵（未选）"),
                    { ghostSelected = !ghostSelected },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    selected = ghostSelected,
                    style = OreButtonStyle.Ghost,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Bookmark) }) else null,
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
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlinePrimary,
                )
                OreIconButton(
                    model.tr("Inline primary icon", "行内主图标"),
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlinePrimary,
                ) {
                    OreIcon(OreGlyph.Plus)
                }
                OreButton(
                    model.tr("Inline tonal", "行内轻按钮"),
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlineTonal,
                )
                OreIconButton(
                    model.tr("Inline tonal icon", "行内轻图标"),
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlineTonal,
                ) {
                    OreIcon(OreGlyph.Gear)
                }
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
                for ((glyph, style, tip) in
                    listOf(
                        Triple(OreGlyph.Plus, OreButtonStyle.Primary, model.tr("Add", "添加")),
                        Triple(OreGlyph.Pencil, OreButtonStyle.Secondary, model.tr("Edit", "编辑")),
                        Triple(OreGlyph.ExclamationTriangle, OreButtonStyle.Warning, model.tr("Warning", "警告")),
                        Triple(OreGlyph.Trash, OreButtonStyle.Danger, model.tr("Delete", "删除")),
                        Triple(OreGlyph.Funnel, OreButtonStyle.Outlined, model.tr("Filter", "筛选")),
                        Triple(OreGlyph.Gear, OreButtonStyle.Ghost, model.tr("Settings", "设置")),
                    )) {
                    OreIconButton(tip, {}, enabled = interactiveEnabled, style = style) { OreIcon(glyph) }
                }
                OreVerticalDivider(Modifier.height(16.dp))
                for ((style, en) in
                    listOf(
                        OreButtonStyle.Primary to interactiveEnabled,
                        OreButtonStyle.Secondary to interactiveEnabled,
                        OreButtonStyle.Ghost to interactiveEnabled,
                        OreButtonStyle.Secondary to false,
                    )) {
                    OreIconButton(model.tr("Custom", "自定义"), {}, enabled = en, style = style) {
                        val contentColor = OreTheme.contentColor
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
    var helperValue by remember { mutableStateOf("project_alpha") }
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
                    leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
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
private fun SwitchAndSliderPage(model: DemoModel) {
    var autoSaveDrafts by remember { mutableStateOf(true) }
    var soundAlerts by remember { mutableStateOf(false) }
    var sliderEnabled by remember { mutableStateOf(true) }
    var stepped by remember { mutableFloatStateOf(3f) }
    var columns by remember { mutableFloatStateOf(12f) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Switch & Slider", "开关与滑块"),
            subtitle =
                model.tr(
                    "Instant binary OreSwitch toggles paired with continuous and discrete snapping OreSlider controls.",
                    "即时生效的立体拨动开关（OreSwitch）与连续 / 分段磁吸滑块（OreSlider）。",
                ),
            apiTag = "OreSwitch · OreSlider",
        )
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
                    OreText(model.tr("Auto-save drafts while editing", "编辑时自动保存草稿"), Modifier.weight(1f))
                    OreSwitch(autoSaveDrafts, { autoSaveDrafts = it })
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
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Continuous slider & switch linkage", "连续滑块与开关联动"),
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (preset in listOf(0f, 0.5f, 1f)) {
                        OreButton(
                            "${(preset * 100).toInt()}%",
                            { model.slider = preset },
                            enabled = sliderEnabled,
                            style = OreButtonStyle.InlineTonal,
                        )
                    }
                    OreText(
                        "${(model.slider * 100).roundToInt()}%",
                        style = OreTheme.typography.mono,
                        color = if (sliderEnabled) colors[OreColors.indicator] else colors[OreColors.disabledText],
                    )
                }
            },
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OreText(model.tr("Enable master volume", "启用主音量"))
                        OreText(
                            model.tr(
                                "Toggle off to preview the disabled slider state live.",
                                "关闭开关可实时预览下方滑块的禁用态。",
                            ),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSwitch(sliderEnabled, { sliderEnabled = it })
                }
                OreSlider(model.slider, { model.slider = it }, enabled = sliderEnabled)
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
                    OreText(model.tr("Grid columns (4–16, 4 steps)", "网格列数（4–16，4 步）"))
                    OreText("${columns.roundToInt()} " + model.tr("cols", "列"), style = OreTheme.typography.mono)
                }
                OreSlider(columns, { columns = it }, valueRange = 4f..16f, steps = 4)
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
        DemoDeviceRow(
            0,
            "Core Router",
            "主路由器",
            "Wi-Fi 6 · 12 devices connected",
            "Wi-Fi 6 · 已连接 12 台设备",
            "ONLINE",
            null,
        ),
        DemoDeviceRow(
            1,
            "Cloud Drive",
            "云端网盘",
            "2 TB plan · 78% used",
            "2 TB 空间 · 已用 78%",
            "78%",
            OreGlyph.Folder,
        ),
        DemoDeviceRow(2, "Build Runner", "构建任务引擎", "6 workers active", "6 个工作线程运行中", "142/s", OreGlyph.Gear),
        DemoDeviceRow(3, "Download Manager", "下载管理器", "3 files downloading", "3 个文件正在下载", "64 MB/s", OreGlyph.Download),
        DemoDeviceRow(4, "Backup Uploader", "自动备份上传", "Nightly photo archive", "每日相册增量归档", "16 MB/s", OreGlyph.Upload),
        DemoDeviceRow(
            5,
            "Remote VPN Tunnel",
            "远程加密隧道",
            "Offline — certificate expired",
            "离线 — 证书已过期",
            "OFF",
            OreGlyph.Lock,
            enabled = false,
        ),
        DemoDeviceRow(
            6,
            "Project Notes",
            "项目笔记",
            "Markdown sync · 48 docs",
            "Markdown 同步 · 48 篇文档",
            "IDLE",
            OreGlyph.Document,
        ),
        DemoDeviceRow(
            7,
            "Invoice Archive",
            "账单与发票归档",
            "2026 Q4 reconciliation",
            "2026 第四季度核对中",
            "BUSY",
            OreGlyph.Document,
        ),
        DemoDeviceRow(
            8,
            "Media Player",
            "音乐播放器",
            "Focus playlist · 320 kbps",
            "专注歌单 · 播放中",
            "PLAY",
            OreGlyph.Play,
        ),
        DemoDeviceRow(9, "Podcast Queue", "播客队列", "Paused at 18:42", "暂停于 18:42", "IDLE", OreGlyph.Pause),
        DemoDeviceRow(10, "Smart Home Hub", "智能家居中枢", "Living room · 8 sensors", "客厅 · 8 个传感器在线", "24°C", null),
        DemoDeviceRow(
            11,
            "Legacy Printer (Locked)",
            "旧式打印机（已锁定）",
            "Disabled by administrator",
            "已被管理员禁用",
            "LOCK",
            OreGlyph.Lock,
            enabled = false,
        ),
        DemoDeviceRow(
            12,
            "Reading List",
            "稍后阅读书签",
            "Articles · Recipes · Guides",
            "文章 · 食谱 · 教程",
            "24",
            OreGlyph.Bookmark,
        ),
        DemoDeviceRow(
            13,
            "Local Snapshot",
            "本地系统快照",
            "Standby · saved 10m ago",
            "就绪 · 10 分钟前已保存",
            "RDY",
            OreGlyph.Save,
        ),
        DemoDeviceRow(
            14,
            "Favorites Index",
            "收藏夹索引",
            "Threshold: 500 items",
            "上限：500 条收藏",
            "HIGH",
            OreGlyph.Star,
        ),
        DemoDeviceRow(
            15,
            "Webhook Relay",
            "消息推送网关",
            "Active · 120 events/min",
            "运行中 · 120 条/分钟",
            "120/m",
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
            title = model.tr("List", "列表"),
            subtitle =
                model.tr(
                    "Borderless zebra or plain rows with leading accent selection bar, disabled rows, and trailing actions.",
                    "无边框斑马纹 / 纯净行、左侧选中强调条、禁用行与行尾紧凑操作。",
                ),
            apiTag = "OreListItem",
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
                options =
                    listOf(
                        model.tr("Single-line", "紧凑单行"),
                        model.tr("Detailed", "双行 + 操作"),
                        model.tr("Read-only", "只读行"),
                    ),
                selectedIndex = model.listDensityMode.coerceIn(0, 2),
                onSelectionChange = { model.listDensityMode = it },
                modifier = Modifier.weight(1.5f),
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
                        val readOnly = model.listDensityMode == 2
                        val isSelected = !readOnly && model.selected == device.id
                        OreListItem(
                            selected = isSelected,
                            onClick = if (readOnly) null else ({ model.selected = device.id }),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = if (readOnly) true else device.enabled,
                            striped = model.listZebra && index % 2 == 1,
                        ) {
                            if (device.glyph == null) {
                                OreIcon(DemoNetworkArt, Modifier.size(12.dp))
                            } else {
                                OreIcon(device.glyph, Modifier.size(11.dp), shadowColor = Color.Transparent)
                            }
                            if (model.listDensityMode == 0 || readOnly) {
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
                                        if (readOnly || device.enabled) colors[OreColors.mutedText]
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
                        color = colors[OreColors.indicator],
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
                            model.tr("Previous page", "上一页"),
                            { model.scrollPage-- },
                            enabled = model.scrollPage > 0,
                            style = OreButtonStyle.InlineTonal,
                        ) {
                            OreIcon(OreGlyph.Minus)
                        }
                        OreIconButton(
                            model.tr("Next page", "下一页"),
                            { model.scrollPage++ },
                            Modifier.componentBounds(model, "slots-next"),
                            enabled = model.scrollPage < maximum,
                            style = OreButtonStyle.InlineTonal,
                        ) {
                            OreIcon(OreGlyph.Plus)
                        }
                    }
                },
            ) {
                Row(
                    Modifier.height(slotSize * model.scrollRows).componentBounds(model, "slots-paged").onPointerEvent(
                        PointerEventType.Scroll
                    ) { event ->
                        val delta = event.changes.sumOf { it.scrollDelta.y.toDouble() }
                        if (delta != 0.0 && event.changes.none { it.isConsumed }) {
                            val next = (model.scrollPage + if (delta > 0.0) 1 else -1).coerceIn(0, maximum)
                            if (next != model.scrollPage) {
                                model.scrollPage = next
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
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
                    model.tr("Design", "设计"),
                    { toolbarMode = 0 },
                    style = OreButtonStyle.Secondary,
                    selected = toolbarMode == 0,
                )
                OreButton(
                    model.tr("Outline", "大纲"),
                    { toolbarMode = 1 },
                    style = OreButtonStyle.Secondary,
                    selected = toolbarMode == 1,
                )
                OreButton(
                    model.tr("Preview", "预览"),
                    { toolbarMode = 2 },
                    style = OreButtonStyle.Outlined,
                    selected = toolbarMode == 2,
                )
                Spacer(Modifier.weight(1f))
                OreButton(
                    model.tr("Run", "运行"),
                    {},
                    style = OreButtonStyle.Primary,
                    leadingIcon = { OreIcon(OreGlyph.Play) },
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
        ShowcaseGroup(
            title = model.tr("Vertical & horizontal scrollbars", "纵向与横向滚动条"),
            description =
                model.tr(
                    "Both OreScrollbar and OreHorizontalScrollbar ship in Minimal and Classic styles; hold Shift + wheel to scroll horizontally.",
                    "OreScrollbar 与 OreHorizontalScrollbar 均提供简约扁平与经典立体两种风格，按住 Shift + 滚轮即可横向滚动。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val minimalScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Minimal (vertical)", "简约扁平（纵向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth().height(56.dp), style = OreSurfaceStyle.Recessed) {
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
                        model.tr("Classic Ore (vertical)", "经典立体（纵向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth().height(56.dp), style = OreSurfaceStyle.Recessed) {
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val minimalHScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Minimal (horizontal)", "简约扁平（横向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                        Column(
                            Modifier.fillMaxWidth().padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(minimalHScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                repeat(8) {
                                    OreText(
                                        model.tr("Column ${it + 1}", "横向栏目 ${it + 1}"),
                                        maxLines = 1,
                                    )
                                }
                            }
                            OreHorizontalScrollbar(
                                minimalHScroll,
                                Modifier.fillMaxWidth(),
                                style = OreScrollbarStyle.Minimal,
                            )
                        }
                    }
                }
                val classicHScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Classic Ore (horizontal)", "经典立体（横向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                        Column(
                            Modifier.fillMaxWidth().padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(classicHScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                repeat(8) {
                                    OreText(
                                        model.tr("Column ${it + 1}", "横向栏目 ${it + 1}"),
                                        maxLines = 1,
                                    )
                                }
                            }
                            OreHorizontalScrollbar(
                                classicHScroll,
                                Modifier.fillMaxWidth(),
                                style = OreScrollbarStyle.Classic,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionPage(model: DemoModel) {
    val choices = listOf(model.tr("Low", "低"), model.tr("Medium", "中"), model.tr("High", "高"), model.tr("Ultra", "极高"))
    var dismissedTags by remember { mutableStateOf(setOf<Int>()) }
    val colors = OreTheme.colors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoColumns = maxWidth >= 320.dp
        ShowcaseScrollPage {
            ShowcasePageHeader(
                title = model.tr("Selection & Select", "选择控件集"),
                subtitle =
                    model.tr(
                        "Dropdown select, pixel-diamond radio group, segmented control, filter chips, and boolean/tri-state checkboxes.",
                        "下拉框、像素菱形单选框、分段切换、多选/可关闭筛选标签与二态/三态复选框。",
                    ),
                apiTag = "Select · Radio · Checkbox · Chip",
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
                            val tags = listOf(model.tr("Photos", "图片"), model.tr("Docs", "文档"), model.tr("Audio", "音频"))
                            tags.forEachIndexed { idx, tag ->
                                if (idx !in dismissedTags) {
                                    OreChip(
                                        label = tag,
                                        selected = idx == 0,
                                        onClick = {},
                                        leadingIcon = { OreIcon(OreGlyph.Funnel) },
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
                        title = model.tr("Checkbox & tri-state (OreCheckbox)", "复选框与三态联动（OreCheckbox）"),
                        description =
                            model.tr(
                                "Parent box reflects Off / Indeterminate / On; disabled states shown below.",
                                "父级框自动同步未选 / 部分选中 / 全选，下方对比三种禁用态。",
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
                                model.tr("Documents", "文档"),
                                model.tr("Media files", "媒体文件"),
                                model.tr("Backups", "备份"),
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OreCheckbox(false, {}, enabled = false, label = model.tr("Off", "未选"))
                            OreCheckbox(true, {}, enabled = false, label = model.tr("On", "已选"))
                            OreCheckbox(
                                ToggleableState.Indeterminate,
                                {},
                                enabled = false,
                                label = model.tr("Mixed", "部分"),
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
    var showGrid by remember { mutableStateOf(true) }
    var sortAscending by remember { mutableStateOf(true) }
    val colors = OreTheme.colors
    val actions =
        listOf(
            OreMenuItem("copy", model.tr("Copy", "复制"), icon = { OreIcon(OreGlyph.Copy) }, shortcut = "Ctrl+C") {
                model.menuAction = model.tr("Copied", "已复制")
            },
            OreMenuItem("rename", model.tr("Rename", "重命名"), icon = { OreIcon(OreGlyph.Pencil) }) {
                model.menuAction = model.tr("Rename selected", "已选择重命名")
            },
            OreMenuItem("disabled", model.tr("Unavailable", "不可用"), enabled = false) {},
            OreMenuItem(
                "remove",
                model.tr("Remove", "删除"),
                icon = { OreIcon(OreGlyph.Trash) },
                danger = true,
                dividerBefore = true,
            ) {
                model.menuAction = model.tr("Removed", "已删除")
            },
        )
    val viewOptions =
        listOf(
            OreMenuItem("grid", model.tr("Show grid lines", "显示网格线"), checked = showGrid) {
                showGrid = !showGrid
                model.menuAction = model.tr("Toggled grid lines", "已切换网格线")
            },
            OreMenuItem("sort", model.tr("Sort ascending", "升序排列"), checked = sortAscending) {
                sortAscending = !sortAscending
                model.menuAction = model.tr("Toggled sort order", "已切换排序方向")
            },
            OreMenuItem(
                "pin",
                model.tr("Pin to toolbar", "固定到工具栏"),
                icon = { OreIcon(OreGlyph.Pin) },
                dividerBefore = true,
            ) {
                model.menuAction = model.tr("Pinned to toolbar", "已固定到工具栏")
            },
            OreMenuItem(
                "reset",
                model.tr("Reset view", "重置视图"),
                icon = { OreIcon(OreGlyph.Undo) },
                shortcut = "Ctrl+0",
                danger = true,
                dividerBefore = true,
            ) {
                showGrid = true
                sortAscending = true
                model.menuAction = model.tr("View reset", "已重置视图")
            },
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Menu & Menu buttons", "弹出菜单与菜单按钮"),
            subtitle =
                model.tr(
                    "Flat transient menus, right-click context areas, standardized OreMenuButton triggers, and unified OreSplitButton combos.",
                    "扁平临时弹出菜单、右键菜单区域，以及标准化的菜单按钮（OreMenuButton）与连体拆分组合按钮（OreSplitButton）。",
                ),
            apiTag = "OreMenu · OreMenuButton · OreSplitButton",
        )
        ShowcaseGroup(
            title = model.tr("Menu buttons & Split combo buttons", "菜单按钮与连体拆分组合按钮"),
            description =
                model.tr(
                    "OreMenuButton manages expanded state and chevron flip automatically; OreSplitButton joins a primary action with a dropdown menu in one unified casing.",
                    "OreMenuButton 自动托管展开态与箭头翻转；OreSplitButton 将左侧高频主动作与右侧下拉菜单合为一体，方向键可上下导航。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OreMenuButton(
                    text = model.tr("Open menu", "打开菜单"),
                    items = actions,
                    modifier = Modifier.componentBounds(model, "menu-button"),
                    style = OreButtonStyle.Secondary,
                )
                OreMenuButton(
                    text = model.tr("View options", "视图选项"),
                    items = viewOptions,
                    style = OreButtonStyle.Outlined,
                    leadingIcon = { OreIcon(OreGlyph.Sliders) },
                )
                OreSplitButton(
                    text = model.tr("Save", "保存"),
                    onClick = { model.menuAction = model.tr("Saved immediately", "已直接执行保存") },
                    items = actions,
                    style = OreButtonStyle.Primary,
                    leadingIcon = { OreIcon(OreGlyph.Save) },
                    menuDescription = model.tr("More save actions", "更多操作"),
                )
                OreSplitButton(
                    text = model.tr("Export", "导出"),
                    onClick = { model.menuAction = model.tr("Exported file", "已执行默认导出") },
                    items = viewOptions,
                    style = OreButtonStyle.Secondary,
                    menuDescription = model.tr("Export options", "导出选项"),
                )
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
                    color =
                        if (model.menuAction.isEmpty()) colors[OreColors.mutedText] else colors[OreColors.indicator],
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
                    label = model.tr("Bounded count (1–64)", "限幅数量（1–64）"),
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
            Color(0xFF3368A6) to model.tr("Cobalt", "钴蓝"),
            Color(0xFF3A8026) to model.tr("Emerald", "翠绿"),
            Color(0xFFB47E14) to model.tr("Amber", "琥珀"),
            Color(0xFFB84248) to model.tr("Crimson", "绯红"),
            Color(0xCC3C8527) to model.tr("Translucent", "半透绿"),
            Color(0xFFECEEF5) to model.tr("White", "纯白"),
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
                            .border(1.dp, if (active) colors[OreColors.indicator] else colors[OreColors.border])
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
        // Real 3-level nested hierarchy (~1,000+ nodes: 16 Groups × 8 Folders × 8 Files), NOT a flat list.
        return List(16) { r ->
            val groupId = if (r == 0) "world" else "group-$r"
            val groupLabel = if (r == 0) model.tr("Workspace (Group 0)", "工作区（分组 0）") else model.tr("Group $r", "分组 $r")
            OreTreeNode(
                groupId,
                groupLabel,
                List(8) { s ->
                    OreTreeNode(
                        "$groupId-s$s",
                        model.tr("Folder $r.$s", "目录 $r.$s"),
                        List(8) { n ->
                            OreTreeNode(
                                "$groupId-s$s-n$n",
                                model.tr("Document $r.$s.$n", "文档 $r.$s.$n"),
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
            model.tr("Workspace", "工作区配置"),
            listOf(
                OreTreeNode("general", model.tr("General", "通用设置")),
                OreTreeNode(
                    "render",
                    model.tr("Appearance", "外观与显示"),
                    listOf(
                        OreTreeNode("lighting", model.tr("Color Theme", "主题配色")),
                        OreTreeNode("particles", model.tr("Animations", "交互动效")),
                        OreTreeNode("shaders", model.tr("Font & Scale", "字体与缩放")),
                    ),
                ),
                OreTreeNode(
                    "modules",
                    model.tr("Modules", "功能模块"),
                    listOf(
                        OreTreeNode("editor", model.tr("Code Editor", "代码编辑器")),
                        OreTreeNode("terminal", model.tr("Terminal", "内置终端")),
                        OreTreeNode("explorer", model.tr("File Explorer", "文件浏览器")),
                    ),
                ),
                OreTreeNode("server", model.tr("Admin Policy (locked)", "管理员策略（已锁定）"), enabled = false),
            ),
        ),
        OreTreeNode(
            "packs",
            model.tr("Extensions", "扩展与主题包"),
            listOf(
                OreTreeNode("pack-ore", model.tr("CompixelUI Ore Theme", "CompixelUI Ore 主题")),
                OreTreeNode("pack-icons", model.tr("16px SVG Icon Atlas", "16px 矢量图标集")),
                OreTreeNode("pack-fonts", model.tr("Compixel Pixel & Modern", "Compixel 像素 / 现代字体")),
            ),
        ),
        OreTreeNode(
            "network",
            model.tr("Cloud Services", "云端服务"),
            listOf(
                OreTreeNode("net-cells", model.tr("File Storage (10)", "云盘空间（10）")),
                OreTreeNode("net-cpus", model.tr("Worker Nodes (4)", "工作节点（4）")),
                OreTreeNode("net-buses", model.tr("Sync Channels", "同步通道")),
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
            title = model.tr("Tooltip & Toggletip", "悬停提示与点击提示"),
            subtitle =
                model.tr(
                    "Hover tooltips (immediate & lockable 3-layer nested) alongside click-toggled OreToggletip bubbles built on OrePopover.",
                    "带指向箭头的悬停提示（即时与三层可锁定嵌套）以及基于 OrePopover 的点击常驻提示（OreToggletip）。",
                ),
            apiTag = "OreTooltip · OreToggletip · OrePopover",
        )
        ShowcaseGroup(
            title = model.tr("Immediate tooltips & Icon toggletip", "即时悬停提示与图标点击提示"),
            description =
                model.tr(
                    "Immediate tooltips close on leave; the `?` icon pairs a hover hint on the icon itself with a click-toggled OreToggletip.",
                    "即时提示移开即收起；右侧 `?` 帮助图标仅在鼠标移到图标本身时显简短提示，点击后展开常驻交互说明气泡。",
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
                    model.tr("Refresh data from server", "刷新并同步最新数据"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreIconButton(model.tr("Sync", "同步"), {}, style = OreButtonStyle.Outlined) {
                        OreIcon(OreGlyph.CycleArrows)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreToggletip(
                        tip = { dismiss ->
                            OreText(
                                model.tr(
                                    "Toggletips stay open after clicking the help icon so you can read details or activate links inside.",
                                    "点击提示由问号图标点击开关，展开后保持常驻，方便阅读长说明或点击内部链接。",
                                ),
                                style = OreTheme.typography.caption,
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OreLink(
                                    model.tr("Open Popover page →", "查看独立 Popover →"),
                                    onClick = {
                                        dismiss()
                                        model.page = DemoPage.Popover
                                    },
                                    style = OreTheme.typography.caption,
                                )
                                OreLink(
                                    model.tr("Close", "关闭"),
                                    onClick = dismiss,
                                    style = OreTheme.typography.caption,
                                )
                            }
                        },
                        contentDescription = model.tr("Show details", "查看说明"),
                        hoverTooltip = model.tr("Click for details (OreToggletip)", "点击展开常驻说明（OreToggletip）"),
                    )
                    OreText(
                        model.tr("Icon help", "点击图标说明"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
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
                                        OreText(model.tr("Inspect this entry", "查看这条记录"))
                                    }
                                }
                            },
                            modifier = Modifier.componentBounds(model, "tooltip-term"),
                        ) {
                            OreText(
                                model.tr("Hover this term for details →", "悬停这个词条查看详情 →"),
                                color = colors[OreColors.indicator],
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
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShowcasePageHeader(
            title = model.tr("Floating window", "浮动窗口"),
            subtitle =
                model.tr(
                    "Non-modal draggable & 8-way resizable OreWindow overlaid freely across the full screen.",
                    "非模态可拖拽、八向缩放的 OreWindow 浮窗，可在整个屏幕范围内自由移动，背景保持可交互。",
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
                    model.windowState.position = DpOffset(180.dp, 128.dp)
                    model.windowState.size = DpSize(248.dp, 168.dp)
                    model.windowOpen = true
                },
                style = OreButtonStyle.Secondary,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomEnd) {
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

@Composable
private fun DemoFloatingInspectorWindow(model: DemoModel) {
    val colors = OreTheme.colors
    var snapToGrid by remember { mutableStateOf(true) }
    var showGuides by remember { mutableStateOf(false) }
    var priority by remember { mutableIntStateOf(1) }
    var opacity by remember { mutableFloatStateOf(0.92f) }
    var savedCount by remember { mutableIntStateOf(0) }
    val bodyScroll = rememberScrollState()
    OreWindow(
        model.tr("Quick inspector", "快捷检查器"),
        { model.windowOpen = false },
        model.windowState,
        minimumSize = DpSize(176.dp, 124.dp),
        closeLabel = model.tr("Close", "关闭"),
        moveLabel = model.tr("Move window", "移动窗口"),
        resizeLabel = model.tr("Resize window", "缩放窗口"),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(bodyScroll),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreText(
                    model.tr("Layer properties", "图层属性"),
                    style = OreTheme.typography.label,
                    color = colors[OreColors.mutedText],
                )
                OreBadge(
                    text =
                        if (savedCount > 0) model.tr("Applied #$savedCount", "已应用 #$savedCount")
                        else model.tr("Live", "实时"),
                    tone = if (savedCount > 0) OreTone.Success else OreTone.Info,
                )
            }
            OreTextField(
                model.query,
                { model.query = it },
                Modifier.fillMaxWidth().componentBounds(model, "window-field"),
                placeholder = model.tr("Layer name...", "输入图层名称..."),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreText(
                    model.tr("Opacity", "不透明度"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
                OreSlider(
                    value = opacity,
                    onValueChange = { opacity = it },
                    modifier = Modifier.weight(1f),
                    valueRange = 0.2f..1f,
                )
                OreText(
                    "${(opacity * 100).roundToInt()}%",
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreSegmentedButton(
                options =
                    listOf(
                        model.tr("Low", "低"),
                        model.tr("Normal", "中"),
                        model.tr("High", "高"),
                    ),
                selectedIndex = priority,
                onSelectionChange = { priority = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreCheckbox(snapToGrid, { snapToGrid = it }, label = model.tr("Snap grid", "网格吸附"))
                OreCheckbox(showGuides, { showGuides = it }, label = model.tr("Guides", "参考线"))
            }
        }
        OreDivider()
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreButton(
                model.tr("Reset", "重置"),
                {
                    model.query = ""
                    opacity = 0.92f
                    priority = 1
                    snapToGrid = true
                    showGuides = false
                    savedCount = 0
                },
                style = OreButtonStyle.InlineTonal,
            )
            OreButton(
                model.tr("Apply", "应用"),
                { savedCount++ },
                style = OreButtonStyle.InlinePrimary,
            )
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
