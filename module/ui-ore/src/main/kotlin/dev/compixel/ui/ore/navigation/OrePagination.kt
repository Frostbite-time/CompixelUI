package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.UiCursors
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreWellFrame
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import java.util.TreeSet
import kotlin.math.roundToInt

/**
 * Unified OreUI pagination bar displaying optional page-size selection, item range summary (`1–20 of 128`), a recessed
 * direct-entry page jump field paired with a ghost page-picker menu button, and previous/next step buttons. [page] is
 * 1-based and clamped safely into `1..totalPages`.
 */
@Composable
fun OrePagination(
    page: Int,
    totalItems: Int,
    pageSize: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pageSizeOptions: List<Int> = emptyList(),
    onPageSizeChange: ((Int) -> Unit)? = null,
    enabled: Boolean = true,
    itemsRangeLabel: (start: Int, end: Int, total: Int) -> String = { start, end, total -> "$start-$end of $total" },
    emptyLabel: String = "0 items",
    pageSizeLabel: String = "Per page",
    pageLabel: (page: Int, totalPages: Int) -> String = { current, total -> "$current / $total" },
    previousDescription: String = "Previous page",
    nextDescription: String = "Next page",
    sound: SoundSpec = OreTheme.sounds[OreSounds.tab],
    pageMenuDescription: String = "Select page",
    menuSound: SoundSpec = OreTheme.sounds[OreSounds.menu],
) {
    require(pageSize > 0) { "pageSize must be positive: $pageSize" }
    require(totalItems >= 0) { "totalItems must be non-negative: $totalItems" }

    val totalPages = if (totalItems == 0) 1 else (totalItems + pageSize - 1) / pageSize
    val currentPage = page.coerceIn(1, totalPages)
    val rangeText =
        if (totalItems == 0) emptyLabel
        else {
            val start = (currentPage - 1) * pageSize + 1
            val end = minOf(totalItems, currentPage * pageSize)
            itemsRangeLabel(start, end, totalItems)
        }
    val colors = OreTheme.colors

    OreSurface(modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Row(
                Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (pageSizeOptions.isNotEmpty() && onPageSizeChange != null) {
                    OreText(pageSizeLabel, style = OreTheme.typography.caption, color = colors[OreColors.mutedText])
                    OreSelect(
                        options = pageSizeOptions,
                        selected = pageSize.takeIf { it in pageSizeOptions } ?: pageSizeOptions.first(),
                        onSelectionChange = { nextSize ->
                            if (nextSize != pageSize) onPageSizeChange(nextSize)
                        },
                        modifier = Modifier.width(54.dp),
                        enabled = enabled,
                        sound = menuSound,
                    )
                }
                OreText(rangeText, style = OreTheme.typography.mono, color = colors[OreColors.mutedText])
            }

            Row(
                Modifier.align(Alignment.CenterVertically),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (totalPages > 1) {
                    OrePageJumpCombo(
                        currentPage = currentPage,
                        totalPages = totalPages,
                        enabled = enabled,
                        pageLabel = pageLabel,
                        menuDescription = pageMenuDescription,
                        sound = sound,
                        menuSound = menuSound,
                        onPageChange = onPageChange,
                    )
                } else {
                    OreText(
                        pageLabel(1, 1),
                        Modifier.padding(horizontal = 4.dp),
                        style = OreTheme.typography.mono,
                        color = colors[OreColors.mutedText],
                    )
                }
                OreIconButton(
                    contentDescription = previousDescription,
                    onClick = { if (currentPage > 1) onPageChange(currentPage - 1) },
                    enabled = enabled && currentPage > 1,
                    style = OreButtonStyle.Secondary,
                    sound = sound,
                ) {
                    OreIcon(OreGlyph.ChevronLeft)
                }
                OreIconButton(
                    contentDescription = nextDescription,
                    onClick = { if (currentPage < totalPages) onPageChange(currentPage + 1) },
                    enabled = enabled && currentPage < totalPages,
                    style = OreButtonStyle.Secondary,
                    sound = sound,
                ) {
                    OreIcon(OreGlyph.ChevronRight)
                }
            }
        }
    }
}

/**
 * Recessed page-jump input paired with an integrated right-side ghost menu button. Displays `current / total` at rest,
 * accepts direct numeric page entry (committing on Enter or blur, reverting on Escape), and opens an [OreMenu] picker
 * when clicking the trailing ghost chevron button.
 */
@Composable
private fun OrePageJumpCombo(
    currentPage: Int,
    totalPages: Int,
    enabled: Boolean,
    pageLabel: (page: Int, totalPages: Int) -> String,
    menuDescription: String,
    sound: SoundSpec,
    menuSound: SoundSpec,
    onPageChange: (Int) -> Unit,
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val soundPlayer = LocalSoundPlayer.current
    val inputFocus = remember { FocusRequester() }

    var draft by remember { mutableStateOf(currentPage.toString()) }
    var focused by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableIntStateOf(0) }
    val state = rememberTextFieldState(draft)

    LaunchedEffect(currentPage, totalPages, enabled) {
        if (!focused || !dirty || !enabled) {
            draft = currentPage.toString()
            dirty = false
        }
        if (!enabled) menuExpanded = false
    }
    SideEffect {
        if (state.text.toString() != draft) {
            state.setTextAndPlaceCursorAtEnd(draft)
        }
    }

    val latestTotalPages by rememberUpdatedState(totalPages)
    val maxDigits = maxOf(totalPages.toString().length + 1, 5)
    val latestMaxDigits by rememberUpdatedState(maxDigits)
    val parsed = draft.toIntOrNull()
    val isOutOfRange = focused && dirty && parsed != null && parsed !in 1..totalPages

    fun resetDraft() {
        draft = currentPage.toString()
        dirty = false
    }

    fun commitDraft(clearFocus: Boolean) {
        if (!enabled) return
        if (!dirty) {
            if (clearFocus) focusManager.clearFocus()
            return
        }
        val next = draft.toIntOrNull()?.coerceIn(1, latestTotalPages)
        if (next != null) {
            draft = next.toString()
            dirty = false
            if (next != currentPage) {
                onPageChange(next)
                soundPlayer.play(sound)
            }
        } else {
            resetDraft()
        }
        if (clearFocus) focusManager.clearFocus()
    }

    fun stepPage(delta: Int) {
        if (!enabled) return
        val base = parsed?.coerceIn(1, totalPages) ?: currentPage
        val next = (base + delta).coerceIn(1, totalPages)
        draft = next.toString()
        dirty = false
        if (next != currentPage) {
            onPageChange(next)
            soundPlayer.play(sound)
        }
    }

    val digitsOnly = remember {
        InputTransformation {
            val proposed = asCharSequence().toString()
            if (proposed != originalText.toString()) {
                if (proposed.length <= latestMaxDigits && proposed.all { it in '0'..'9' }) {
                    draft = proposed
                    dirty = true
                } else {
                    revertAllChanges()
                }
            }
        }
    }

    val panel = colors[OreColors.panel]
    val digits = totalPages.toString().length.coerceAtLeast(1)
    val comboWidth = (digits * 13 + 52).dp.coerceIn(68.dp, 122.dp)
    val monoStyle = OreTheme.typography.mono
    val measurer = rememberTextMeasurer()
    val suffixText = " / $totalPages"
    val suffixWidthDp =
        remember(suffixText, monoStyle, density) {
            with(density) { measurer.measure(suffixText, style = monoStyle, maxLines = 1).size.width.toDp() }
        }
    val draftText = state.text.toString()
    val draftWidthDp =
        remember(draftText, monoStyle, density) {
            if (draftText.isEmpty()) 0.dp
            else with(density) { measurer.measure(draftText, style = monoStyle, maxLines = 1).size.width.toDp() }
        }
    val maxInputWidth = (comboWidth - 16.dp - 8.dp - suffixWidthDp).coerceAtLeast(12.dp)
    val inputWidth = (draftWidthDp + 2.dp).coerceIn(8.dp, maxInputWidth)
    val ringColor =
        when {
            isOutOfRange -> colors[OreColors.danger]
            focused && enabled -> colors[OreColors.focus]
            else -> null
        }

    val menuButtonInteractions = remember { MutableInteractionSource() }
    val menuHovered by menuButtonInteractions.collectIsHoveredAsState()
    val menuPressed by menuButtonInteractions.collectIsPressedAsState()
    val menuBg =
        when {
            !enabled -> Color.Transparent
            menuPressed -> colors[OreColors.rowSelected]
            menuHovered -> colors[OreColors.rowHover]
            else -> Color.Transparent
        }
    val menuInk =
        when {
            !enabled -> colors[OreColors.disabledText]
            menuPressed || menuHovered || menuExpanded -> colors[OreColors.text]
            else -> colors[OreColors.mutedText]
        }
    val seamColor = colors[OreColors.border].copy(alpha = 0.55f)

    Box(Modifier.onSizeChanged { anchorWidth = it.width }) {
        Row(
            Modifier.width(comboWidth)
                .height(metrics.buttonMinHeight)
                .oreWellFrame(
                    fill = if (enabled) colors[OreColors.field] else colors[OreColors.field].oreDisabled(panel, 0.45f),
                    shadow =
                        if (enabled) colors[OreColors.shadow] else colors[OreColors.shadow].oreDisabled(panel, 0.45f),
                    bottomLip =
                        if (enabled) colors[OreColors.wellLight]
                        else colors[OreColors.wellLight].oreDisabled(panel, 0.55f),
                    topShadowDepth = 1.dp,
                    ringColor = ringColor,
                )
                .padding(top = 1.dp, bottom = 0.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .pointerHoverIcon(
                        if (enabled) UiCursors.Text else UiCursors.NotAllowed,
                        overrideDescendants = !enabled,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = enabled,
                    ) {
                        inputFocus.requestFocus()
                        state.edit { selectAll() }
                    }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                BasicTextField(
                    state = state,
                    modifier =
                        Modifier.width(inputWidth)
                            .fillMaxHeight()
                            .focusRequester(inputFocus)
                            .onFocusChanged {
                                if (focused && !it.isFocused) commitDraft(clearFocus = false)
                                focused = it.isFocused
                            }
                            .onPreviewKeyEvent { event ->
                                if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (event.key) {
                                    Key.Enter,
                                    Key.NumPadEnter -> {
                                        commitDraft(clearFocus = true)
                                        true
                                    }
                                    Key.Escape -> {
                                        resetDraft()
                                        focusManager.clearFocus()
                                        true
                                    }
                                    Key.DirectionDown if event.isAltPressed -> {
                                        menuExpanded = true
                                        true
                                    }
                                    Key.DirectionUp -> {
                                        stepPage(1)
                                        true
                                    }
                                    Key.DirectionDown -> {
                                        stepPage(-1)
                                        true
                                    }
                                    else -> false
                                }
                            },
                    enabled = enabled,
                    inputTransformation = digitsOnly,
                    textStyle =
                        monoStyle.copy(
                            color = if (enabled) colors[OreColors.text] else colors[OreColors.disabledText],
                            textAlign = TextAlign.Center,
                        ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(colors[OreColors.text]),
                    decorator =
                        TextFieldDecorator { inner ->
                            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) { inner() }
                        },
                )
                OreText(
                    suffixText,
                    style = monoStyle,
                    color = if (enabled) colors[OreColors.mutedText] else colors[OreColors.disabledText],
                    maxLines = 1,
                )
            }
            Box(
                Modifier.width(16.dp)
                    .fillMaxHeight()
                    .background(menuBg)
                    .drawBehind {
                        val px = (0.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                        val inset = (2.dp.toPx()).roundToInt().toFloat()
                        val seamH = (size.height - inset * 2).coerceAtLeast(0f)
                        if (seamH > 0f) drawRect(seamColor, Offset(0f, inset), Size(px, seamH))
                    }
                    .semantics { contentDescription = menuDescription }
                    .orePointerCursor(enabled)
                    .clickable(menuButtonInteractions, indication = null, enabled = enabled, role = Role.Button) {
                        if (focused) {
                            resetDraft()
                            focusManager.clearFocus()
                        }
                        menuExpanded = !menuExpanded
                        soundPlayer.play(menuSound)
                    },
                contentAlignment = Alignment.Center,
            ) {
                OreIcon(
                    if (menuExpanded) OreGlyph.ChevronUp else OreGlyph.ChevronDown,
                    Modifier.size(8.dp),
                    color = menuInk,
                )
            }
        }

        val menuItems =
            if (menuExpanded && enabled) {
                val pages = buildPageMenuChoices(currentPage, totalPages)
                pages.mapIndexed { index, targetPage ->
                    OreMenuItem(
                        id = targetPage.toString(),
                        label = pageLabel(targetPage, totalPages),
                        checked = targetPage == currentPage,
                        dividerBefore = index > 0 && targetPage > pages[index - 1] + 1,
                    ) {
                        draft = targetPage.toString()
                        dirty = false
                        if (targetPage != currentPage) onPageChange(targetPage)
                    }
                }
            } else {
                emptyList()
            }

        OreMenu(
            expanded = menuExpanded && enabled,
            onDismissRequest = { menuExpanded = false },
            items = menuItems,
            modifier = Modifier.width(maxOf(with(density) { anchorWidth.toDp() }, 72.dp)),
            initialIndex = -1,
            sound = menuSound,
        )
    }
}

/**
 * Computes menu page entries for the quick-jump dropdown. Lists every page when [totalPages] is within [maxEntries];
 * for large page counts, keeps first/last pages, a contiguous window around [currentPage], and evenly spaced round
 * milestones so the dropdown remains responsive and scannable while direct numeric input handles arbitrary jumps.
 */
internal fun buildPageMenuChoices(currentPage: Int, totalPages: Int, maxEntries: Int = 100): List<Int> {
    if (totalPages <= 0) return emptyList()
    if (totalPages <= maxEntries) return (1..totalPages).toList()

    val clamped = currentPage.coerceIn(1, totalPages)
    val result = TreeSet<Int>()
    result += 1
    result += totalPages

    val localRadius = 8
    for (p in (clamped - localRadius).coerceAtLeast(1)..(clamped + localRadius).coerceAtMost(totalPages)) {
        result += p
    }

    val milestoneBudget = (maxEntries - result.size).coerceAtLeast(10)
    val step = chooseMilestoneStep(totalPages, milestoneBudget)
    var p = step
    while (p < totalPages) {
        result += p
        p += step
    }
    return result.toList()
}

private fun chooseMilestoneStep(totalPages: Int, maxSteps: Int): Int {
    var magnitude = 1
    val multipliers = intArrayOf(1, 2, 5)
    while (true) {
        for (m in multipliers) {
            val candidate = magnitude * m
            if (totalPages / candidate <= maxSteps) return candidate
        }
        if (magnitude > Int.MAX_VALUE / 10) return totalPages
        magnitude *= 10
    }
}
