package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

/**
 * Controlled generic single-line breadcrumb trail showing the current location inside a deep hierarchy. Ancestor items
 * render as clickable [OreLink] segments that invoke [onSelect] with their original index in [items]; the last item
 * renders as non-clickable current-page text unless [trailingSeparator] is true.
 *
 * By default ([maxVisibleItems] = `null`), middle ancestors collapse automatically into an interactive `...` [OreMenu]
 * only when the full trail exceeds the available container width (keeping the root and as many trailing segments as
 * fit). Passing an explicit [maxVisibleItems] (`>= 3`) also enforces that segment count cap in addition to automatic
 * width protection.
 */
@Composable
fun <T> OreBreadcrumb(
    items: List<T>,
    onSelect: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    itemLabel: (T) -> String = { it.toString() },
    itemEnabled: (Int, T) -> Boolean = { _, _ -> true },
    maxVisibleItems: Int? = null,
    trailingSeparator: Boolean = false,
    overflowDescription: String = "Show hidden path levels",
    sound: SoundSpec = OreTheme.sounds[OreSounds.tab],
    menuSound: SoundSpec = OreTheme.sounds[OreSounds.menu],
) {
    if (items.isEmpty()) return
    val colors = OreTheme.colors
    val typography = OreTheme.typography
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()

    val bodyStyle = typography.body
    val sepStyle = typography.body.merge(typography.caption)
    val overflowStyle = typography.body.merge(typography.mono)
    val labels = items.map(itemLabel)

    BoxWithConstraints(modifier) {
        val gapPx = with(density) { 3.dp.roundToPx() }
        val segPadPx = with(density) { 2.dp.roundToPx() } + 2
        val overflowPadPx = with(density) { 8.dp.roundToPx() } + 2
        val hasBoundedWidth = constraints.hasBoundedWidth
        val maxWidthPx = if (hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE

        val sepWidth =
            remember(sepStyle, density) {
                measurer.measure("/", sepStyle, maxLines = 1, softWrap = false).size.width
            }
        val overflowWidth =
            remember(overflowStyle, density) {
                measurer.measure("...", overflowStyle, maxLines = 1, softWrap = false).size.width + overflowPadPx
            }
        val segWidths =
            remember(labels, bodyStyle, density) {
                IntArray(labels.size) { index ->
                    measurer.measure(labels[index], bodyStyle, maxLines = 1, softWrap = false).size.width + segPadPx
                }
            }
        val hiddenRange =
            computeBreadcrumbHiddenRange(
                segWidths = segWidths,
                sepWidth = sepWidth,
                overflowWidth = overflowWidth,
                gapPx = gapPx,
                maxWidthPx = maxWidthPx,
                trailingSeparator = trailingSeparator,
                maxVisibleItems = maxVisibleItems,
            )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            @Composable
            fun Separator() {
                OreText(
                    "/",
                    style = typography.caption,
                    color = colors[OreColors.mutedText],
                    maxLines = 1,
                )
            }

            @Composable
            fun Segment(index: Int, segmentModifier: Modifier = Modifier) {
                val item = items[index]
                val label = labels[index]
                val isCurrent = !trailingSeparator && index == items.lastIndex
                if (isCurrent) {
                    OreText(
                        label,
                        segmentModifier.padding(horizontal = 1.dp, vertical = 1.dp),
                        color = colors[OreColors.text],
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    OreLink(
                        text = label,
                        onClick = { onSelect(index) },
                        modifier = segmentModifier,
                        enabled = itemEnabled(index, item),
                        sound = sound,
                    )
                }
            }

            val lastModifier = if (hasBoundedWidth) Modifier.weight(1f, fill = false) else Modifier

            if (hiddenRange.isEmpty()) {
                items.indices.forEach { index ->
                    if (index > 0) Separator()
                    Segment(index, if (index == items.lastIndex) lastModifier else Modifier)
                }
            } else {
                Segment(0)
                Separator()
                BreadcrumbOverflow(
                    hiddenIndices = hiddenRange.toList(),
                    items = items,
                    labels = labels,
                    itemEnabled = itemEnabled,
                    onSelect = onSelect,
                    description = overflowDescription,
                    sound = sound,
                    menuSound = menuSound,
                )
                for (index in (hiddenRange.last + 1) until items.size) {
                    Separator()
                    Segment(index, if (index == items.lastIndex) lastModifier else Modifier)
                }
            }

            if (trailingSeparator) Separator()
        }
    }
}

internal fun computeBreadcrumbHiddenRange(
    segWidths: IntArray,
    sepWidth: Int,
    overflowWidth: Int,
    gapPx: Int,
    maxWidthPx: Int,
    trailingSeparator: Boolean,
    maxVisibleItems: Int?,
): IntRange {
    val n = segWidths.size
    if (n <= 2) return IntRange.EMPTY
    val trailingExtra = if (trailingSeparator) gapPx + sepWidth else 0
    val stepOverhead = sepWidth + 2 * gapPx

    var fullWidth = segWidths[0] + trailingExtra
    for (i in 1 until n) fullWidth += stepOverhead + segWidths[i]

    val countCap = maxVisibleItems?.takeIf { it >= 3 }
    val exceedsCount = countCap != null && n > countCap
    val exceedsWidth = maxWidthPx != Int.MAX_VALUE && fullWidth > maxWidthPx
    if (!exceedsCount && !exceedsWidth) return IntRange.EMPTY

    val maxTailCount = if (countCap != null) (countCap - 2).coerceIn(1, n - 2) else n - 2
    var used = segWidths[0] + stepOverhead + overflowWidth + stepOverhead + segWidths[n - 1] + trailingExtra
    var tailStart = n - 1
    var tailCount = 1
    while (tailStart > 2 && tailCount < maxTailCount) {
        val candidate = tailStart - 1
        val added = stepOverhead + segWidths[candidate]
        if (maxWidthPx != Int.MAX_VALUE && used + added > maxWidthPx) break
        used += added
        tailStart = candidate
        tailCount++
    }
    return 1 until tailStart
}

@Composable
private fun <T> BreadcrumbOverflow(
    hiddenIndices: List<Int>,
    items: List<T>,
    labels: List<String>,
    itemEnabled: (Int, T) -> Boolean,
    onSelect: (Int) -> Unit,
    description: String,
    sound: SoundSpec,
    menuSound: SoundSpec,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focusState = rememberOreFocusState(interactions)
    val colors = OreTheme.colors
    val soundPlayer = LocalSoundPlayer.current

    val menuItems = hiddenIndices.map { idx ->
        val item = items[idx]
        OreMenuItem(
            id = "bc-$idx",
            label = labels[idx],
            enabled = itemEnabled(idx, item),
            onClick = { onSelect(idx) },
        )
    }

    Box(modifier) {
        Box(
            Modifier.oreTrackPointerFocus(focusState)
                .background(if (open || hovered) colors[OreColors.rowHover] else Color.Transparent)
                .oreOutline(if (focusState.visible) colors[OreColors.focus] else null)
                .semantics { contentDescription = description }
                .orePointerCursor()
                .clickable(interactions, indication = null, role = Role.Button) {
                    open = !open
                    soundPlayer.play(sound)
                }
                .padding(horizontal = 4.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            OreText(
                "...",
                style = OreTheme.typography.mono,
                color = if (open || hovered) colors[OreColors.linkHover] else colors[OreColors.link],
            )
        }
        OreMenu(expanded = open, onDismissRequest = { open = false }, items = menuItems, sound = menuSound)
    }
}
