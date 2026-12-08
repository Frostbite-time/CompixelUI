package dev.compixel.demo.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreCallout
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreProgressBar
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreColorPicker
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OrePanel
import dev.compixel.ui.ore.layout.OreSection
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.layout.OreTitleBarStyle
import dev.compixel.ui.ore.layout.OreToolbar
import dev.compixel.ui.ore.navigation.OreNavigationRail
import dev.compixel.ui.ore.navigation.OreNavigationRailItem
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.navigation.OreTabStyle
import dev.compixel.ui.ore.overlay.OreDialog
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/** Shared Carbon-style page header used across every component showcase page for uniform rhythm and typography. */
@Composable
internal fun ShowcasePageHeader(
    title: String,
    subtitle: String,
    apiTag: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = OreTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OreText(
                title,
                style = OreTheme.typography.headline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (apiTag != null) OreBadge(apiTag, tone = OreTone.Neutral)
            Spacer(Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        OreText(
            subtitle,
            style = OreTheme.typography.caption,
            color = colors[OreColors.mutedText],
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        OreDivider(Modifier.padding(top = 2.dp))
    }
}

/** Shared scrollable page frame with an aligned right-hand OreScrollbar and consistent vertical rhythm. */
@Composable
internal fun ShowcaseScrollPage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(end = OreTheme.metrics.scrollbarWidth + 4.dp).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
        OreScrollbar(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

/** Shared section heading block for grouping related component variants cleanly. */
@Composable
internal fun ShowcaseGroup(
    title: String,
    description: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                OreText(title, style = OreTheme.typography.title)
                if (description != null) {
                    OreText(
                        description,
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
            if (trailing != null) trailing()
        }
        content()
    }
}

/**
 * Same-frame visual comparison of form controls (`OreTextField`, `OreIntField`, `OreSelect`, `OreColorPicker`) so
 * height and material differences are directly inspectable side by side.
 */
@Composable
internal fun FormControlsComparisonSection(model: DemoModel) {
    val colors = OreTheme.colors
    val options = listOf(model.tr("Survival", "生存"), model.tr("Creative", "创造"), model.tr("Adventure", "冒险"))
    var compareText by remember { mutableStateOf("Certus") }
    ShowcaseGroup(
        title = model.tr("Same-frame form alignment", "表单控件同框对齐对比"),
        description =
            model.tr(
                "Bottom-aligned row comparing 16dp recessed wells (TextField / IntField), 20dp raised OreSelect, and 24dp color swatch.",
                "底对齐同排展示：直观对比 16dp 内凹输入框、20dp 凸起下拉框与 24dp 选色色块的高度和材质差异。",
            ),
    ) {
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    OreTextField(
                        compareText,
                        { compareText = it },
                        Modifier.weight(1f),
                        label = model.tr("OreTextField (16dp)", "文本框（16dp）"),
                        placeholder = model.tr("Filter…", "过滤…"),
                        leadingIcon = OreGlyph.MagnifyingGlass,
                    )
                    OreIntField(
                        model.intValue,
                        { model.intValue = it },
                        Modifier.weight(1f),
                        range = 0..100,
                        label = model.tr("OreIntField (16dp)", "整数框（16dp）"),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(
                            model.tr("OreSelect (20dp)", "下拉框（20dp）"),
                            style = OreTheme.typography.label,
                            color = colors[OreColors.mutedText],
                        )
                        OreSelect(
                            options.indices.toList(),
                            model.formSelectChoice,
                            { model.formSelectChoice = it },
                            Modifier.fillMaxWidth(),
                            optionLabel = { options[it] },
                        )
                    }
                }
                OreDivider()
                OreText(
                    model.tr("OreColorPicker hex row (24dp swatch vs 16dp OreTextField)", "选色器底行（24dp 色块 vs 16dp 文本框）"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
                OreColorPicker(
                    model.color,
                    { model.color = it },
                    Modifier.fillMaxWidth(),
                    planeHeight = 36.dp,
                    showAlpha = false,
                )
            }
        }
    }
}

@Composable
internal fun AccordionPage(model: DemoModel) {
    var showDividers by remember { mutableStateOf(true) }
    var lastAction by remember { mutableStateOf("") }
    val items =
        listOf(
            Triple(
                model.tr("Storage network", "存储网络"),
                model.tr("Ready", "就绪"),
                model.tr(
                    "OreSection collapses cleanly on click with a leading disclosure chevron and optional trailing slot.",
                    "OreSection 支持点击折叠/展开、左侧指示箭头与右侧操作位。",
                ),
            ),
            Triple(
                model.tr("Crafting CPU allocation", "合成核心分配"),
                model.tr("4 cores", "4 核心"),
                model.tr(
                    "Nested controls such as buttons, inputs, and checkboxes keep full keyboard and pointer focus.",
                    "内部可自由嵌套按钮、输入框或复选框，保留完整键鼠交互。",
                ),
            ),
            Triple(
                model.tr("Diagnostics & hot reload", "诊断与热重载"),
                model.tr("Idle", "空闲"),
                model.tr(
                    "Resource-pack icons and typography reload live via F3+T without reopening screens.",
                    "图标和字体可通过 F3+T 实时热重载，无需重启界面。",
                ),
            ),
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Accordion", "折叠面板"),
            subtitle =
                model.tr(
                    "Collapsible inspector groups with disclosure chevron, optional dividers, and trailing slots.",
                    "带展开指示箭头、可选分割线与尾随槽位的可折叠检查器分组。",
                ),
            apiTag = "OreSection",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(showDividers, { showDividers = it }, label = model.tr("Show dividers", "显示分割线"))
            Spacer(Modifier.weight(1f))
            OreButton(
                model.tr("Expand all", "全部展开"),
                { model.accordionOpen = items.indices.toSet() },
                style = OreButtonStyle.InlineTonal,
            )
            OreButton(
                model.tr("Collapse all", "全部折叠"),
                { model.accordionOpen = emptySet() },
                style = OreButtonStyle.InlineTonal,
            )
        }
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEachIndexed { index, (title, badge, body) ->
                    val open = index in model.accordionOpen
                    OreSection(
                        title = title,
                        expanded = open,
                        onExpandedChange = { next ->
                            model.accordionOpen = if (next) model.accordionOpen + index else model.accordionOpen - index
                        },
                        trailing = { OreBadge(badge, tone = if (open) OreTone.Primary else OreTone.Neutral) },
                        showDivider = showDividers,
                    ) {
                        OreText(body, color = OreTheme.colors[OreColors.mutedText])
                        if (index == 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OreButton(
                                    model.tr("Auto-balance", "自动均衡"),
                                    { lastAction = model.tr("Balanced 4 crafting CPUs", "已自动均衡 4 颗合成核心") },
                                    style = OreButtonStyle.InlinePrimary,
                                )
                                OreButton(
                                    model.tr("Reset", "重置"),
                                    { lastAction = model.tr("Reset CPU allocation", "已重置核心分配") },
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (lastAction.isNotEmpty()) {
            OreText(lastAction, style = OreTheme.typography.caption, color = OreTheme.colors[OreColors.accent])
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Static inspector heading", "静态分组标题"),
            description =
                model.tr(
                    "Omitting onExpandedChange renders a non-collapsible labeled section.",
                    "省略 onExpandedChange 时，OreSection 作为不可折叠的常规检查器分组使用。",
                ),
        ) {
            OreSection(title = model.tr("Network diagnostics", "网络诊断信息"), showDivider = showDividers) {
                OreText(
                    model.tr("128 channels active · 0 dropped ticks", "128 频道在线 · 0 丢刻"),
                    color = OreTheme.colors[OreColors.mutedText],
                )
            }
        }
    }
}

@Composable
internal fun ProgressPage(model: DemoModel) {
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Progress bar", "进度条"),
            subtitle =
                model.tr(
                    "Determinate and indeterminate progress bars (separated from Slider; visual redesign queued).",
                    "确定态与不定态进度指示器（已独立于滑块展示，视觉样式计划后续单独重设计）。",
                ),
            apiTag = "OreProgressBar",
        )
        ShowcaseGroup(
            title = model.tr("Determinate tones", "确定进度（全语义色）"),
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (preset in listOf(0f, 0.35f, 0.65f, 1f)) {
                        OreButton(
                            "${(preset * 100).toInt()}%",
                            { model.progressValue = preset },
                            style = OreButtonStyle.InlineTonal,
                        )
                    }
                    OreButton(
                        "-10%",
                        { model.progressValue = (model.progressValue - 0.1f).coerceIn(0f, 1f) },
                        style = OreButtonStyle.InlineTonal,
                    )
                    OreText("${(model.progressValue * 100).toInt()}%", style = OreTheme.typography.mono)
                    OreButton(
                        "+10%",
                        { model.progressValue = (model.progressValue + 0.1f).coerceIn(0f, 1f) },
                        style = OreButtonStyle.InlineTonal,
                    )
                }
            },
        ) {
            OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
                Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (tone in OreTone.entries) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                OreText(
                                    tone.name,
                                    style = OreTheme.typography.caption,
                                    color = colors[OreColors.mutedText],
                                )
                                OreText(
                                    "${(model.progressValue * 100).toInt()}%",
                                    style = OreTheme.typography.mono,
                                    color = colors[OreColors.mutedText],
                                )
                            }
                            OreProgressBar(model.progressValue, tone = tone)
                        }
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Indeterminate activity", "不确定加载态"),
            description =
                model.tr(
                    "Continuous sweeping indicator when total duration is unknown.",
                    "无法预估总耗时时的持续循环进度条。",
                ),
        ) {
            OreProgressBar(tone = OreTone.Primary)
            OreProgressBar(tone = OreTone.Warning)
        }
    }
}

@Composable
internal fun NotificationsPage(model: DemoModel) {
    var dismissNotice by remember { mutableStateOf(false) }
    var lastAction by remember { mutableStateOf("") }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Notifications & Badges", "通知横幅与状态徽章"),
            subtitle =
                model.tr(
                    "Semantic inline status banners (OreCallout) and compact status pills (OreBadge).",
                    "全语义行内通知横幅（OreCallout）与紧凑状态徽章（OreBadge）。",
                ),
            apiTag = "OreCallout · OreBadge",
        )
        ShowcaseGroup(
            title = model.tr("Inline callouts (OreCallout)", "行内通知横幅（OreCallout）"),
            description =
                model.tr(
                    "All 5 OreTone variants with optional trailing action buttons.",
                    "全部 5 种 OreTone 语义变体与可选尾随操作按钮。",
                ),
        ) {
            OreCallout(
                model.tr("Neutral — background status note or secondary hint.", "Neutral — 常规背景说明或次要状态提示。"),
                tone = OreTone.Neutral,
            )
            OreCallout(
                model.tr(
                    "Accent — informational banner (note: currently shares container hue with Primary).",
                    "Accent — 信息提示横幅（注：当前底色与 Primary 重合，待颜色语义收敛）。",
                ),
                tone = OreTone.Accent,
            )
            OreCallout(
                model.tr("Primary — crafting job queued and ready.", "Primary — 合成任务已排入队列并就绪。"),
                tone = OreTone.Primary,
            )
            OreCallout(
                model.tr("Warning — 2 upstream ingredients missing.", "Warning — 缺少 2 项上游原料，需要补料。"),
                tone = OreTone.Warning,
                action = {
                    OreButton(
                        model.tr("Inspect", "查看"),
                        { lastAction = model.tr("Opened missing-ingredients inspector", "已打开缺料检查器") },
                        style = OreButtonStyle.InlineTonal,
                    )
                },
            )
            OreCallout(
                model.tr("Danger — storage cell capacity reached (100%).", "Danger — 存储单元已满（100%），写入失败。"),
                tone = OreTone.Danger,
                action = {
                    OreButton(
                        model.tr("Fix", "处理"),
                        { lastAction = model.tr("Opened storage expansion wizard", "已打开存储扩容向导") },
                        style = OreButtonStyle.InlinePrimary,
                    )
                },
            )
            if (!dismissNotice) {
                OreCallout(
                    model.tr("Dismissible notice — click close to hide this callout.", "可关闭提示 — 点击右侧关闭此通知横幅。"),
                    tone = OreTone.Neutral,
                    action = {
                        OreIconButton(
                            OreGlyph.Cross,
                            model.tr("Dismiss", "关闭"),
                            { dismissNotice = true },
                            style = OreButtonStyle.InlineTonal,
                        )
                    },
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(
                        model.tr("Notice dismissed.", "通知已关闭。"),
                        style = OreTheme.typography.caption,
                        color = OreTheme.colors[OreColors.mutedText],
                    )
                    OreButton(
                        model.tr("Restore", "恢复显示"),
                        { dismissNotice = false },
                        style = OreButtonStyle.InlineTonal,
                    )
                }
            }
            if (lastAction.isNotEmpty()) {
                OreText(lastAction, style = OreTheme.typography.caption, color = OreTheme.colors[OreColors.accent])
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Status badges (OreBadge)", "状态徽章（OreBadge）"),
            description =
                model.tr(
                    "Solid semantic labels with optional leading icons or numeric counters.",
                    "实心语义标签，支持纯文本、前缀图标与数字计数。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                OreBadge("NEUTRAL", tone = OreTone.Neutral)
                OreBadge("ACCENT", tone = OreTone.Accent, leadingIcon = OreGlyph.InformationCircle)
                OreBadge("PRIMARY", tone = OreTone.Primary, leadingIcon = OreGlyph.Checkmark)
                OreBadge("WARNING", tone = OreTone.Warning, leadingIcon = OreGlyph.ExclamationTriangle)
                OreBadge("DANGER", tone = OreTone.Danger, leadingIcon = OreGlyph.ExclamationCircle)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                OreBadge("1.5s", tone = OreTone.Neutral)
                OreBadge("4", tone = OreTone.Primary)
                OreBadge("12", tone = OreTone.Warning)
                OreBadge("99+", tone = OreTone.Danger)
                OreBadge("LIVE", tone = OreTone.Primary, leadingIcon = OreGlyph.Play)
            }
        }
    }
}

@Composable
internal fun TabsPage(model: DemoModel) {
    var topTab by remember { mutableIntStateOf(0) }
    var sideTab by remember { mutableIntStateOf(0) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Tabs", "标签页"),
            subtitle =
                model.tr(
                    "Flat underline tabs (OreTabRow) and flush left-bar sidebar navigation (OreTabStyle.Sidebar).",
                    "扁平下划线标签栏（OreTabRow）与左侧强调条侧栏导航（OreTabStyle.Sidebar）。",
                ),
            apiTag = "OreTabRow · OreTab",
        )
        ShowcaseGroup(
            title = model.tr("Underline tabs (OreTabRow)", "下划线标签栏（OreTabRow）"),
            description =
                model.tr(
                    "Active tab displays a crisp 3-side outline and 2dp bottom accent bar.",
                    "激活态标签带三边细框与 2dp 底部强调线，无旧版 3D 凸起。",
                ),
        ) {
            OreTabRow {
                OreTab(model.tr("Overview", "概览"), topTab == 0, { topTab = 0 }, leadingIcon = OreGlyph.Home)
                OreTab(model.tr("Guidelines", "设计规范"), topTab == 1, { topTab = 1 }, leadingIcon = OreGlyph.Document)
                OreTab(model.tr("Code", "代码示例"), topTab == 2, { topTab = 2 }, leadingIcon = OreGlyph.Gear)
                OreTab(model.tr("Disabled", "禁用项"), false, {}, enabled = false)
            }
            OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        when (topTab) {
                            0 -> model.tr("Overview panel", "概览面板")
                            1 -> model.tr("Guidelines panel", "设计规范面板")
                            else -> model.tr("Code example panel", "代码示例面板")
                        },
                        style = OreTheme.typography.label,
                    )
                    OreText(
                        when (topTab) {
                            0 ->
                                model.tr(
                                    "Use underline tabs to switch sibling views within the same workspace without changing pages.",
                                    "下划线标签用于在同一工作区内切换平级视图，保持轻盈扁平的导航层级。",
                                )
                            1 ->
                                model.tr(
                                    "Keep tab labels concise (1–2 words) and reserve icons for primary workspace sections.",
                                    "标签文案宜简短清晰；旧版 3D 凸起样式 OreTabStyle.Solid 已清理。",
                                )
                            else ->
                                model.tr(
                                    "OreTabRow { OreTab(label, selected, onClick, leadingIcon = ...) }",
                                    "OreTabRow { OreTab(label, selected, onClick, leadingIcon = ...) }",
                                )
                        },
                        style = if (topTab == 2) OreTheme.typography.mono else OreTheme.typography.body,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Sidebar navigation tabs (OreTabStyle.Sidebar)", "侧栏扁平标签（OreTabStyle.Sidebar）"),
            description =
                model.tr(
                    "Vertical navigation list with flush leading accent bar paired beside a live detail pane.",
                    "带左侧贴边强调条的纵向扁平导航，右侧实时联动内容区。",
                ),
        ) {
            val sideItems =
                listOf(
                    Triple(
                        model.tr("General", "常规设置"),
                        OreGlyph.Gear,
                        model.tr(
                            "Language, UI density, and color scheme preferences.",
                            "语言、界面密度与主题配色等全局基础配置。",
                        ),
                    ),
                    Triple(
                        model.tr("Keybindings", "键位绑定"),
                        OreGlyph.Sliders,
                        model.tr(
                            "Custom shortcuts for terminal search, crafting, and quick transfer.",
                            "自定义终端搜索、自动合成与快捷搬运快捷键。",
                        ),
                    ),
                    Triple(
                        model.tr("Performance", "性能与缓存"),
                        OreGlyph.CycleArrows,
                        model.tr(
                            "Retained Skia surface caching and virtualized item atlas limits.",
                            "Skia 保留帧缓存与虚拟化物品图集上限控制。",
                        ),
                    ),
                    Triple(model.tr("Locked", "已锁定"), OreGlyph.Lock, ""),
                )
            Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreSurface(Modifier.width(136.dp).fillMaxHeight(), style = OreSurfaceStyle.Recessed) {
                    Column(Modifier.padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        sideItems.forEachIndexed { idx, (text, glyph, _) ->
                            OreTab(
                                text,
                                selected = sideTab == idx,
                                onClick = { sideTab = idx },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = idx != 3,
                                leadingIcon = glyph,
                                style = OreTabStyle.Sidebar,
                            )
                        }
                    }
                }
                OreSurface(Modifier.weight(1f).fillMaxHeight(), style = OreSurfaceStyle.Flat) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OreText(sideItems[sideTab].first, style = OreTheme.typography.title)
                        OreText(sideItems[sideTab].third, color = colors[OreColors.mutedText])
                    }
                }
            }
        }
    }
}

@Composable
internal fun UiShellPage(model: DemoModel) {
    var banded by remember { mutableStateOf(false) }
    var showHeaderDivider by remember { mutableStateOf(true) }
    var showFooter by remember { mutableStateOf(true) }
    val modes =
        listOf(
            Triple(
                OreGlyph.Home,
                model.tr("Overview", "总览"),
                model.tr(
                    "Flat icon rail highlights with a flush 1.5dp left accent bar matching sidebar tabs.",
                    "扁平图标导航栏采用与文字侧栏一致的 1.5dp 左侧强调条，彻底取代旧版 3D 凸起键帽。",
                ),
            ),
            Triple(
                OreGlyph.Folder,
                model.tr("Storage", "存储"),
                model.tr(
                    "Hover any rail icon to inspect its immediate OreTooltip label.",
                    "悬停任意导航图标可查看即时 OreTooltip 标签。",
                ),
            ),
            Triple(
                OreGlyph.Funnel,
                model.tr("Filters", "过滤"),
                model.tr(
                    "Keyboard focus outlines use OreColors.focus across both Dark and Light themes.",
                    "键盘焦点统一使用 OreColors.focus，在深浅色主题下均清晰可见。",
                ),
            ),
            Triple(
                OreGlyph.Gear,
                model.tr("Settings", "设置"),
                model.tr(
                    "Toggle Integrated vs Banded titlebars, header divider, and footer above.",
                    "上方可实时切换一体化 / 抬升标题栏、标题分割线与底部栏。",
                ),
            ),
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("UI shell & navigation rail", "界面外壳与扁平导航栏"),
            subtitle =
                model.tr(
                    "Embedded workspace frame combining OrePanel, flat OreNavigationRail, and OreToolbar.",
                    "组合 OrePanel、扁平 OreNavigationRail 与 OreToolbar 的完整工作区外壳预览。",
                ),
            apiTag = "OrePanel · OreNavigationRail",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(banded, { banded = it }, label = model.tr("Banded titlebar", "抬升条带标题栏"))
            OreCheckbox(
                showHeaderDivider,
                { showHeaderDivider = it },
                label = model.tr("Header divider", "标题分割线"),
            )
            OreCheckbox(showFooter, { showFooter = it }, label = model.tr("Show footer", "显示底栏"))
        }
        OrePanel(
            title = model.tr("Workspace Shell Preview", "工作区外壳预览"),
            modifier = Modifier.fillMaxWidth().height(184.dp),
            onClose = {},
            titleBarStyle = if (banded) OreTitleBarStyle.Banded else OreTitleBarStyle.Integrated,
            showHeaderDivider = showHeaderDivider,
            contentPadding = PaddingValues(0.dp),
            footer =
                if (showFooter) {
                    {
                        OreText(
                            model.tr("Section: ", "当前分区：") + modes[model.uiShellTab].second,
                            style = OreTheme.typography.caption,
                            color = OreTheme.colors[OreColors.mutedText],
                        )
                        Spacer(Modifier.weight(1f))
                        OreButton(model.tr("Sync", "同步"), {}, style = OreButtonStyle.InlinePrimary)
                    }
                } else null,
        ) {
            Row(Modifier.fillMaxSize()) {
                OreNavigationRail {
                    modes.forEachIndexed { idx, (glyph, title, _) ->
                        OreNavigationRailItem(
                            glyph = glyph,
                            label = title,
                            selected = model.uiShellTab == idx,
                            onClick = { model.uiShellTab = idx },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OreNavigationRailItem(
                        glyph = OreGlyph.Lock,
                        label = model.tr("Locked", "已锁定"),
                        selected = false,
                        onClick = {},
                        enabled = false,
                    )
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    OreToolbar {
                        OreText(modes[model.uiShellTab].second, style = OreTheme.typography.label)
                        Spacer(Modifier.weight(1f))
                        OreIconButton(OreGlyph.Plus, model.tr("New", "新建"), {}, style = OreButtonStyle.InlinePrimary)
                        OreIconButton(
                            OreGlyph.CycleArrows,
                            model.tr("Refresh", "刷新"),
                            {},
                            style = OreButtonStyle.InlineTonal,
                        )
                    }
                    Column(Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OreText(modes[model.uiShellTab].second, style = OreTheme.typography.title)
                        OreText(modes[model.uiShellTab].third, color = OreTheme.colors[OreColors.mutedText])
                    }
                }
            }
        }
    }
}

@Composable
internal fun ModalPage(model: DemoModel) {
    var activeModal by remember { mutableIntStateOf(0) } // 0=none, 1=confirm, 2=destructive, 3=form, 4=scrollable
    var presetName by remember { mutableStateOf("AE2_Main_Terminal") }
    var lastOutcome by remember { mutableStateOf("") }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Modal dialog", "模态对话框"),
            subtitle =
                model.tr(
                    "Blocking Shell-framed overlays with dimmed scrim, Escape dismiss, and right-aligned actions.",
                    "带半透遮罩、Esc 关闭与右对齐操作栏的阻塞式模态对话框。",
                ),
            apiTag = "OreDialog",
        )
        ShowcaseGroup(
            title = model.tr("Dialog archetypes", "典型弹窗场景"),
            description =
                model.tr(
                    "Launch any variant below to test backdrop scrim, focus trapping, and action callbacks.",
                    "点击下方任意按钮体验遮罩、确认反馈、表单校验与长文本滚动弹窗。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Confirm", "确认弹窗"),
                    { activeModal = 1 },
                    Modifier.weight(1f),
                    style = OreButtonStyle.Primary,
                )
                OreButton(
                    model.tr("Destructive", "危险确认"),
                    { activeModal = 2 },
                    Modifier.weight(1f),
                    style = OreButtonStyle.Destructive,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Form input", "表单弹窗"),
                    { activeModal = 3 },
                    Modifier.weight(1f),
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Scrollable log", "滚动长内容"),
                    { activeModal = 4 },
                    Modifier.weight(1f),
                    style = OreButtonStyle.Outlined,
                )
            }
            if (lastOutcome.isNotEmpty()) {
                OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Row(
                        Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreBadge(model.tr("RESULT", "回调结果"), tone = OreTone.Primary)
                        OreText(lastOutcome, style = OreTheme.typography.caption)
                    }
                }
            }
        }
    }
    if (activeModal == 1) {
        OreDialog(
            title = model.tr("Apply changes?", "应用更改？"),
            onDismissRequest = {
                lastOutcome = model.tr("Confirm dialog dismissed", "确认弹窗已取消")
                activeModal = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Cancel", "取消"),
                    {
                        lastOutcome = model.tr("Cancelled", "已取消")
                        activeModal = 0
                    },
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Apply", "应用"),
                    {
                        lastOutcome = model.tr("Applied settings", "已应用设置")
                        activeModal = 0
                    },
                    style = OreButtonStyle.Primary,
                )
            },
        ) {
            OreText(model.tr("Your updated settings will take effect immediately.", "更新后的配置将立即生效。"))
        }
    }
    if (activeModal == 2) {
        OreDialog(
            title = model.tr("Delete preset?", "删除预设？"),
            onDismissRequest = {
                lastOutcome = model.tr("Delete cancelled", "已取消删除")
                activeModal = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Cancel", "取消"),
                    {
                        lastOutcome = model.tr("Delete cancelled", "已取消删除")
                        activeModal = 0
                    },
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Delete", "删除"),
                    {
                        lastOutcome = model.tr("Preset deleted", "已删除预设")
                        activeModal = 0
                    },
                    style = OreButtonStyle.Destructive,
                )
            },
        ) {
            OreCallout(model.tr("This action cannot be undone.", "此操作不可撤销。"), tone = OreTone.Danger)
        }
    }
    if (activeModal == 3) {
        OreDialog(
            title = model.tr("Export color pack", "导出配色包"),
            onDismissRequest = {
                lastOutcome = model.tr("Export dismissed", "已取消导出")
                activeModal = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Cancel", "取消"),
                    {
                        lastOutcome = model.tr("Export cancelled", "已取消导出")
                        activeModal = 0
                    },
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Export", "导出"),
                    {
                        lastOutcome = model.tr("Exported \"$presetName\"", "已导出 “$presetName”")
                        activeModal = 0
                    },
                    enabled = presetName.isNotBlank(),
                    style = OreButtonStyle.Primary,
                )
            },
        ) {
            OreTextField(
                presetName,
                { presetName = it },
                Modifier.fillMaxWidth(),
                label = model.tr("Pack name", "资源包名称"),
                supportingText = if (presetName.isBlank()) model.tr("Name is required", "名称不能为空") else null,
                isError = presetName.isBlank(),
            )
        }
    }
    if (activeModal == 4) {
        val logScroll = rememberScrollState()
        OreDialog(
            title = model.tr("Crafting execution log", "合成执行日志"),
            onDismissRequest = {
                lastOutcome = model.tr("Log dialog closed", "已关闭日志弹窗")
                activeModal = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Done", "完成"),
                    {
                        lastOutcome = model.tr("Log reviewed", "已查阅日志")
                        activeModal = 0
                    },
                    style = OreButtonStyle.Primary,
                )
            },
        ) {
            OreSurface(Modifier.fillMaxWidth().height(92.dp), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize().padding(4.dp)) {
                    Column(
                        Modifier.fillMaxSize()
                            .padding(end = OreTheme.metrics.scrollbarWidth + 3.dp)
                            .verticalScroll(logScroll),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        repeat(14) { idx ->
                            OreText(
                                "[00:${(idx * 4).toString().padStart(2, '0')}] " +
                                    model.tr("Step ${idx + 1}: verified pattern batch", "步骤 ${idx + 1}：已校验样板批次"),
                                style = OreTheme.typography.mono,
                                color = OreTheme.colors[OreColors.mutedText],
                            )
                        }
                    }
                    OreScrollbar(logScroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
internal fun PlaceholderPage(
    planned: PlannedComponent,
    onBackToOverview: () -> Unit,
    model: DemoModel,
) {
    val zh = model.locale == "zh_cn"
    val colors = OreTheme.colors
    val entryIcon =
        remember(planned) {
            showcaseCatalog.firstOrNull { it.planned == planned }?.icon ?: OreGlyph.Bookmark
        }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShowcasePageHeader(
            title = if (zh) planned.titleZh else planned.titleEn,
            subtitle = if (zh) planned.summaryZh else planned.summaryEn,
            apiTag = model.tr("PLANNED", "规划占位"),
            trailing = {
                OreBadge(if (zh) planned.categoryZh else planned.categoryEn, tone = OreTone.Accent)
                OreButton(
                    model.tr("Overview", "返回总览"),
                    onBackToOverview,
                    style = OreButtonStyle.InlineTonal,
                    leadingIcon = OreGlyph.ArrowLeft,
                )
            },
        )
        OreSurface(Modifier.fillMaxWidth().height(104.dp), style = OreSurfaceStyle.Recessed) {
            Column(
                Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OreIcon(
                    entryIcon,
                    Modifier.size(16.dp),
                    color = colors[OreColors.disabledText],
                    shadowColor = Color.Transparent,
                )
                OreText(
                    model.tr(
                        "Carbon Core placeholder slot — awaiting implementation decision",
                        "Carbon 占位槽位 — 等待确认是否补充实现",
                    ),
                    style = OreTheme.typography.label,
                    color = colors[OreColors.mutedText],
                )
            }
        }
        OreCallout(if (zh) planned.orePlanZh else planned.orePlanEn, tone = OreTone.Neutral)
    }
}
