package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme

/**
 * Unified OreUI pagination bar displaying optional page-size selection, item range summary (`1–20 of 128`), a page jump
 * dropdown ([OreSelect]), and previous/next step buttons. [page] is 1-based and clamped safely into `1..totalPages`.
 */
@OptIn(ExperimentalLayoutApi::class)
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
                        sound = sound,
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
                    OreSelect(
                        options = (1..totalPages).toList(),
                        selected = currentPage,
                        onSelectionChange = { next ->
                            if (next != currentPage) onPageChange(next)
                        },
                        modifier = Modifier.width(68.dp),
                        enabled = enabled,
                        optionLabel = { pageLabel(it, totalPages) },
                        sound = sound,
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
