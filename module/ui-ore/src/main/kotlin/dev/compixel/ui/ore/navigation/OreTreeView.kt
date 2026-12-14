@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.scroll.OreScrollbarStyle
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Immutable caller-owned tree. Ids must be unique across the entire tree, including collapsed branches. */
data class OreTreeNode(
    val id: String,
    val label: String,
    val children: List<OreTreeNode> = emptyList(),
    val enabled: Boolean = true,
)

private data class TreeRow(
    val node: OreTreeNode,
    val depth: Int,
    val parent: String?,
)

/**
 * Lazy, single-selection hierarchical tree view: pure structured indentation without cluttered connector lines, crisp
 * pixel disclosure triangles (`▶` / `▼`) aligned in a shared gutter so sibling leaves and branches share one vertical
 * text edge, full-width hover/selection rows with a flush leading accent bar, and keyboard `:focus-visible` outline.
 */
@Composable
fun OreTreeView(
    nodes: List<OreTreeNode>,
    selectedId: String?,
    onSelectionChange: (String) -> Unit,
    expandedIds: Set<String>,
    onExpandedChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    striped: Boolean = false,
    scrollbarStyle: OreScrollbarStyle = OreScrollbarStyle.Minimal,
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    nodeContent: (@Composable RowScope.(OreTreeNode) -> Unit)? = null,
) {
    remember(nodes) {
        val ids = hashSetOf<String>()
        val pending = java.util.ArrayDeque(nodes)
        while (pending.isNotEmpty()) {
            val node = pending.removeFirst()
            require(node.id.isNotEmpty() && ids.add(node.id)) { "Tree ids must be nonempty and unique: ${node.id}" }
            pending.addAll(node.children)
        }
    }
    val rows =
        remember(nodes, expandedIds) {
            val result = mutableListOf<TreeRow>()
            val pending = java.util.ArrayDeque<TreeRow>()
            for (i in nodes.lastIndex downTo 0) {
                pending.addFirst(TreeRow(nodes[i], 0, null))
            }
            while (pending.isNotEmpty()) {
                val row = pending.removeFirst()
                result += row
                if (row.node.id in expandedIds && row.node.children.isNotEmpty()) {
                    val children = row.node.children
                    for (i in children.lastIndex downTo 0) {
                        pending.addFirst(TreeRow(node = children[i], depth = row.depth + 1, parent = row.node.id))
                    }
                }
            }
            result
        }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    var focusedId by remember { mutableStateOf(selectedId) }
    var hasFocus by remember { mutableStateOf(false) }
    var pointerDriven by remember { mutableStateOf(false) }
    val soundPlayer = LocalSoundPlayer.current
    val colors = OreTheme.colors
    val rowHeight = OreTheme.metrics.menuItemMinHeight + 2.dp
    val restingInk = lerp(colors[OreColors.text], colors[OreColors.mutedText], 0.22f)

    LaunchedEffect(rows) {
        if (rows.none { it.node.id == focusedId && it.node.enabled })
            focusedId =
                rows.firstOrNull { it.node.enabled && it.node.id == selectedId }?.node?.id
                    ?: rows.firstOrNull { it.node.enabled }?.node?.id
    }
    fun move(index: Int) {
        if (index !in rows.indices) return
        focusedId = rows[index].node.id
        scope.launch { list.animateScrollToItem(index) }
    }

    OreSurface(
        modifier
            .focusRequester(focus)
            .onPointerEvent(PointerEventType.Press, pass = PointerEventPass.Initial) { pointerDriven = true }
            .onFocusChanged {
                hasFocus = it.hasFocus
                if (!it.hasFocus) pointerDriven = false
            }
            .onPreviewKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) false
                else {
                    pointerDriven = false
                    val index = rows.indexOfFirst { it.node.id == focusedId }
                    val row = rows.getOrNull(index)
                    when (event.key) {
                        Key.DirectionDown -> {
                            rows.indices.firstOrNull { it > index && rows[it].node.enabled }?.let(::move)
                            true
                        }
                        Key.DirectionUp -> {
                            rows.indices.lastOrNull { it < index && rows[it].node.enabled }?.let(::move)
                            true
                        }
                        Key.MoveHome -> {
                            rows.indexOfFirst { it.node.enabled }.let(::move)
                            true
                        }
                        Key.MoveEnd -> {
                            rows.indexOfLast { it.node.enabled }.let(::move)
                            true
                        }
                        Key.DirectionRight -> {
                            if (row != null && row.node.children.isNotEmpty()) {
                                if (row.node.id !in expandedIds) onExpandedChange(row.node.id, true)
                                else
                                    rows.indices
                                        .firstOrNull {
                                            it > index && rows[it].parent == row.node.id && rows[it].node.enabled
                                        }
                                        ?.let(::move)
                            }
                            true
                        }
                        Key.DirectionLeft -> {
                            if (row != null) {
                                if (row.node.id in expandedIds && row.node.children.isNotEmpty())
                                    onExpandedChange(row.node.id, false)
                                else rows.indexOfFirst { it.node.id == row.parent && it.node.enabled }.let(::move)
                            }
                            true
                        }
                        Key.Enter,
                        Key.NumPadEnter,
                        Key.Spacebar -> {
                            row?.takeIf { it.node.enabled }
                                ?.let {
                                    onSelectionChange(it.node.id)
                                    soundPlayer.play(sound)
                                }
                            true
                        }
                        else -> false
                    }
                }
            }
            .focusable(enabled),
        style = OreSurfaceStyle.Recessed,
    ) {
        LazyColumn(
            Modifier.fillMaxSize().padding(vertical = 2.dp).padding(end = OreTheme.metrics.scrollbarWidth),
            state = list,
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            itemsIndexed(rows, key = { _, row -> row.node.id }) { index, row ->
                val node = row.node
                val rowEnabled = enabled && node.enabled
                val isSelected = selectedId == node.id
                val isFocused = focusedId == node.id && enabled && hasFocus && !pointerDriven
                val isLeaf = node.children.isEmpty()
                val isExpanded = node.id in expandedIds
                val isZebra = striped && index % 2 == 1
                val interactions = remember { MutableInteractionSource() }
                val hovered by interactions.collectIsHoveredAsState()
                val pressed by interactions.collectIsPressedAsState()
                val visibleDepth = row.depth.coerceAtMost(32)

                val rowFill =
                    when {
                        !rowEnabled && isSelected -> colors[OreColors.rowSelected].copy(alpha = 0.55f)
                        !rowEnabled -> if (isZebra) colors[OreColors.rowZebra] else Color.Transparent
                        isSelected -> colors[OreColors.rowSelected]
                        pressed -> colors[OreColors.rowSelected]
                        hovered -> colors[OreColors.rowHover]
                        isZebra -> colors[OreColors.rowZebra]
                        else -> Color.Transparent
                    }
                val indicatorBar =
                    if (!isSelected) null
                    else if (!rowEnabled) colors[OreColors.indicator].oreDisabled(colors[OreColors.panel], 0.68f)
                    else colors[OreColors.indicator]
                val ink =
                    when {
                        !rowEnabled -> colors[OreColors.disabledText]
                        isSelected || hovered || pressed -> colors[OreColors.text]
                        else -> restingInk
                    }
                val caretColor =
                    when {
                        !rowEnabled -> colors[OreColors.disabledText]
                        isSelected || hovered -> colors[OreColors.text]
                        else -> colors[OreColors.mutedText]
                    }

                CompositionLocalProvider(LocalOreContentColor provides ink) {
                    Row(
                        Modifier.fillMaxWidth()
                            .heightIn(min = rowHeight)
                            .drawBehind {
                                if (rowFill.alpha > 0f) drawRect(rowFill)
                                if (indicatorBar != null) {
                                    val barW = 2.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                                    drawRect(indicatorBar, Offset.Zero, Size(barW, size.height))
                                }
                            }
                            .oreOutline(if (isFocused) colors[OreColors.focus] else null)
                            .semantics {
                                contentDescription = node.label
                                semanticsSelected = isSelected
                            }
                            .orePointerCursor(rowEnabled)
                            .clickable(interactions, indication = null, enabled = rowEnabled, role = Role.Button) {
                                pointerDriven = true
                                focus.requestFocus()
                                focusedId = node.id
                                onSelectionChange(node.id)
                                soundPlayer.play(sound)
                            }
                            .padding(
                                start = (6 + visibleDepth * 12).dp,
                                end = 6.dp,
                                top = 2.dp,
                                bottom = 2.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (!isLeaf) {
                            Box(
                                Modifier.size(10.dp)
                                    .orePointerCursor(rowEnabled)
                                    .clickable(
                                        indication = null,
                                        interactionSource = null,
                                        enabled = rowEnabled,
                                        role = Role.Button,
                                    ) {
                                        pointerDriven = true
                                        focus.requestFocus()
                                        focusedId = node.id
                                        onExpandedChange(node.id, !isExpanded)
                                        soundPlayer.play(sound)
                                    }
                                    .drawBehind {
                                        val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                                        if (isExpanded) {
                                            // Pixel-crisp 5×3 solid downward triangle (▼)
                                            val left = ((size.width - 5 * px) / 2f).roundToInt().toFloat()
                                            val top = ((size.height - 3 * px) / 2f).roundToInt().toFloat()
                                            drawRect(caretColor, Offset(left, top), Size(5 * px, px))
                                            drawRect(caretColor, Offset(left + px, top + px), Size(3 * px, px))
                                            drawRect(caretColor, Offset(left + 2 * px, top + 2 * px), Size(px, px))
                                        } else {
                                            // Pixel-crisp 3×5 solid rightward triangle (▶)
                                            val left = ((size.width - 3 * px) / 2f).roundToInt().toFloat()
                                            val top = ((size.height - 5 * px) / 2f).roundToInt().toFloat()
                                            drawRect(caretColor, Offset(left, top), Size(px, 5 * px))
                                            drawRect(caretColor, Offset(left + px, top + px), Size(px, 3 * px))
                                            drawRect(caretColor, Offset(left + 2 * px, top + 2 * px), Size(px, px))
                                        }
                                    }
                            )
                        } else {
                            // Reserve the disclosure caret slot so sibling leaves and branches share one text column.
                            Spacer(Modifier.size(10.dp))
                        }
                        if (nodeContent != null) nodeContent(node)
                        else OreText(node.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        OreScrollbar(list, Modifier.align(Alignment.CenterEnd).fillMaxHeight(), enabled, style = scrollbarStyle)
    }
}
