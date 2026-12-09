@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.inventory.OreSlotGroup
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.scroll.OreScrollTrack
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun SlotsPage(model: DemoModel, item: (@Composable (Int, Modifier) -> Unit)?) {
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
