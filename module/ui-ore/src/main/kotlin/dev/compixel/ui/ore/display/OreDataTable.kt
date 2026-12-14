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
import androidx.compose.foundation.selection.selectableGroup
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
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreRadioButton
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

/** How [OreMultiSelectDataTable] presents its batch action bar alongside [toolbar]. */
enum class OreTableBatchBarMode {
    /**
     * Dedicated batch bar stays permanently visible whenever `batchActions` is provided, keeping any `toolbar` (such as
     * search inputs) uncovered and guaranteeing zero vertical layout jump as selection changes.
     */
    Persistent,

    /**
     * Swaps the `toolbar` slot into the batch bar while at least one row is selected, using a matched minimum height so
     * rows do not jump vertically.
     */
    ReplaceToolbar,
}

/**
 * Column specification shared by [OreDataTable], [OreSingleSelectDataTable], and [OreMultiSelectDataTable] so header
 * and body cells stay pixel-locked.
 */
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
 * sorting, optional [toolbar], and virtualized [LazyColumn] scrolling when measured with a bounded height.
 *
 * For built-in selection columns, compose [OreSingleSelectDataTable] (radio single-select) or [OreMultiSelectDataTable]
 * (checkbox multi-select + batch action bar), which share the same underlying table engine.
 */
@Composable
fun <T> OreDataTable(
    items: List<T>,
    columns: List<OreTableColumn<T>>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    sort: OreTableSort? = null,
    onSortChange: ((OreTableSort?) -> Unit)? = null,
    onRowClick: ((T) -> Unit)? = null,
    toolbar: (@Composable RowScope.() -> Unit)? = null,
    emptyContent: @Composable () -> Unit = { DefaultTableEmptyContent() },
    listState: LazyListState = rememberLazyListState(),
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    sortSound: SoundSpec = OreTheme.sounds[OreSounds.tab],
) {
    OreDataTableCore(
        items = items,
        columns = columns,
        key = key,
        modifier = modifier,
        sort = sort,
        onSortChange = onSortChange,
        isRowSelected = { false },
        onRowClick = onRowClick,
        topBars =
            toolbar?.let { bar ->
                {
                    TableToolbarStrip(content = bar)
                    OreDivider()
                }
            },
        leadingHeaderCell = null,
        leadingRowCell = null,
        bodyModifier = Modifier,
        emptyContent = emptyContent,
        listState = listState,
        sound = sound,
        sortSound = sortSound,
    )
}

/**
 * Single-selection OreUI data table sharing [OreDataTable]'s core engine, adding a dedicated leading [OreRadioButton]
 * column. Selection changes when clicking the radio control (keeping row hover and click parity with
 * [OreMultiSelectDataTable]); pass [onRowClick] separately if rows should also handle body clicks.
 */
@Composable
fun <T> OreSingleSelectDataTable(
    items: List<T>,
    columns: List<OreTableColumn<T>>,
    key: (T) -> Any,
    selectedKey: Any?,
    onSelectionChange: (Any?) -> Unit,
    modifier: Modifier = Modifier,
    sort: OreTableSort? = null,
    onSortChange: ((OreTableSort?) -> Unit)? = null,
    onRowClick: ((T) -> Unit)? = null,
    toolbar: (@Composable RowScope.() -> Unit)? = null,
    selectionActions: (@Composable RowScope.(selectedKey: Any?, clearSelection: () -> Unit) -> Unit)? = null,
    selectionSummary: (Any?) -> String = { selected -> if (selected != null) "1 selected" else "0 selected" },
    emptyContent: @Composable () -> Unit = { DefaultTableEmptyContent() },
    listState: LazyListState = rememberLazyListState(),
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    sortSound: SoundSpec = OreTheme.sounds[OreSounds.tab],
) {
    val hasTopChrome = toolbar != null || selectionActions != null
    val clearSelection: () -> Unit = { onSelectionChange(null) }
    OreDataTableCore(
        items = items,
        columns = columns,
        key = key,
        modifier = modifier,
        sort = sort,
        onSortChange = onSortChange,
        isRowSelected = { it == selectedKey },
        onRowClick = onRowClick,
        topBars =
            if (hasTopChrome) {
                {
                    if (toolbar != null) {
                        TableToolbarStrip(content = toolbar)
                        OreDivider()
                    }
                    if (selectionActions != null) {
                        TableBatchBarStrip(
                            selectedCount = if (selectedKey != null) 1 else 0,
                            summary = selectionSummary(selectedKey),
                            clearSelection = clearSelection,
                            actions = { _, clear -> selectionActions(this, selectedKey, clear) },
                        )
                        OreDivider()
                    }
                }
            } else {
                null
            },
        leadingHeaderCell = { Spacer(Modifier.width(16.dp)) },
        leadingRowCell = { _, rowKey, selected ->
            Box(Modifier.width(16.dp), contentAlignment = Alignment.Center) {
                OreRadioButton(
                    selected = selected,
                    onClick = { onSelectionChange(rowKey) },
                )
            }
        },
        bodyModifier = Modifier.selectableGroup(),
        emptyContent = emptyContent,
        listState = listState,
        sound = sound,
        sortSound = sortSound,
    )
}

/**
 * Multi-selection OreUI data table sharing [OreDataTable]'s core engine, adding a leading tri-state header
 * [OreCheckbox], per-row selection checkboxes, and an optional batch action bar.
 *
 * By default ([OreTableBatchBarMode.Persistent]), the batch bar stays visible whenever [batchActions] is provided so
 * any [toolbar] (such as search filters) remains accessible and rows never shift vertically when selection changes.
 */
@Composable
fun <T> OreMultiSelectDataTable(
    items: List<T>,
    columns: List<OreTableColumn<T>>,
    key: (T) -> Any,
    selectedKeys: Set<Any>,
    onSelectionChange: (Set<Any>) -> Unit,
    modifier: Modifier = Modifier,
    sort: OreTableSort? = null,
    onSortChange: ((OreTableSort?) -> Unit)? = null,
    onRowClick: ((T) -> Unit)? = null,
    toolbar: (@Composable RowScope.() -> Unit)? = null,
    batchActions: (@Composable RowScope.(selectedCount: Int, clearSelection: () -> Unit) -> Unit)? = null,
    batchBarMode: OreTableBatchBarMode = OreTableBatchBarMode.Persistent,
    selectionSummary: (Int) -> String = { count -> "$count selected" },
    selectAllDescription: String = "Select all rows",
    emptyContent: @Composable () -> Unit = { DefaultTableEmptyContent() },
    listState: LazyListState = rememberLazyListState(),
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    sortSound: SoundSpec = OreTheme.sounds[OreSounds.tab],
) {
    val visibleKeys = remember(items) { items.map(key).toSet() }
    val selectedVisibleCount = visibleKeys.count { it in selectedKeys }
    val headerCheckState =
        when {
            visibleKeys.isEmpty() || selectedVisibleCount == 0 -> ToggleableState.Off
            selectedVisibleCount == visibleKeys.size -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }

    fun toggleAll() {
        if (selectedVisibleCount == visibleKeys.size && visibleKeys.isNotEmpty()) {
            onSelectionChange(selectedKeys - visibleKeys)
        } else {
            onSelectionChange(selectedKeys + visibleKeys)
        }
    }

    fun toggleRow(rowKey: Any) {
        onSelectionChange(if (rowKey in selectedKeys) selectedKeys - rowKey else selectedKeys + rowKey)
    }

    val clearSelection: () -> Unit = { onSelectionChange(emptySet()) }
    val hasTopChrome = toolbar != null || batchActions != null

    OreDataTableCore(
        items = items,
        columns = columns,
        key = key,
        modifier = modifier,
        sort = sort,
        onSortChange = onSortChange,
        isRowSelected = { it in selectedKeys },
        onRowClick = onRowClick,
        topBars =
            if (hasTopChrome) {
                {
                    when (batchBarMode) {
                        OreTableBatchBarMode.Persistent -> {
                            if (toolbar != null) {
                                TableToolbarStrip(content = toolbar)
                                OreDivider()
                            }
                            if (batchActions != null) {
                                TableBatchBarStrip(
                                    selectedCount = selectedKeys.size,
                                    summary = selectionSummary(selectedKeys.size),
                                    clearSelection = clearSelection,
                                    actions = batchActions,
                                )
                                OreDivider()
                            }
                        }
                        OreTableBatchBarMode.ReplaceToolbar -> {
                            if (selectedKeys.isNotEmpty() && batchActions != null) {
                                TableBatchBarStrip(
                                    selectedCount = selectedKeys.size,
                                    summary = selectionSummary(selectedKeys.size),
                                    clearSelection = clearSelection,
                                    actions = batchActions,
                                    minHeight = 26.dp,
                                )
                                OreDivider()
                            } else if (toolbar != null) {
                                TableToolbarStrip(content = toolbar)
                                OreDivider()
                            }
                        }
                    }
                }
            } else {
                null
            },
        leadingHeaderCell = {
            Box(Modifier.width(16.dp), contentAlignment = Alignment.Center) {
                OreCheckbox(
                    state = headerCheckState,
                    onClick = ::toggleAll,
                    modifier = Modifier.semantics { contentDescription = selectAllDescription },
                    enabled = visibleKeys.isNotEmpty(),
                )
            }
        },
        leadingRowCell = { _, rowKey, selected ->
            Box(Modifier.width(16.dp), contentAlignment = Alignment.Center) {
                OreCheckbox(checked = selected, onCheckedChange = { toggleRow(rowKey) })
            }
        },
        bodyModifier = Modifier,
        emptyContent = emptyContent,
        listState = listState,
        sound = sound,
        sortSound = sortSound,
    )
}

@Composable
private fun DefaultTableEmptyContent() {
    Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
        OreText("No items", color = OreTheme.colors[OreColors.mutedText], style = OreTheme.typography.caption)
    }
}

@Composable
private fun TableToolbarStrip(content: @Composable RowScope.() -> Unit) {
    val colors = OreTheme.colors
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 26.dp)
            .background(colors[OreColors.panel].copy(alpha = 0.65f))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun TableBatchBarStrip(
    selectedCount: Int,
    summary: String,
    clearSelection: () -> Unit,
    actions: @Composable RowScope.(selectedCount: Int, clearSelection: () -> Unit) -> Unit,
    minHeight: Dp = 24.dp,
) {
    val colors = OreTheme.colors
    val active = selectedCount > 0
    val contentColor = if (active) colors[OreColors.text] else colors[OreColors.mutedText]

    CompositionLocalProvider(LocalOreContentColor provides contentColor) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = minHeight)
                .background(colors[OreColors.panel].copy(alpha = 0.50f))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OreText(summary, style = OreTheme.typography.label, color = contentColor)
            Spacer(Modifier.weight(1f))
            actions(this, selectedCount, clearSelection)
        }
    }
}

@Composable
private fun <T> OreDataTableCore(
    items: List<T>,
    columns: List<OreTableColumn<T>>,
    key: (T) -> Any,
    modifier: Modifier,
    sort: OreTableSort?,
    onSortChange: ((OreTableSort?) -> Unit)?,
    isRowSelected: (Any) -> Boolean,
    onRowClick: ((T) -> Unit)?,
    topBars: (@Composable () -> Unit)?,
    leadingHeaderCell: (@Composable () -> Unit)?,
    leadingRowCell: (@Composable (item: T, rowKey: Any, selected: Boolean) -> Unit)?,
    bodyModifier: Modifier,
    emptyContent: @Composable () -> Unit,
    listState: LazyListState,
    sound: SoundSpec,
    sortSound: SoundSpec,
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

    OreSurface(modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val boundedHeight = constraints.hasBoundedHeight
            val scrollbarGutter = if (boundedHeight) 6.dp else 0.dp

            Column(Modifier.fillMaxWidth()) {
                topBars?.invoke()

                // Sticky column header row
                Row(
                    Modifier.fillMaxWidth()
                        .background(colors[OreColors.panel].copy(alpha = 0.85f))
                        .padding(start = 6.dp, end = 6.dp + scrollbarGutter, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    leadingHeaderCell?.invoke()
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
                            modifier = Modifier.fillMaxWidth().padding(end = scrollbarGutter).then(bodyModifier),
                        ) {
                            itemsIndexed(displayed, key = { _, item -> key(item) }) { index, item ->
                                val rowKey = key(item)
                                val selected = isRowSelected(rowKey)
                                TableBodyRow(
                                    item = item,
                                    rowKey = rowKey,
                                    columns = columns,
                                    striped = index % 2 == 1,
                                    selected = selected,
                                    leadingCell = leadingRowCell,
                                    onRowClick = onRowClick?.let { click -> { click(item) } },
                                    sound = sound,
                                )
                            }
                        }
                        OreScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                } else {
                    Column(Modifier.fillMaxWidth().then(bodyModifier)) {
                        displayed.forEachIndexed { index, item ->
                            val rowKey = key(item)
                            val selected = isRowSelected(rowKey)
                            TableBodyRow(
                                item = item,
                                rowKey = rowKey,
                                columns = columns,
                                striped = index % 2 == 1,
                                selected = selected,
                                leadingCell = leadingRowCell,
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
                        .orePointerCursor()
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
    rowKey: Any,
    columns: List<OreTableColumn<T>>,
    striped: Boolean,
    selected: Boolean,
    leadingCell: (@Composable (item: T, rowKey: Any, selected: Boolean) -> Unit)?,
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
        leadingCell?.invoke(item, rowKey, selected)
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
