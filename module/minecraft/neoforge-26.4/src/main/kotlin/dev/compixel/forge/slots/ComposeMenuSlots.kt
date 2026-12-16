package dev.compixel.forge.slots

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import dev.compixel.forge.drawing.NativeRefresh
import dev.compixel.forge.item.ItemIcon
import dev.compixel.forge.item.MinecraftItemIcon
import dev.compixel.host.ScreenMetrics
import dev.compixel.host.internal.NativeInputRegions
import dev.compixel.host.internal.OverlayInput
import dev.compixel.slots.*
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.inventory.OreSlotAmountSize
import dev.compixel.ui.ore.theme.OreTheme
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.resources.Identifier
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

data class MenuSlotVisual(
    val icon: ItemIcon? = null,
    /** The formatted count to display at every slot width, or an empty string to hide it. */
    val amount: String = "",
    val marked: Boolean = false,
)

/**
 * What a slot shows, for drawing it yourself with [ComposeMenuSlots.Slot]: the adapter's [MenuSlotVisual] values and
 * the slot's interaction state.
 */
@Immutable
data class MenuSlotState(
    val icon: ItemIcon?,
    /** The formatted count, including any active drag preview. */
    val amount: String,
    /** Whether the adapter marked the slot, for example as a filter. */
    val marked: Boolean,
    /**
     * The slot targeted by the pointer (including during a drag) or by vanilla keyboard navigation. Disabled slot
     * interactions suppress both highlights.
     */
    val hovered: Boolean,
)

data class MenuSlotBounds(val left: Double, val top: Double, val right: Double, val bottom: Double)

internal fun MenuSlotBounds.contains(x: Double, y: Double) = x >= left && x < right && y >= top && y < bottom

/** Mouse events use rounded GUI dimensions; native rendering uses the exact GUI scale. */
internal fun menuInputBounds(pixels: Rect, metrics: ScreenMetrics) =
    MenuSlotBounds(
        metrics.inputX(pixels.left),
        metrics.inputY(pixels.top),
        metrics.inputX(pixels.right),
        metrics.inputY(pixels.bottom),
    )

internal fun menuRenderBounds(pixels: Rect, metrics: ScreenMetrics) =
    MenuSlotBounds(
        metrics.renderCoordinate(pixels.left.toDouble()),
        metrics.renderCoordinate(pixels.top.toDouble()),
        metrics.renderCoordinate(pixels.right.toDouble()),
        metrics.renderCoordinate(pixels.bottom.toDouble()),
    )

/** Public game-thread extension point for item/resource snapshots and the consumer's existing protocol. */
interface MenuSlotAdapter {
    /** Formats numeric drag previews. Text supplied in [MenuSlotVisual.amount] passes through unchanged. */
    val amountFormatter: SlotAmountFormatter
        get() = SlotAmountFormatter.Default

    fun visual(slot: Slot, previous: MenuSlotVisual?): MenuSlotVisual

    fun behavior(slot: Slot?): SlotBehavior = SlotBehavior.standard()

    fun canDragTo(slot: Slot): Boolean = true

    fun execute(slotId: Int, button: Int, type: ContainerInput)

    fun localAction(slot: Slot?, action: SlotIntent.Local) {}

    fun tooltip(graphics: GuiGraphicsExtractor, slot: Slot, x: Int, y: Int) {
        if (!slot.item.isEmpty) graphics.setTooltipForNextFrame(Minecraft.getInstance().font, slot.item, x, y)
    }
}

/** Default adapter for any ordinary vanilla-backed menu. It owns only immutable icon caches. */
open class VanillaMenuSlotAdapter
@JvmOverloads
constructor(
    private val menu: AbstractContainerMenu,
    override val amountFormatter: SlotAmountFormatter = SlotAmountFormatter.Default,
) : MenuSlotAdapter {
    private val stacks = mutableMapOf<Int, ItemStack>()
    private val emptyIcons = mutableMapOf<Int, Pair<Identifier, ItemIcon>>()

    /** Empty armor/offhand and consumer template slots retain the native slot's atlas hint. */
    protected fun emptyIcon(slot: Slot): ItemIcon? {
        val sprite =
            slot.noItemIcon
                ?: run {
                    emptyIcons.remove(slot.index)
                    return null
                }
        emptyIcons[slot.index]
            ?.takeIf { it.first == sprite }
            ?.let {
                return it.second
            }
        val icon =
            ItemIcon.drawn(
                "slot:$sprite",
                { graphics ->
                    graphics.blitSprite(
                        net.minecraft.client.gui.GuiPipeline.TEXTURED,
                        sprite,
                        0,
                        0,
                        16,
                        16,
                    )
                },
                NativeRefresh.STATIC,
            )
        emptyIcons[slot.index] = sprite to icon
        return icon
    }

    override fun visual(slot: Slot, previous: MenuSlotVisual?): MenuSlotVisual {
        val stack = slot.item
        if (stack.isEmpty) {
            stacks.remove(slot.index)
            return MenuSlotVisual(icon = emptyIcon(slot))
        }
        val old = stacks[slot.index] ?: ItemStack.EMPTY
        if (previous != null && ItemStack.matches(old, stack)) return previous
        val copy = stack.copy()
        stacks[slot.index] = copy
        val amount = if (copy.count > 1) amountFormatter.format(copy.count.toLong()) else ""
        if (previous?.icon != null && ItemStack.isSameItemSameComponents(old, copy))
            return previous.copy(amount = amount)
        return MenuSlotVisual(ItemIcon.snapshot(copy.copyWithCount(1)), amount)
    }

    override fun execute(slotId: Int, button: Int, type: ContainerInput) {
        if ((menu as? dev.compixel.forge.sync.SyncedMenu)?.menuSync()?.isSendingAction() == true) return
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (player.containerMenu === menu)
            mc.gameMode?.handleContainerInput(menu.containerId, slotId, button, type, player)
    }
}

/**
 * A menu's slots in Compose content: where the content lays a slot out is the slot's hit region, and each frame shows
 * the stacks of the slots it laid out. Everything runs on the client thread.
 */
class ComposeMenuSlots<M : AbstractContainerMenu>(
    val menu: M,
    val adapter: MenuSlotAdapter = VanillaMenuSlotAdapter(menu),
) : AutoCloseable {
    private val owner = Thread.currentThread()
    private val slotCount = menu.slots.size
    // Where the content laid each slot out, with the composable that owns the entry.
    private val layout = linkedMapOf<Int, Pair<Any, Rect>>()
    // Set when the layout placed, moved or removed a slot, until refresh has read the slots it shows now.
    private var layoutChanged = false
    private var visible: Map<Int, Rect>? = null
    private var area: Rect? = null
    internal val inputRegions = NativeInputRegions()
    private var blocked = false
    internal var overlayInput: OverlayInput? = null
    internal val coveredByOverlay: Boolean
        get() = overlayInput?.let { it.modal || (!pointerX.isNaN() && it.covers(pointerX, pointerY)) } == true

    // One cell per slot the content composes: the adapter's visual, and what the content shows for it, the same but
    // for drag previews. Each cell is a state of its own, so a slot whose stack changes recomposes alone.
    private class Cell {
        var visual: MenuSlotVisual? = null
        var users = 0
        var shown by mutableStateOf(MenuSlotVisual())
    }

    private val cells = HashMap<Int, Cell>()
    private var metrics = ScreenMetrics(1, 1, 1, 1, 1f, 1f)
    private var cursor = ItemStack.EMPTY
    private var cursorIcon: ItemIcon? = null
    private var closed = false
    private var dragSlots: Set<Slot> = emptySet()
    private var quickCraftingType = 0
    private var hoveredSlot by mutableStateOf(-1)
    private var keyboardSlot: Int? = null

    internal fun keyboardFocus(slotId: Int?) {
        if (keyboardSlot == slotId) return
        keyboardSlot = slotId
        updateHovered()
    }

    // The pointer's last position. Slots that move under a still pointer change which slot it hovers, so refresh
    // recomputes the hovered slot from it.
    private var pointerX = Double.NaN
    private var pointerY = Double.NaN

    // The visible slots' clipped bounds, empty once the menu closed.
    private val currentLayout: Map<Int, Rect>
        get() =
            if (closed) emptyMap()
            else
                visible
                    ?: layout
                        .mapValues { it.value.second }
                        .filterValues { it.width > 0 && it.height > 0 }
                        .also { visible = it }

    private fun layoutMoved() {
        layoutChanged = true
        visible = null
    }

    val interactionsEnabled
        get() = !blocked && overlayInput?.modal != true

    val visibleSlotIds: Set<Int>
        get() = currentLayout.keys

    @Composable
    fun Interaction(enabled: Boolean = true) {
        SideEffect {
            if (blocked == enabled) {
                blocked = !enabled
                layoutChanged = true
            }
        }
    }

    fun areaModifier(): Modifier = Modifier.onGloballyPositioned { area = it.boundsInRoot() }

    /**
     * A slot in Ore's look: its frame, item icon and optional amount (controlled by [showAmount]), lit while the slot
     * is [MenuSlotState.hovered]. [overlay] draws above that look across the slot's bounds, for example a hover mark of
     * your own. Use [OreSlotAmountSize.Compact] for grids with longer storage labels. [contentModifier] sizes the icon
     * independently of the frame and count. Use `Modifier.fillMaxSize()` to fill the well of an enlarged slot.
     */
    // The JVM name keeps it apart from the overload that draws its own content.
    @JvmName("OreLookSlot")
    @Composable
    fun Slot(
        slotId: Int,
        modifier: Modifier = Modifier,
        showAmount: Boolean = true,
        amountSize: OreSlotAmountSize = OreSlotAmountSize.Normal,
        contentModifier: Modifier = Modifier.size(OreTheme.metrics.slotCellSize),
        overlay: (@Composable BoxScope.(MenuSlotState) -> Unit)? = null,
    ) {
        val region = slotRegion(slotId)
        val state = state(slotId)
        // The slot fills a size given by modifier and otherwise keeps Ore's minimum size.
        if (overlay == null) {
            OreSlot(
                modifier = modifier.then(region),
                marked = state.marked,
                highlighted = state.hovered,
                contentModifier = contentModifier,
                amount = if (showAmount) state.amount else "",
                amountSize = amountSize,
            ) {
                state.icon?.let { MinecraftItemIcon(it, Modifier.fillMaxSize()) }
            }
        } else {
            Box(modifier.then(region), propagateMinConstraints = true) {
                OreSlot(
                    marked = state.marked,
                    highlighted = state.hovered,
                    contentModifier = contentModifier,
                    amount = if (showAmount) state.amount else "",
                    amountSize = amountSize,
                ) {
                    state.icon?.let { MinecraftItemIcon(it, Modifier.fillMaxSize()) }
                }
                Box(Modifier.matchParentSize()) { overlay(state) }
            }
        }
    }

    /**
     * A slot that draws itself: [content] gets what the slot shows and fills the bounds that [modifier] gives the slot,
     * for example `Modifier.size(18.dp)`. Clicks, drags, quick moves and tooltips work as for a slot in Ore's look.
     * Draw the item with [MinecraftItemIcon].
     */
    @Composable
    fun Slot(slotId: Int, modifier: Modifier = Modifier, content: @Composable BoxScope.(MenuSlotState) -> Unit) {
        val region = slotRegion(slotId)
        val state = state(slotId)
        Box(modifier.then(region)) { content(state) }
    }

    // Read during composition, so a slot recomposes when its visual changes or it gains or loses the hover; the
    // pointer moving between two other slots does not recompose it.
    @Composable
    private fun state(slotId: Int): MenuSlotState {
        val hovered by remember(slotId) { derivedStateOf { hoveredSlot == slotId } }
        // The slot is read as it composes, so its first layout already shows its stack.
        val cell = remember(slotId) { retain(slotId) }
        DisposableEffect(slotId) { onDispose { release(slotId, cell) } }
        val visual = cell.shown
        return MenuSlotState(visual.icon, visual.amount, visual.marked, hovered)
    }

    // A slot that enters the composition reads its stack at once; one already composed elsewhere shares its cell.
    private fun retain(slotId: Int): Cell {
        require(slotId >= 0 && slotId < slotCount)
        val cell = cells.getOrPut(slotId) { Cell() }
        if (cell.users++ == 0 && !closed) show(slotId, cell)
        return cell
    }

    private fun release(slotId: Int, cell: Cell) {
        if (--cell.users == 0 && cells[slotId] === cell) cells.remove(slotId)
    }

    // Reads the slot into its cell; true when that changed what the content shows.
    private fun show(slotId: Int, cell: Cell): Boolean {
        val slot = menu.slots[slotId]
        val visual = adapter.visual(slot, cell.visual)
        cell.visual = visual
        val preview =
            if (slot in dragSlots && dragSlots.size > 1) {
                visual.copy(
                    icon = if (slot.item.isEmpty) cursorIcon else visual.icon,
                    amount = adapter.amountFormatter.format(previewAmount(slot).toLong()),
                )
            } else visual
        if (cell.shown == preview) return false
        cell.shown = preview
        return true
    }

    // Registers where the slot is laid out as its hit region, and leaves a focused text field when it is pressed.
    @Composable
    private fun slotRegion(slotId: Int): Modifier {
        require(slotId >= 0 && slotId < slotCount)
        val token = remember(slotId) { Any() }
        DisposableEffect(slotId) {
            onDispose {
                if (layout[slotId]?.first === token) {
                    layout.remove(slotId)
                    layoutMoved()
                }
            }
        }
        return Modifier.onGloballyPositioned { position ->
                val bounds = position.boundsInRoot()
                if (layout[slotId] != (token to bounds)) {
                    layout[slotId] = token to bounds
                    layoutMoved()
                }
            }
            .then(inputRegions.modifier(slotId))
    }

    internal fun viewport(metrics: ScreenMetrics) {
        checkOwner()
        if (this.metrics != metrics) reset()
        this.metrics = metrics
    }

    private fun point(x: Double, y: Double) = Offset(metrics.pixelX(x), metrics.pixelY(y))

    internal fun renderPoint(x: Double, y: Double): Offset =
        Offset(metrics.renderCoordinate(metrics.pixelX(x)), metrics.renderCoordinate(metrics.pixelY(y)))

    internal fun renderBounds(slotId: Int): MenuSlotBounds? =
        currentLayout[slotId]?.let { menuRenderBounds(it, metrics) }

    internal fun renderAreaBounds(): MenuSlotBounds? = area?.let { menuRenderBounds(it, metrics) }

    fun slotAt(x: Double, y: Double): Int =
        currentLayout.entries.firstOrNull { it.value.contains(point(x, y)) }?.key ?: -1

    /** Clipped visible bounds in Minecraft GUI units, for integrations and input/accessibility hosts. */
    fun bounds(slotId: Int): MenuSlotBounds? =
        currentLayout[slotId]?.let {
            menuInputBounds(it, metrics)
        }

    fun areaBounds(): MenuSlotBounds? = area?.let { menuInputBounds(it, metrics) }

    internal fun clearPointer() = move(Double.NaN, Double.NaN)

    internal fun move(x: Double, y: Double) {
        checkOwner()
        keyboardSlot = null
        pointerX = x
        pointerY = y
        updateHovered()
    }

    // Keyboard navigation takes priority over a stationary pointer.
    private var hoverBlocked = false

    private fun updateHovered(): Boolean {
        hoverBlocked = coveredByOverlay
        val hovered =
            when {
                blocked || hoverBlocked -> -1
                keyboardSlot != null -> keyboardSlot?.takeIf { it in currentLayout } ?: -1
                pointerX.isNaN() -> -1
                else -> slotAt(pointerX, pointerY)
            }
        if (hovered == hoveredSlot) return false
        hoveredSlot = hovered
        return true
    }

    internal fun reset() {
        dragSlots = emptySet()
    }

    internal fun nativeInteraction(type: Int, slots: Set<Slot>) {
        quickCraftingType = type
        dragSlots = slots
    }

    /** Also useful for keyboard bindings. Honors the same policy and executor as pointer gestures. */
    fun click(slotId: Int, button: Int, type: ContainerInput) {
        checkOwner()
        if (
            closed ||
                !interactionsEnabled ||
                Minecraft.getInstance().player?.containerMenu !== menu ||
                slotId != -999 && slotId !in 0 until slotCount
        )
            return
        NativeSlotClicks.dispatch(
            slotId,
            button,
            type,
            adapter.behavior(menu.slots.getOrNull(slotId)),
            adapter::execute,
        ) { action ->
            adapter.localAction(menu.slots.getOrNull(slotId), action)
        }
    }

    /** After a frame's layout: shows the slots it placed or moved; true when that changed what the content shows. */
    internal fun refreshAfterLayout(): Boolean =
        if (layoutChanged) refresh() else hoverBlocked != coveredByOverlay && updateHovered()

    /** Shows the visible slots' current stacks; true when that changed what the content shows. */
    internal fun refresh(): Boolean {
        checkOwner()
        if (closed) return false
        val moved = layoutChanged
        layoutChanged = false
        val currentLayout = currentLayout
        val hoverMoved = moved && updateHovered()
        val carried = menu.carried
        if (!ItemStack.isSameItemSameComponents(cursor, carried)) {
            cursor = carried.copy()
            cursorIcon = if (carried.isEmpty) null else ItemIcon.snapshot(carried.copyWithCount(1))
        }
        var changed = false
        // Slots composed outside the visible area keep what they read as they composed, until the layout shows them.
        for (id in currentLayout.keys) {
            val cell = cells[id] ?: continue
            if (show(id, cell)) changed = true
        }
        return changed || hoverMoved
    }

    private fun previewAmount(slot: Slot): Int {
        val carried = menu.carried
        val added = AbstractContainerMenu.getQuickCraftPlaceCount(dragSlots.size, quickCraftingType, carried)
        return minOf(slot.getMaxStackSize(carried), carried.maxStackSize, slot.item.count + added)
    }

    internal fun overlay(graphics: GuiGraphicsExtractor, x: Int, y: Int, drawCursor: Boolean = true) {
        if (blocked || coveredByOverlay || overlayInput?.covers(x.toDouble(), y.toDouble()) == true) return
        val mc = Minecraft.getInstance()
        val carried = menu.carried
        if (!carried.isEmpty) {
            if (!drawCursor) return
            val used =
                if (dragSlots.size > 1)
                    dragSlots.sumOf { slot -> (previewAmount(slot) - slot.item.count).coerceAtLeast(0) }
                else 0
            val remaining = (carried.count - used).coerceAtLeast(0)
            if (remaining > 0) {
                val image = carried.copyWithCount(remaining)
                graphics.nextStratum()
                graphics.item(image, x - 8, y - 8)
                graphics.itemDecorations(mc.font, image, x - 8, y - 8)
            }
        } else {
            val focused = keyboardSlot
            val anchor = focused?.let(::bounds)
            if (focused == null && (x < 0 || y < 0)) return
            val px = anchor?.right ?: pointerX.takeUnless { it.isNaN() } ?: x.toDouble()
            val py = anchor?.top ?: pointerY.takeUnless { it.isNaN() } ?: y.toDouble()
            val id = focused ?: slotAt(px, py)
            if (id !in currentLayout) return
            val rendered = renderPoint(px, py)
            menu.slots.getOrNull(id)?.let {
                adapter.tooltip(
                    graphics,
                    it,
                    kotlin.math.round(rendered.x).toInt(),
                    kotlin.math.round(rendered.y).toInt(),
                )
            }
        }
    }

    override fun close() {
        checkOwner()
        closed = true
        overlayInput = null
        reset()
        cursorIcon = null
        layout.clear()
        visible = null
        area = null
        for (cell in cells.values) {
            cell.visual = null
            cell.shown = MenuSlotVisual()
        }
    }

    /** The menu closed: stop reading it, while the content can still draw the slots it showed last until [close]. */
    internal fun freeze() {
        checkOwner()
        closed = true
        overlayInput = null
        reset()
        layout.clear()
        visible = null
        area = null
    }

    private fun checkOwner() {
        check(Thread.currentThread() === owner) { "Menu slots belong to the client thread that created them" }
    }
}
