package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.demoBounds
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OrePixelArt
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreCardStyle
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.resources.VectorIcon

internal val DemoNetworkArt =
    OrePixelArt(
        "................",
        "......####......",
        "......####......",
        "......####......",
        "......####......",
        ".......##.......",
        ".......##.......",
        ".......##.......",
        "..############..",
        "..############..",
        "..##........##..",
        ".####......####.",
        ".####......####.",
        ".####......####.",
        ".####......####.",
        "................",
    )

/** Official Pixelarticons (MIT) 24×24 GitHub Octocat outline mark for the showcase footer. */
internal val DemoGitHubIcon: VectorIcon =
    VectorIcon.parseSvg(
        "compixel:demo/github.svg",
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="24" height="24" shape-rendering="crispEdges"><path fill="currentColor" d="M5 2h4v2H7v2H5V2Zm0 10H3V6h2v6Zm2 2H5v-2h2v2Zm2 2v-2H7v2H3v-2H1v2h2v2h4v4h2v-4h2v-2H9Zm0 0v2H7v-2h2Zm6-12v2H9V4h6Zm4 2h-2V4h-2V2h4v4Zm0 6V6h2v6h-2Zm-2 2v-2h2v2h-2Zm-2 2v-2h2v2h-2Zm0 2h-2v-2h2v2Zm0 0h2v4h-2v-4Z"/></svg>"""
            .toByteArray(),
    )

private class GlyphFamily(val english: String, val chinese: String, val glyphs: List<OreGlyph>)

private val glyphFamilies =
    listOf(
        GlyphFamily(
            "Navigation",
            "导航",
            listOf(
                OreGlyph.ArrowUp,
                OreGlyph.ArrowRight,
                OreGlyph.ArrowDown,
                OreGlyph.ArrowLeft,
                OreGlyph.ChevronUp,
                OreGlyph.ChevronRight,
                OreGlyph.ChevronDown,
                OreGlyph.ChevronLeft,
                OreGlyph.Bars,
                OreGlyph.EllipsisHorizontal,
                OreGlyph.EllipsisVertical,
                OreGlyph.Home,
            ),
        ),
        GlyphFamily(
            "Actions",
            "操作",
            listOf(
                OreGlyph.Plus,
                OreGlyph.Minus,
                OreGlyph.Cross,
                OreGlyph.Checkmark,
                OreGlyph.MagnifyingGlass,
                OreGlyph.Pencil,
                OreGlyph.Trash,
                OreGlyph.Copy,
                OreGlyph.Undo,
                OreGlyph.Redo,
                OreGlyph.CycleArrows,
            ),
        ),
        GlyphFamily(
            "Controls",
            "控制与窗口",
            listOf(
                OreGlyph.Gear,
                OreGlyph.Sliders,
                OreGlyph.Funnel,
                OreGlyph.Sort,
                OreGlyph.Play,
                OreGlyph.Pause,
                OreGlyph.Stop,
                OreGlyph.Maximize,
                OreGlyph.Minimize,
            ),
        ),
        GlyphFamily(
            "Status",
            "状态与反馈",
            listOf(
                OreGlyph.CheckmarkCircle,
                OreGlyph.InformationCircle,
                OreGlyph.ExclamationCircle,
                OreGlyph.ExclamationTriangle,
                OreGlyph.Help,
            ),
        ),
        GlyphFamily(
            "Toggle & Security",
            "开关与标记",
            listOf(
                OreGlyph.Lock,
                OreGlyph.Unlock,
                OreGlyph.Eye,
                OreGlyph.EyeOff,
                OreGlyph.Pin,
                OreGlyph.Bookmark,
                OreGlyph.Star,
            ),
        ),
        GlyphFamily(
            "File & Data",
            "文件与数据",
            listOf(
                OreGlyph.Folder,
                OreGlyph.Document,
                OreGlyph.Save,
                OreGlyph.Download,
                OreGlyph.Upload,
                OreGlyph.Link,
            ),
        ),
    )

/** Dedicated icon showcase: 50 built-in 16px SVG glyphs, live search & size/tint inspector, plus custom OrePixelArt. */
@Composable
internal fun IconsPage(model: DemoModel) {
    val colors = OreTheme.colors
    val iconShadow: Color? = if (model.iconShowShadow) null else Color.Transparent
    val scroll = rememberScrollState()
    val filteredFamilies =
        remember(model.iconFilter) {
            val q = model.iconFilter.trim()
            if (q.isEmpty()) glyphFamilies
            else
                glyphFamilies.mapNotNull { family ->
                    val hits =
                        family.glyphs.filter {
                            it.name.contains(q, ignoreCase = true) || it.iconId.contains(q, ignoreCase = true)
                        }
                    if (hits.isEmpty()) null else GlyphFamily(family.english, family.chinese, hits)
                }
        }
    val totalShown = filteredFamilies.sumOf { it.glyphs.size }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShowcasePageHeader(
            title = model.tr("Icons", "图标库"),
            subtitle =
                model.tr(
                    "Built-in OreGlyph vectors rendered via OreIcon, plus custom OrePixelArt bitmaps.",
                    "内置 OreGlyph 矢量图标（OreIcon 渲染）与自定义 OrePixelArt 像素画。",
                ),
            apiTag = "OreIcon",
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(
                        model.tr("Shadow", "图标阴影"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSwitch(
                        model.iconShowShadow,
                        { model.iconShowShadow = it },
                        Modifier.demoBounds(model, "icons-shadow"),
                    )
                }
            },
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreTextField(
                value = model.iconFilter,
                onValueChange = { model.iconFilter = it },
                modifier = Modifier.weight(1f).demoBounds(model, "icons-search"),
                placeholder = model.tr("Filter glyphs by name or ID…", "按名称或 ID 搜索图标…"),
                leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
            )
            OreBadge("$totalShown / ${OreGlyph.entries.size}", tone = OreTone.Neutral)
        }
        // Live inspector for the selected glyph: sizes, semantic tints, and shadow comparison.
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
            Row(
                Modifier.fillMaxWidth().padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    OreText("OreGlyph.${model.selectedGlyph.name}", style = OreTheme.typography.label)
                    OreText(
                        model.selectedGlyph.iconId,
                        style = OreTheme.typography.mono,
                        color = colors[OreColors.mutedText],
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (dpSize in listOf(8, 12, 16, 20)) {
                        OreIcon(model.selectedGlyph, Modifier.size(dpSize.dp), shadowColor = iconShadow)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreIcon(
                        model.selectedGlyph,
                        Modifier.size(14.dp),
                        colors[OreColors.primary],
                        shadowColor = iconShadow,
                    )
                    OreIcon(
                        model.selectedGlyph,
                        Modifier.size(14.dp),
                        colors[OreColors.warning],
                        shadowColor = iconShadow,
                    )
                    OreIcon(
                        model.selectedGlyph,
                        Modifier.size(14.dp),
                        colors[OreColors.danger],
                        shadowColor = iconShadow,
                    )
                    OreIcon(
                        model.selectedGlyph,
                        Modifier.size(14.dp),
                        colors[OreColors.mutedText],
                        shadowColor = iconShadow,
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxSize().padding(end = OreTheme.metrics.scrollbarWidth + 4.dp).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (filteredFamilies.isEmpty()) {
                    OreSurface(Modifier.fillMaxWidth().height(64.dp), style = OreSurfaceStyle.Recessed) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            OreText(
                                model.tr("No glyphs match \"${model.iconFilter}\"", "没有匹配 “${model.iconFilter}” 的图标"),
                                color = colors[OreColors.mutedText],
                            )
                        }
                    }
                } else {
                    for (family in filteredFamilies) {
                        OreText(
                            model.tr(family.english, family.chinese) + " (${family.glyphs.size})",
                            style = OreTheme.typography.label,
                            color = colors[OreColors.mutedText],
                        )
                        GlyphSamples(model, family.glyphs, model.selectedGlyph, iconShadow) {
                            model.selectedGlyph = it
                        }
                    }
                }
                OreDivider()
                ShowcaseGroup(
                    title = model.tr("Custom pixel art (OrePixelArt)", "自定义像素画（OrePixelArt）"),
                    description =
                        model.tr(
                            "Inline consumer-defined pixel grids rendered sharply at any dp size.",
                            "模组自定义像素点阵图标，支持任意 dp 尺寸无损锐利缩放。",
                        ),
                ) {
                    OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                        Row(
                            Modifier.padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OreIcon(DemoNetworkArt, Modifier.size(10.dp), shadowColor = iconShadow)
                            OreIcon(DemoNetworkArt, Modifier.size(14.dp), shadowColor = iconShadow)
                            OreIcon(DemoNetworkArt, Modifier.size(20.dp), shadowColor = iconShadow)
                            OreIcon(
                                DemoNetworkArt,
                                Modifier.size(16.dp),
                                colors[OreColors.primary],
                                shadowColor = iconShadow,
                            )
                            Column {
                                OreText("DemoNetworkArt", style = OreTheme.typography.label)
                                OreText(
                                    model.tr("16×16 ASCII grid · crisp pixel snapping", "16×16 字符点阵 · 像素对齐"),
                                    style = OreTheme.typography.caption,
                                    color = colors[OreColors.mutedText],
                                )
                            }
                        }
                    }
                }
            }
            OreScrollbar(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        }
    }
}

@Composable
private fun GlyphSamples(
    model: DemoModel,
    glyphs: List<OreGlyph>,
    selected: OreGlyph,
    shadowColor: Color?,
    onSelect: (OreGlyph) -> Unit,
) {
    val colors = OreTheme.colors
    glyphs.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (glyph in row) {
                val isSelected = glyph == selected
                val targetModifier =
                    if (glyph == OreGlyph.MagnifyingGlass) Modifier.demoBounds(model, "icon-search") else Modifier
                OreCard(
                    modifier = Modifier.weight(1f).then(targetModifier),
                    style = if (isSelected) OreCardStyle.Outlined else OreCardStyle.Filled,
                    selected = isSelected,
                    onClick = { onSelect(glyph) },
                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreIcon(
                            glyph,
                            Modifier.size(12.dp),
                            color = if (isSelected) colors[OreColors.indicator] else colors[OreColors.text],
                            shadowColor = shadowColor,
                        )
                        Column(Modifier.weight(1f)) {
                            OreText(
                                glyph.name,
                                style = OreTheme.typography.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            OreText(
                                glyph.iconId,
                                style = OreTheme.typography.caption,
                                color = colors[OreColors.mutedText],
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
