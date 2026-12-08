package dev.compixel.ui.ore.display

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

enum class OreSortDirection {
    Ascending,
    Descending,
}

@Immutable data class OreTableSort(val columnId: String, val direction: OreSortDirection)

/** Column specification shared by [OreDataTable]'s header and body rows so alignment stays pixel-locked. */
@Immutable
class OreTableColumn<T>(
    val id: String,
    val header: String,
    val weight: Float = 1f,
    val width: Dp? = null,
    val alignment: Alignment.Horizontal = Alignment.Start,
    val comparator: Comparator<T>? = null,
    val cell: @Composable (T) -> Unit,
) {
    init {
        require(width != null || weight > 0f) { "Column '$id' must have positive weight or explicit width" }
    }
}

/** Convenience builder for an [OreTableColumn] sorted by a [Comparable] projection. */
fun <T, R : Comparable<R>> oreSortableColumn(
    id: String,
    header: String,
    sortBy: (T) -> R,
    weight: Float = 1f,
    width: Dp? = null,
    alignment: Alignment.Horizontal = Alignment.Start,
    cell: @Composable (T) -> Unit,
): OreTableColumn<T> =
    OreTableColumn(
        id = id,
        header = header,
        weight = weight,
        width = width,
        alignment = alignment,
        comparator = compareBy(sortBy),
        cell = cell,
    )

/**
 * Structured multi-column OreUI data table with sticky aligned headers, borderless zebra rows, optional tri-state
 * sorting, optional checkbox multi-selection with a Carbon-style batch action toolbar, and virtualized [LazyColumn]
 * scrolling when measured with a bounded height.
 *
 * Omitting [onSelectionChange], [toolbar], and column comparators yields a clean lightweight multi-column list without
 * heavy table chrome.
 */
@Composable
fun <T> OreDataTable(
    items: List<T>,
    columns: List<OreTableColumn<T>>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    sort: OreTableSort? = null,
    onSortChange: ((OreTableSort?) -> Unit)? = null,
    selectedKeys: Set<Any> = emptySet(),
    onSelectionChange: ((Set<Any>) -> Unit)? = null,
    onRowClick: ((T) -> Unit)? = null,
    toolbar: (@Composable RowScope.() -> Unit)? = null,
    batchActions: (@Composable RowScope.(selectedCount: Int, clearSelection: () -> Unit) -> Unit)? = null,
    selectionSummary: (Int) -> String = { count -> "$count selected" },
    selectAllDescription: String = "Select all rows",
    emptyContent: @Composable () -> Unit = {
        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            OreText("No items", color = OreTheme.colors[OreColors.mutedText], style = OreTheme.typography.caption)
        }
    },
    listState: LazyListState = rememberLazyListState(),
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    sortSound: SoundSpec = OreTheme.sounds[OreSounds.tab],
) {
    require(columns.isNotEmpty()) { "OreDataTable requires at least one column" }
    val colors = OreTheme.colors
    var internalSort by remember { mutableStateOf(sort) }
    val activeSort = if (onSortChange != null) sort else internalSort

    fun updateSort(next: OreTableSort?) {
        if (onSortChange != null) onSortChange(next) else internalSort = next
    }

    val displayed =
        remember(items, columns, activeSort) {
            val col = activeSort?.let { s -> columns.find { it.id == s.columnId } }
            val cmp = col?.comparator
            if (cmp == null) items
            else {
                when (activeSort.direction) {
                    OreSortDirection.Ascending -> items.sortedWith(cmp)
                    OreSortDirection.Descending -> items.sortedWith(cmp.reversed())
                }
            }
        }

    val selectable = onSelectionChange != null
    val visibleKeys = remember(displayed, selectable) { if (selectable) displayed.map(key).toSet() else emptySet() }
    val selectedVisibleCount = if (selectable) visibleKeys.count { it in selectedKeys } else 0
    val headerCheckState =
        when {
            !selectable || visibleKeys.isEmpty() || selectedVisibleCount == 0 -> ToggleableState.Off
            selectedVisibleCount == visibleKeys.size -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }

    fun toggleAll() {
        val cb = onSelectionChange ?: return
        if (selectedVisibleCount == visibleKeys.size && visibleKeys.isNotEmpty()) {
            cb(selectedKeys - visibleKeys)
        } else {
            cb(selectedKeys + visibleKeys)
        }
    }

    fun toggleRow(rowKey: Any) {
        val cb = onSelectionChange ?: return
        cb(if (rowKey in selectedKeys) selectedKeys - rowKey else selectedKeys + rowKey)
    }

    val showBatchBar = selectable && selectedKeys.isNotEmpty() && batchActions != null
    val showToolbar = showBatchBar || toolbar != null

    OreSurface(modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val boundedHeight = constraints.hasBoundedHeight
            val scrollbarGutter = if (boundedHeight) 6.dp else 0.dp

            Column(Modifier.fillMaxWidth()) {
                if (showToolbar) {
                    if (showBatchBar && batchActions != null && onSelectionChange != null) {
                        CompositionLocalProvider(LocalOreContentColor provides colors[OreColors.onPrimary]) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(colors[OreColors.primary])
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OreText(
                                    selectionSummary(selectedKeys.size),
                                    style = OreTheme.typography.label,
                                    color = colors[OreColors.onPrimary],
                                )
                                Spacer(Modifier.weight(1f))
                                batchActions(this, selectedKeys.size) { onSelectionChange(emptySet()) }
                            }
                        }
                    } else if (toolbar != null) {
                        Row(
                            Modifier.fillMaxWidth()
                                .background(colors[OreColors.panel].copy(alpha = 0.65f))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            content = toolbar,
                        )
                    }
                    OreDivider()
                }

                // Sticky column header row
                Row(
                    Modifier.fillMaxWidth()
                        .background(colors[OreColors.panel].copy(alpha = 0.85f))
                        .padding(start = 6.dp, end = 6.dp + scrollbarGutter, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (selectable) {
                        Box(Modifier.width(16.dp), contentAlignment = Alignment.Center) {
                            OreCheckbox(
                                state = headerCheckState,
                                onClick = ::toggleAll,
                                modifier = Modifier.semantics { contentDescription = selectAllDescription },
                                enabled = visibleKeys.isNotEmpty(),
                            )
                        }
                    }
                    columns.forEach { column ->
                        TableHeaderCell(
                            column = column,
                            direction = if (activeSort?.columnId == column.id) activeSort.direction else null,
                            onCycleSort = {
                                val next =
                                    when {
                                        activeSort?.columnId != column.id ->
                                            OreTableSort(column.id, OreSortDirection.Ascending)
                                        activeSort.direction == OreSortDirection.Ascending ->
                                            OreTableSort(column.id, OreSortDirection.Descending)
                                        else -> null
                                    }
                                updateSort(next)
                            },
                            sound = sortSound,
                            modifier = columnModifier(column),
                        )
                    }
                }
                OreDivider()

                if (displayed.isEmpty()) {
                    emptyContent()
                } else if (boundedHeight) {
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().padding(end = scrollbarGutter),
                        ) {
                            itemsIndexed(displayed, key = { _, item -> key(item) }) { index, item ->
                                val rowKey = key(item)
                                val selected = rowKey in selectedKeys
                                TableBodyRow(
                                    item = item,
                                    columns = columns,
                                    striped = index % 2 == 1,
                                    selectable = selectable,
                                    selected = selected,
                                    onToggleSelect = { toggleRow(rowKey) },
                                    onRowClick = onRowClick?.let { click -> { click(item) } },
                                    sound = sound,
                                )
                            }
                        }
                        OreScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                } else {
                    Column(Modifier.fillMaxWidth()) {
                        displayed.forEachIndexed { index, item ->
                            val rowKey = key(item)
                            val selected = rowKey in selectedKeys
                            TableBodyRow(
                                item = item,
                                columns = columns,
                                striped = index % 2 == 1,
                                selectable = selectable,
                                selected = selected,
                                onToggleSelect = { toggleRow(rowKey) },
                                onRowClick = onRowClick?.let { click -> { click(item) } },
                                sound = sound,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun <T> RowScope.columnModifier(column: OreTableColumn<T>): Modifier =
    if (column.width != null) Modifier.width(column.width) else Modifier.weight(column.weight)

@Composable
private fun <T> TableHeaderCell(
    column: OreTableColumn<T>,
    direction: OreSortDirection?,
    onCycleSort: () -> Unit,
    sound: SoundSpec,
    modifier: Modifier = Modifier,
) {
    val colors = OreTheme.colors
    val sortable = column.comparator != null
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focusState = rememberOreFocusState(interactions)
    val soundPlayer = LocalSoundPlayer.current

    val ink =
        when {
            direction != null -> colors[OreColors.indicator]
            sortable && hovered -> colors[OreColors.text]
            else -> colors[OreColors.mutedText]
        }
    val arrangement =
        when (column.alignment) {
            Alignment.End -> Arrangement.spacedBy(3.dp, Alignment.End)
            Alignment.CenterHorizontally -> Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            else -> Arrangement.spacedBy(3.dp, Alignment.Start)
        }

    Row(
        modifier
            .heightIn(min = 16.dp)
            .then(
                if (sortable) {
                    Modifier.oreTrackPointerFocus(focusState)
                        .background(if (hovered) colors[OreColors.rowHover] else Color.Transparent)
                        .oreOutline(if (focusState.visible) colors[OreColors.focus] else null)
                        .clickable(interactions, indication = null, role = Role.Button) {
                            onCycleSort()
                            soundPlayer.play(sound)
                        }
                        .padding(horizontal = 2.dp, vertical = 1.dp)
                } else {
                    Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = arrangement,
    ) {
        OreText(
            column.header,
            color = ink,
            style = OreTheme.typography.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (sortable) {
            val glyph =
                when (direction) {
                    OreSortDirection.Ascending -> OreGlyph.ArrowUp
                    OreSortDirection.Descending -> OreGlyph.ArrowDown
                    null -> OreGlyph.Sort
                }
            OreIcon(glyph, Modifier.size(8.dp), color = if (direction != null) ink else ink.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun <T> TableBodyRow(
    item: T,
    columns: List<OreTableColumn<T>>,
    striped: Boolean,
    selectable: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onRowClick: (() -> Unit)?,
    sound: SoundSpec,
) {
    OreListItem(
        selected = selected,
        onClick = onRowClick,
        modifier = Modifier.fillMaxWidth(),
        striped = striped,
        sound = sound,
    ) {
        if (selectable) {
            Box(Modifier.width(16.dp), contentAlignment = Alignment.Center) {
                OreCheckbox(checked = selected, onCheckedChange = { onToggleSelect() })
            }
        }
        columns.forEach { column ->
            val cellAlignment =
                when (column.alignment) {
                    Alignment.End -> Alignment.CenterEnd
                    Alignment.CenterHorizontally -> Alignment.Center
                    else -> Alignment.CenterStart
                }
            Box(columnModifier(column).padding(horizontal = 2.dp), contentAlignment = cellAlignment) {
                column.cell(item)
            }
        }
    }
}
