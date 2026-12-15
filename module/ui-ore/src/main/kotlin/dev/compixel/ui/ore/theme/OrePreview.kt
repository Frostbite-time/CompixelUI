@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.button.OreMenuButton
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreCallout
import dev.compixel.ui.ore.display.OreCodeSnippet
import dev.compixel.ui.ore.display.OreCodeSnippetStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreInlineLoading
import dev.compixel.ui.ore.display.OreLoadingStatus
import dev.compixel.ui.ore.display.OreProgressBar
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.inventory.OreSlotAmountSize
import dev.compixel.ui.ore.inventory.OreSlotGroup
import dev.compixel.ui.ore.inventory.OreSlotStyle
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OrePanel
import dev.compixel.ui.ore.layout.OreSection
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OreNavigationRail
import dev.compixel.ui.ore.navigation.OreNavigationRailItem
import dev.compixel.ui.ore.navigation.OreNavigationRailStyle
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.navigation.OreTreeNode
import dev.compixel.ui.ore.navigation.OreTreeView
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.overlay.OreToggletip
import dev.compixel.ui.ore.scroll.OreHorizontalScrollTrack
import dev.compixel.ui.ore.scroll.OreScrollTrack
import dev.compixel.ui.ore.scroll.OreScrollbarStyle
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreChip
import dev.compixel.ui.ore.selection.OreChipGroup
import dev.compixel.ui.ore.selection.OreRadioButton
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlinx.coroutines.launch

private const val PREVIEW_PAGE_COUNT = 4

/**
 * Multi-page swipeable card preview shown in the color editor for Ore. Covers every semantic color group across four
 * compact cards without needing vertical scrolling or translatable prose; switch cards by dragging horizontally,
 * scrolling the wheel, clicking `<`/`>`, or tapping the page indicator dots.
 */
@Composable
internal fun OrePreview() {
    val pagerState = rememberPagerState(pageCount = { PREVIEW_PAGE_COUNT })
    OrePreviewPager("Ore", pagerState) { page ->
        when (page) {
            0 -> CoreControlsPreviewCard()
            1 -> StatusFeedbackPreviewCard()
            2 -> SlotsAndListsPreviewCard()
            else -> SurfacesAndOverlaysPreviewCard()
        }
    }
}

/**
 * Swipeable color-editor previews for a design's own components. Use a small positive page count; keep values that must
 * survive paging outside [content]. The default panel measures 236 by 234 dp.
 */
@Composable
fun OrePreviewPager(
    title: String,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    content: @Composable (page: Int) -> Unit,
) {
    val pageCount = pagerState.pageCount
    require(pageCount > 0) { "A preview needs at least one card" }
    val scope = rememberCoroutineScope()
    val colors = OreTheme.colors
    val soundPlayer = LocalSoundPlayer.current
    val tabSound = OreTheme.sounds[OreSounds.tab]

    fun goToPage(index: Int, playSound: Boolean = true) {
        val target = index.coerceIn(0, pageCount - 1)
        if (target == pagerState.targetPage) return
        if (playSound) soundPlayer.play(tabSound)
        scope.launch { pagerState.animateScrollToPage(target) }
    }

    OrePanel(
        title = title,
        modifier =
            modifier.width(236.dp).height(234.dp).onPointerEvent(PointerEventType.Scroll) { event ->
                if (event.changes.any { it.isConsumed }) return@onPointerEvent
                val delta = event.changes.firstOrNull()?.scrollDelta ?: return@onPointerEvent
                val axis = if (kotlin.math.abs(delta.x) > kotlin.math.abs(delta.y)) delta.x else delta.y
                if (axis == 0f) return@onPointerEvent
                val step = if (axis > 0f) 1 else -1
                val next = (pagerState.targetPage + step).coerceIn(0, pageCount - 1)
                if (next != pagerState.targetPage) {
                    event.changes.forEach { it.consume() }
                    goToPage(next, playSound = false)
                }
            },
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp),
        actions = {
            OreText(
                "${pagerState.currentPage + 1} / $pageCount",
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
        },
        footer = {
            OreIconButton(
                contentDescription = "<",
                onClick = { goToPage(pagerState.targetPage - 1) },
                enabled = pagerState.currentPage > 0,
                style = OreButtonStyle.InlineTonal,
                sound = tabSound,
            ) {
                OreIcon(OreGlyph.ChevronLeft)
            }
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pageCount) { index ->
                    val active = pagerState.currentPage == index
                    val pillWidth by animateDpAsState(if (active) 14.dp else 5.dp, label = "OrePreviewDotWidth")
                    Box(
                        Modifier.height(10.dp)
                            .width(pillWidth + 4.dp)
                            .semantics { contentDescription = "${index + 1} / $pageCount" }
                            .orePointerCursor()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                            ) {
                                goToPage(index)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.width(pillWidth)
                                .height(4.dp)
                                .background(if (active) colors[OreColors.indicator] else colors[OreColors.border])
                        )
                    }
                }
            }
            OreIconButton(
                contentDescription = ">",
                onClick = { goToPage(pagerState.targetPage + 1) },
                enabled = pagerState.currentPage < pageCount - 1,
                style = OreButtonStyle.InlineTonal,
                sound = tabSound,
            ) {
                OreIcon(OreGlyph.ChevronRight)
            }
        },
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            pageSpacing = 8.dp,
            beyondViewportPageCount = 1,
        ) { page ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                content(page)
            }
        }
    }
}

/** Card 1: Segmented bar, raised/flat/inline/disabled buttons, toggles, slider, inputs, and link/text hierarchy. */
@Composable
private fun CoreControlsPreviewCard() {
    val colors = OreTheme.colors
    var segment by remember { mutableIntStateOf(0) }
    var checked by remember { mutableStateOf(true) }
    var value by remember { mutableFloatStateOf(.6f) }
    var text by remember { mutableStateOf("Aa 123") }
    var number by remember { mutableIntStateOf(64) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OreSegmentedButton(listOf("I", "II", "III"), segment, { segment = it }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            OreButton("Aa", {}, style = OreButtonStyle.Primary)
            OreButton("Aa", {}, style = OreButtonStyle.Warning)
            OreButton("Aa", {}, style = OreButtonStyle.Secondary)
            OreButton("Aa", {}, style = OreButtonStyle.Danger)
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            OreButton("Aa", {}, style = OreButtonStyle.Outlined, selected = true)
            OreButton("Aa", {}, style = OreButtonStyle.Ghost, selected = true)
            OreButton("+", {}, style = OreButtonStyle.InlinePrimary)
            OreIconButton("Aa", {}, style = OreButtonStyle.InlineTonal) { OreIcon(OreGlyph.Gear) }
            Spacer(Modifier.weight(1f))
            OreButton("Aa", {}, enabled = false, style = OreButtonStyle.Secondary)
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            OreSwitch(checked, { checked = it })
            OreSwitch(!checked, { checked = !it })
            OreCheckbox(checked, { checked = it })
            OreCheckbox(!checked, { checked = !it })
            OreRadioButton(checked, { checked = true })
            OreRadioButton(!checked, { checked = false })
        }
        OreSlider(value, { value = it }, Modifier.fillMaxWidth())
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OreTextField(text, { text = it }, Modifier.weight(1f))
            OreIntField(number, { number = it }, Modifier.width(74.dp), range = 0..999)
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OreText("Aa", style = OreTheme.typography.label)
            OreText("Aa", style = OreTheme.typography.label, color = colors[OreColors.mutedText])
            OreText("Aa", style = OreTheme.typography.label, color = colors[OreColors.disabledText])
            Spacer(Modifier.weight(1f))
            OreLink("Aa →", onClick = {})
        }
    }
}

/** Card 2: All 6 semantic tones across callouts, badges, progress bars, inline code, and loading states. */
@Composable
private fun StatusFeedbackPreviewCard() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OreCallout("N", Modifier.weight(1f), tone = OreTone.Neutral)
            OreCallout("P", Modifier.weight(1f), tone = OreTone.Primary)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OreCallout("i", Modifier.weight(1f), tone = OreTone.Info)
            OreCallout("OK", Modifier.weight(1f), tone = OreTone.Success)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OreCallout("!", Modifier.weight(1f), tone = OreTone.Warning)
            OreCallout("×", Modifier.weight(1f), tone = OreTone.Danger)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreBadge("N", tone = OreTone.Neutral)
            OreBadge("P", tone = OreTone.Primary)
            OreBadge("i", tone = OreTone.Info)
            OreBadge("OK", tone = OreTone.Success)
            OreBadge("!", tone = OreTone.Warning)
            OreBadge("×", tone = OreTone.Danger)
            Spacer(Modifier.weight(1f))
            OreCodeSnippet("ore.ui", style = OreCodeSnippetStyle.Inline)
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OreProgressBar(0.72f, tone = OreTone.Primary)
            OreProgressBar(0.48f, tone = OreTone.Success)
            OreProgressBar(0.86f, tone = OreTone.Warning)
        }
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreInlineLoading(OreLoadingStatus.Active, "…")
                OreInlineLoading(OreLoadingStatus.Finished, "OK")
                OreInlineLoading(OreLoadingStatus.Error, "×")
            }
        }
    }
}

/** Card 3: Tabs, 2x5 inventory slot grid (normal/hover/marked/amounts), chips, zebra list rows, and scroll tracks. */
@Composable
private fun SlotsAndListsPreviewCard() {
    val colors = OreTheme.colors
    var activeTab by remember { mutableIntStateOf(0) }
    var railIndex by remember { mutableIntStateOf(0) }
    var selectedRow by remember { mutableIntStateOf(0) }
    var chipA by remember { mutableStateOf(true) }
    var chipB by remember { mutableStateOf(false) }
    var scrollPos by remember { mutableIntStateOf(32) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        OreTabRow {
            listOf("I", "II", "III").forEachIndexed { idx, label ->
                OreTab(label, activeTab == idx, { activeTab = idx }, Modifier.weight(1f))
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OreSlotGroup {
                Column {
                    Row {
                        OreSlot {}
                        OreSlot(amount = "64") {}
                        OreSlot(highlighted = true) {}
                        OreSlot(marked = true, amount = "1.2K", amountSize = OreSlotAmountSize.Compact) {}
                        OreSlot(marked = true, highlighted = true) {}
                    }
                    Row {
                        OreSlot(marked = true) {}
                        OreSlot {}
                        OreSlot(amount = "8") {}
                        OreSlot {}
                        OreSlot(marked = true) {}
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OreChipGroup {
                    OreChip("A", chipA, { chipA = !chipA })
                    OreChip("B", chipB, { chipB = !chipB })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OreSlot(style = OreSlotStyle.Recessed) { OreIcon(OreGlyph.Funnel, Modifier.size(10.dp)) }
                    OreSlot(marked = true, style = OreSlotStyle.Recessed) {
                        OreIcon(OreGlyph.Star, Modifier.size(10.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(64.dp)) {
            OreNavigationRail(OreNavigationRailStyle.Docked, width = 24.dp) {
                listOf(OreGlyph.Folder, OreGlyph.Star).forEachIndexed { index, glyph ->
                    OreNavigationRailItem(
                        icon = { OreIcon(glyph) },
                        label = if (index == 0) "I" else "II",
                        selected = railIndex == index,
                        onClick = { railIndex = index },
                    )
                }
            }
            Spacer(Modifier.width(3.dp))
            OreSurface(Modifier.weight(1f).fillMaxHeight(), style = OreSurfaceStyle.Recessed) {
                Row(Modifier.fillMaxSize().padding(2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        val labels =
                            if (railIndex == 0) listOf("Aa · 01", "Aa · 02", "Aa · 03")
                            else listOf("★ 01", "★ 02", "★ 03")
                        labels.forEachIndexed { idx, label ->
                            OreListItem(
                                selected = selectedRow == idx,
                                onClick = { selectedRow = idx },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = true,
                                minimumHeight = 19.dp,
                                striped = idx % 2 == 1,
                            ) {
                                OreText(
                                    label,
                                    Modifier.weight(1f),
                                    style = OreTheme.typography.label,
                                    color = if (idx == 2) colors[OreColors.mutedText] else colors[OreColors.text],
                                )
                                if (idx == 0) {
                                    OreIconButton("+", {}, style = OreButtonStyle.InlinePrimary) {
                                        OreIcon(OreGlyph.Plus)
                                    }
                                } else {
                                    OreIconButton("Aa", {}, style = OreButtonStyle.InlineTonal) {
                                        OreIcon(OreGlyph.Gear)
                                    }
                                }
                            }
                        }
                    }
                    OreScrollTrack(
                        position = scrollPos,
                        maximum = 100,
                        visibleFraction = 0.42f,
                        onPositionChange = { scrollPos = it },
                        modifier = Modifier.fillMaxHeight(),
                        style = OreScrollbarStyle.Minimal,
                    )
                    OreScrollTrack(
                        position = scrollPos,
                        maximum = 100,
                        visibleFraction = 0.42f,
                        onPositionChange = { scrollPos = it },
                        modifier = Modifier.fillMaxHeight(),
                        style = OreScrollbarStyle.Classic,
                    )
                }
            }
        }
        OreHorizontalScrollTrack(
            position = scrollPos,
            maximum = 100,
            visibleFraction = 0.42f,
            onPositionChange = { scrollPos = it },
            modifier = Modifier.fillMaxWidth(),
            style = OreScrollbarStyle.Minimal,
        )
    }
}

/** Card 4: Translucent backdrop/scrim swatches, surface tiers, card, collapsible section, tree, and popup triggers. */
@Composable
private fun SurfacesAndOverlaysPreviewCard() {
    val colors = OreTheme.colors
    var cardSelected by remember { mutableStateOf(true) }
    var sectionExpanded by remember { mutableStateOf(true) }
    var treeSelected by remember { mutableStateOf("child-1") }
    var treeExpanded by remember { mutableStateOf(setOf("root")) }
    val treeNodes = remember {
        listOf(
            OreTreeNode(
                id = "root",
                label = "I",
                children =
                    listOf(
                        OreTreeNode("child-1", "I.1"),
                        OreTreeNode("child-2", "I.2"),
                    ),
            )
        )
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // Live backdrop & scrim alpha swatches beside Recessed and Raised surface tiers.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OverlayTintSwatch(colors[OreColors.backdrop], "BG", Modifier.weight(1f).height(24.dp))
            OverlayTintSwatch(colors[OreColors.scrim], "SC", Modifier.weight(1f).height(24.dp))
            OreSurface(Modifier.weight(1f).height(24.dp), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OreText("W", style = OreTheme.typography.caption, color = colors[OreColors.mutedText])
                }
            }
            OreSurface(Modifier.weight(1f).height(24.dp), style = OreSurfaceStyle.Raised) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OreText("R", style = OreTheme.typography.caption)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OreCard(
                modifier = Modifier.weight(1f),
                selected = cardSelected,
                onClick = { cardSelected = !cardSelected },
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText("Aa", style = OreTheme.typography.label)
                    OreBadge("OK", tone = OreTone.Primary)
                }
            }
            Box(Modifier.weight(1f)) {
                OreSection(
                    title = "Aa",
                    expanded = sectionExpanded,
                    onExpandedChange = { sectionExpanded = it },
                    showDivider = true,
                ) {
                    OreText("123", style = OreTheme.typography.caption, color = colors[OreColors.mutedText])
                }
            }
        }
        OreDivider()
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Top,
        ) {
            OreTreeView(
                nodes = treeNodes,
                selectedId = treeSelected,
                onSelectionChange = { treeSelected = it },
                expandedIds = treeExpanded,
                onExpandedChange = { id, expanded ->
                    treeExpanded = if (expanded) treeExpanded + id else treeExpanded - id
                },
                modifier = Modifier.weight(1.3f).height(68.dp),
            )
            Column(Modifier.weight(0.95f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                OreMenuButton(
                    text = "Aa",
                    items =
                        listOf(
                            OreMenuItem("1", "Aa · 01", checked = true) {},
                            OreMenuItem("2", "Aa · 02") {},
                            OreMenuItem("3", "×", danger = true, dividerBefore = true) {},
                        ),
                    modifier = Modifier.fillMaxWidth(),
                    style = OreButtonStyle.Secondary,
                )
                OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Outlined) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText("Aa", style = OreTheme.typography.caption, color = colors[OreColors.mutedText])
                        OreToggletip("Aa 123")
                    }
                }
            }
        }
    }
}

/** Shows a translucent overlay role (backdrop / scrim) over a crisp checkerboard so alpha edits read immediately. */
@Composable
private fun OverlayTintSwatch(tint: Color, label: String, modifier: Modifier) {
    val edge = OreTheme.colors[OreColors.border]
    val labelColor =
        if (tint.alpha > 0.30f && tint.luminance() < 0.25f) Color.White else OreTheme.colors[OreColors.text]
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cell = 4.dp.toPx().coerceAtLeast(1f)
            val cols = (size.width / cell).toInt() + 1
            val rows = (size.height / cell).toInt() + 1
            for (y in 0 until rows) {
                for (x in 0 until cols) {
                    val left = x * cell
                    val top = y * cell
                    val w = minOf(cell, size.width - left)
                    val h = minOf(cell, size.height - top)
                    if (w > 0f && h > 0f) {
                        drawRect(
                            if ((x + y) % 2 == 0) CHECKER_LIGHT else CHECKER_DARK,
                            Offset(left, top),
                            Size(w, h),
                        )
                    }
                }
            }
            drawRect(tint)
            drawRect(edge, style = Stroke(1.dp.toPx()))
        }
        OreText(label, style = OreTheme.typography.caption, color = labelColor)
    }
}

private val CHECKER_LIGHT = Color(0xFFD0D0D0)
private val CHECKER_DARK = Color(0xFF8A8A8A)
