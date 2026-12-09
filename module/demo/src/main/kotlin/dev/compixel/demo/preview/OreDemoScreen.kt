package dev.compixel.demo.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.pages.*
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreScreen
import dev.compixel.ui.ore.layout.OreVerticalDivider
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabStyle
import dev.compixel.ui.ore.overlay.OreConfirmLinkDialog
import dev.compixel.ui.ore.overlay.OreConfirmLinkText
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreFontStyle
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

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
                            // Side-navigation filter box (also supplies `profile` bounds on Overview for acceptance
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
                                DemoPage.Overview -> OverviewPage(model, hasNative) { en, cn -> model.tr(en, cn) }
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
