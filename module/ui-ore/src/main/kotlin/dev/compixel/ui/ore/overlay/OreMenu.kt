@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.overlay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconShadowColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Stable id and presentation belong to the caller; activation never implies a server-side operation.
 *
 * Set [dividerBefore] to `true` to insert a subtle 1 px group divider immediately above this item (ignored for the
 * first item in the menu).
 */
data class OreMenuItem(
    val id: String,
    val label: String,
    val enabled: Boolean = true,
    val checked: Boolean? = null,
    val icon: (@Composable () -> Unit)? = null,
    val shortcut: String? = null,
    val danger: Boolean = false,
    val dividerBefore: Boolean = false,
    val sound: SoundSpec? = null,
    val onClick: () -> Unit,
)

/**
 * Lightweight, flat floating popup menu sharing [OreTooltip]'s transient overlay language (flat surface, subtle 2 dp
 * rounding distinguishing temporary popups, whisper-thin 1 px hairline edge, single soft downward shadow) with clean
 * row anatomy: uniform background (no zebra striping), optional 1 px group dividers, consistent leading icon/check
 * alignment, and high-contrast solid [OreColors.danger] hover states on danger commands.
 *
 * Place inside the anchor's `Box`; a non-null [offset] opens at an anchor-local pointer position. By default
 * (`initialIndex = -1`), no row is pre-highlighted when the menu opens — items highlight on pointer hover or arrow-key
 * navigation, while checked choices (such as in [dev.compixel.ui.ore.selection.OreSelect]) are indicated by a checkmark
 * and a calm leading [OreColors.indicator] bar.
 */
@Composable
fun OreMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<OreMenuItem>,
    modifier: Modifier = Modifier,
    offset: DpOffset? = null,
    initialIndex: Int = -1,
    sound: SoundSpec = OreTheme.sounds[OreSounds.menu],
) {
    require(items.map { it.id }.toSet().size == items.size) { "Menu item ids must be unique" }
    if (!expanded) return
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val overlay = resolveOreFloatingOverlayColors(colors)
    val shadowPad = OreMenuShadowPad
    val corner = OreFloatingCorner
    val shape = RoundedCornerShape(corner)
    val height = with(density) { window.containerSize.height.toDp() }
    val width = with(density) { window.containerSize.width.toDp() }
    val availableWidth = (width - shadowPad * 2).coerceAtLeast(0.dp)
    val availableHeight = (height - shadowPad * 2).coerceAtLeast(0.dp)
    val point = offset?.let { with(density) { IntOffset(it.x.roundToPx(), it.y.roundToPx()) } }
    val gap = with(density) { 2.dp.roundToPx() }
    val shadowPadPx = with(density) { shadowPad.roundToPx() }
    val position = remember(point, gap, shadowPadPx) { OrePopupPosition(point, gap, shadowPadPx) }
    val soundPlayer = LocalSoundPlayer.current
    val list = rememberLazyListState()
    val showScrollbar by remember { derivedStateOf { list.canScrollForward || list.canScrollBackward } }
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val labelStyle = OreTheme.typography.label
    val captionStyle = OreTheme.typography.caption
    val hasLeading = remember(items) { items.any { it.checked != null || it.icon != null } }

    // Content-hugging default width so context menus stay compact and never leave dead whitespace.
    // Callers that pass Modifier.width(...) (such as OreSelect) naturally override this width.
    val desiredWidth =
        remember(items, hasLeading, labelStyle, captionStyle, density, metrics.scrollbarWidth) {
            val sample = items.take(64)
            val maxContentPx =
                sample.maxOfOrNull { item ->
                    val labelPx = measurer.measure(item.label, style = labelStyle, maxLines = 1).size.width
                    val shortcutPx =
                        item.shortcut?.let {
                            measurer.measure(it, style = captionStyle, maxLines = 1).size.width +
                                with(density) { 12.dp.roundToPx() }
                        } ?: 0
                    labelPx + shortcutPx
                } ?: 0
            val contentDp = with(density) { maxContentPx.toDp() }
            val chromeDp =
                16.dp + (if (hasLeading) 13.dp else 0.dp) + (if (items.size > 10) metrics.scrollbarWidth else 0.dp)
            (contentDp + chromeDp).coerceIn(72.dp, 176.dp)
        }

    var activeId by remember {
        mutableStateOf(items.getOrNull(initialIndex)?.takeIf { it.enabled }?.id)
    }
    var keyboardDriven by remember { mutableStateOf(initialIndex >= 0) }
    val active = items.indexOfFirst { it.id == activeId && it.enabled }
    LaunchedEffect(items.map { it.id to it.enabled }) {
        if (activeId != null && active < 0) activeId = null
    }
    LaunchedEffect(window.isWindowFocused) { if (!window.isWindowFocused) onDismissRequest() }

    fun activate(index: Int, keyboard: Boolean = false) {
        val item = items.getOrNull(index)?.takeIf { it.enabled } ?: return
        onDismissRequest()
        item.onClick()
        if (keyboard) soundPlayer.play(item.sound ?: sound)
    }

    Popup(position, onDismissRequest, properties = PopupProperties(focusable = true)) {
        OreOverlayBack(onDismissRequest)
        // Request focus only after the popup's own composition has attached the menu.
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        Box(Modifier.padding(shadowPad)) {
            Box(
                modifier
                    .widthIn(min = minOf(68.dp, availableWidth), max = minOf(200.dp, availableWidth))
                    .width(minOf(desiredWidth, availableWidth))
                    .heightIn(max = minOf(180.dp, availableHeight))
                    .drawBehind {
                        val r = corner.toPx()
                        drawOreFloatingShadow(r, overlay.darkScheme)
                        drawRoundRect(color = overlay.fill, cornerRadius = CornerRadius(r, r))
                    }
                    .clip(shape)
                    .drawWithContent {
                        drawContent()
                        drawOreFloatingHairline(overlay.hairline, corner.toPx())
                    }
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) false
                        else {
                            val enabledIndices = items.indices.filter { items[it].enabled }
                            val anchor =
                                if (active >= 0) active else items.indexOfFirst { it.checked == true && it.enabled }
                            val next =
                                when (event.key) {
                                    Key.DirectionDown ->
                                        if (anchor >= 0)
                                            enabledIndices.firstOrNull { it > anchor } ?: enabledIndices.firstOrNull()
                                        else enabledIndices.firstOrNull()
                                    Key.DirectionUp ->
                                        if (anchor >= 0)
                                            enabledIndices.lastOrNull { it < anchor } ?: enabledIndices.lastOrNull()
                                        else enabledIndices.lastOrNull()
                                    Key.MoveHome -> enabledIndices.firstOrNull()
                                    Key.MoveEnd -> enabledIndices.lastOrNull()
                                    else -> null
                                }
                            when {
                                next != null -> {
                                    keyboardDriven = true
                                    activeId = items[next].id
                                    scope.launch { list.scrollToItem(next) }
                                    true
                                }
                                event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Spacebar -> {
                                    val target = if (active >= 0) active else anchor
                                    if (target >= 0) activate(target, keyboard = true)
                                    true
                                }
                                event.key == Key.Tab -> {
                                    onDismissRequest()
                                    true
                                }
                                else -> false
                            }
                        }
                    }
                    .focusable()
            ) {
                LazyColumn(
                    Modifier.padding(vertical = 2.dp)
                        .padding(end = if (showScrollbar) metrics.scrollbarWidth else 0.dp),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                        Column(Modifier.fillMaxWidth()) {
                            if (item.dividerBefore && index > 0) {
                                Box(
                                    Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).drawBehind {
                                        val hPx = 1f
                                        val y = ((size.height - hPx) * 0.5f).coerceAtLeast(0f)
                                        drawRect(overlay.divider, Offset(0f, y), Size(size.width, hPx))
                                    }
                                )
                            }
                            OreMenuRow(
                                item = item,
                                active = index == active,
                                keyboardFocused = index == active && keyboardDriven,
                                hasLeading = hasLeading,
                                overlay = overlay,
                                minHeight = metrics.menuItemMinHeight,
                                labelStyle = labelStyle,
                                captionStyle = captionStyle,
                                onPointerEnter = {
                                    keyboardDriven = false
                                    activeId = if (item.enabled) item.id else null
                                },
                                onPointerExit = { if (!keyboardDriven && activeId == item.id) activeId = null },
                                sound = item.sound ?: sound,
                                onClick = { activate(index) },
                            )
                        }
                    }
                }
                if (showScrollbar) {
                    Box(Modifier.matchParentSize()) {
                        OreScrollbar(
                            list,
                            Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OreMenuRow(
    item: OreMenuItem,
    active: Boolean,
    keyboardFocused: Boolean,
    hasLeading: Boolean,
    overlay: OreFloatingOverlayColors,
    minHeight: Dp,
    labelStyle: TextStyle,
    captionStyle: TextStyle,
    onPointerEnter: () -> Unit,
    onPointerExit: () -> Unit,
    sound: SoundSpec,
    onClick: () -> Unit,
) {
    val colors = OreTheme.colors
    val soundPlayer = LocalSoundPlayer.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()

    val disabledColor =
        if (overlay.darkScheme) colors[OreColors.disabledText]
        else lerp(colors[OreColors.disabledText], overlay.fill, 0.32f)
    val dangerActive = item.enabled && active && item.danger

    val rowFill =
        when {
            !item.enabled -> Color.Transparent
            dangerActive && pressed -> colors[OreColors.dangerPressed]
            dangerActive -> colors[OreColors.danger]
            active && pressed ->
                if (overlay.darkScheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.11f)
            active -> if (overlay.darkScheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)
            item.checked == true -> colors[OreColors.indicator].copy(alpha = if (overlay.darkScheme) 0.12f else 0.10f)
            else -> Color.Transparent
        }

    val labelColor =
        when {
            !item.enabled -> disabledColor
            dangerActive -> colors[OreColors.onDanger]
            item.danger -> if (overlay.darkScheme) colors[OreColors.onDangerContainer] else colors[OreColors.danger]
            else -> colors[OreColors.text]
        }

    val iconColor =
        when {
            !item.enabled -> disabledColor
            dangerActive -> colors[OreColors.onDanger]
            item.danger -> labelColor
            item.checked == true -> colors[OreColors.indicator]
            active -> colors[OreColors.text]
            else ->
                if (overlay.darkScheme) colors[OreColors.mutedText]
                else lerp(colors[OreColors.mutedText], overlay.fill, 0.16f)
        }

    val shortcutColor =
        when {
            !item.enabled -> disabledColor
            dangerActive -> colors[OreColors.onDanger].copy(alpha = 0.82f)
            item.danger -> labelColor.copy(alpha = 0.78f)
            else ->
                if (overlay.darkScheme) colors[OreColors.mutedText]
                else lerp(colors[OreColors.mutedText], overlay.fill, 0.22f)
        }

    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = minHeight)
            .onPointerEvent(PointerEventType.Enter) { onPointerEnter() }
            .onPointerEvent(PointerEventType.Exit) { onPointerExit() }
            .drawBehind {
                if (rowFill.alpha > 0f) drawRect(rowFill)
                if (item.checked == true) {
                    val barW = (1.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                    val barColor =
                        when {
                            !item.enabled -> disabledColor
                            dangerActive -> colors[OreColors.onDanger]
                            else -> colors[OreColors.indicator]
                        }
                    drawRect(barColor, Offset.Zero, Size(barW, size.height))
                }
                if (keyboardFocused && item.enabled) {
                    val focusColor =
                        if (item.danger) colors[OreColors.onDanger].copy(alpha = 0.72f) else colors[OreColors.focus]
                    val stroke = 1f
                    drawRect(
                        color = focusColor,
                        topLeft = Offset(stroke * 0.5f, stroke * 0.5f),
                        size = Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f)),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .semantics { semanticsSelected = active }
            .orePointerCursor(item.enabled)
            .clickable(interactions, indication = null, enabled = item.enabled, role = Role.Button) {
                onClick()
                soundPlayer.play(sound)
            }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (hasLeading) {
            Box(Modifier.size(8.dp), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalOreContentColor provides iconColor,
                    LocalOreIconShadowColor provides Color.Transparent,
                    LocalOreIconSize provides 8.dp,
                ) {
                    when {
                        item.checked == true -> OreIcon(OreGlyph.Checkmark, Modifier.size(7.dp))
                        item.checked == null && item.icon != null -> item.icon.invoke()
                    }
                }
            }
        }
        OreText(
            item.label,
            Modifier.weight(1f),
            color = labelColor,
            style = labelStyle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.shortcut != null) {
            OreText(item.shortcut, style = captionStyle, color = shortcutColor)
        }
    }
}
