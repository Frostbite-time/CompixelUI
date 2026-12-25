package dev.compixel.forge

import androidx.compose.runtime.Composable
import dev.compixel.forge.drawing.NativeDrawingOptions
import dev.compixel.forge.input.toMouseButton
import dev.compixel.forge.item.NativeItemOptions
import dev.compixel.forge.slots.ComposeMenuSlots
import dev.compixel.forge.slots.ComposeSlotWidget
import dev.compixel.forge.slots.SlotBehaviorScreen
import dev.compixel.forge.slots.syncBounds
import dev.compixel.forge.theme.ColorEditorScreen
import dev.compixel.host.GameThread
import dev.compixel.host.UiStateBinding
import dev.compixel.host.gameState
import dev.compixel.host.internal.overlays
import dev.compixel.slots.SlotBehavior
import dev.compixel.slots.SlotIntent
import dev.compixel.ui.UiDesign
import dev.compixel.ui.ore.theme.OreDesign
import kotlin.math.*
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.gui.components.inventory.SlotGroup
import net.minecraft.client.gui.components.inventory.SlotWidget
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.PreeditEvent // IME
import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot

/**
 * Compose layout/drawing inside the native container lifecycle, with replaceable inventory behavior. A subclass draws
 * its [Content] with the slots, reads the menu and the game with [gameState], whose read blocks run on the game thread,
 * and changes them with tasks it posts to [gameThread].
 *
 * Tasks queued while Compose handles an input event run before the event returns, as vanilla widgets act inside their
 * input handlers, and the game state refreshes before it returns; those queued at other times run at the next tick. The
 * content reads each game state immediately when it first composes, then at its interval and after tasks ran. A screen
 * that only covers this one while the menu stays open, such as a recipe viewer, leaves its content as it was until it
 * shows again and refreshes. When the content uses ScreenTransition, closing gives the player control back at once
 * while the content plays its exit above the game.
 */
abstract class ComposeInventoryScreen<M : AbstractContainerMenu>(
    protected val container: M,
    title: Component,
    val inventory: ComposeMenuSlots<M> = ComposeMenuSlots(container),
    nativeItemOptions: NativeItemOptions = NativeItemOptions(cacheCapacity = 256),
    nativeDrawingOptions: NativeDrawingOptions = NativeDrawingOptions(),
    design: UiDesign = OreDesign(),
    minimumUiDensity: Float = 1f,
) : SlotBehaviorScreen<M>(container, checkNotNull(Minecraft.getInstance().player).inventory, title) {
    /** The content's game state, opened and closed with each Compose session. */
    internal val contentState = UiStateBinding()
    internal val layer =
        ComposeLayer(
            guiUnitsPerDp = ::guiUnitsPerDp,
            nativeItemOptions = nativeItemOptions,
            minimumUiDensity = minimumUiDensity,
            nativeDrawingOptions = nativeDrawingOptions,
            design = design,
            windowFocused = { isUiWindowFocused() },
            screen = this,
            prepareFrameContent = { inventory.refreshAfterLayout() },
            contentState = contentState,
            closeHost = ::onClose,
            openColorEditor = { Minecraft.getInstance().gui.setScreen(ColorEditorScreen(this, design)) },
            onOpenUri = ::openUri,
        ) {
            Content(inventory)
        }
    // Set by onClose: the player's own inventory menu stays the open menu after its screen closes.
    private var closing = false
    private var menuEnded = false
    internal val session
        get() = layer.session

    val hasTextInputFocus
        get() = layer.hasTextInputFocus || (focused as? EditBox)?.canConsumeInput() == true

    val rendererStatistics
        get() = layer.rendererStatistics

    val nativeDrawingStatistics
        get() = layer.nativeDrawingStatistics

    val nativeItemStatistics
        get() = layer.nativeItemStatistics

    val frameProfiler
        get() = layer.frameProfiler

    private val nativePressButtons = LinkedHashSet<Int>()
    private var selectionKey: Int? = null
    private var nativeCapture: GuiEventListener? = null
    private var duringDrag = false
    private var pointerEvent: MouseButtonEvent? = null
    private val slotWidgets by lazy {
        container.slots.map { ComposeSlotWidget(it, Minecraft.getInstance(), imageWidth) }
    }

    override fun updateSlotWidgets() {
        setSlotWidgets(slotWidgets)
    }

    // Vanilla normally polls the window cursor. A dispatched press, drag or release already has exact coordinates.
    private inline fun withPointer(event: MouseButtonEvent, action: () -> Boolean): Boolean {
        val previous = pointerEvent
        pointerEvent = event
        return try {
            action()
        } finally {
            pointerEvent = previous
        }
    }

    override fun getFocusedSlotWidget(): SlotWidget? {
        if (!inventory.interactionsEnabled || sendingAction()) return null
        return super.getFocusedSlotWidget()?.takeIf { it.isActive }
    }

    override fun getHoveredSlot(): SlotWidget? {
        if (!inventory.interactionsEnabled || inventory.coveredByOverlay || sendingAction()) return null
        val event = pointerEvent ?: return super.getHoveredSlot()
        val widget = slotWidgets.getOrNull(inventory.slotAt(event.x(), event.y())) ?: return null
        if (!widget.isActive || duringDrag && !inventory.adapter.canDragTo(widget.slot())) return null
        return widget
    }

    /**
     * The content, composed again only when state it reads changes. Read the menu and the game through [gameState] and
     * change them through [gameThread], and otherwise use [slots] and immutable values prepared during construction:
     * never read game objects such as the menu here.
     */
    @Composable protected abstract fun Content(slots: ComposeMenuSlots<M>)

    /**
     * Closes the screen on the game thread, as [onClose] does: before the input event during which it was called
     * returns, otherwise at the next tick. Call it on the game thread, for example from a close button in the content.
     */
    protected fun requestClose() = layer.requestClose()

    /**
     * Runs the content's tasks on the game thread: before the input event that queued them returns, otherwise at the
     * next tick, and the game state refreshes after them. False while the screen is not shown or 64 tasks are waiting.
     *
     * For example: `onClick = { gameThread.post { container.clearGrid() } }`.
     */
    val gameThread: GameThread
        get() = contentState.gameThread

    /**
     * Runs once on the game thread after the screen has closed for good and let go of its menu, for example to save
     * what the player entered. A screen that only covers this one, such as a recipe viewer, does not end it; the menu
     * closing while it covers this one does.
     */
    protected open fun menuClosed() {}

    protected open fun inventoryTick() {}

    protected open fun isUiWindowFocused() = Minecraft.getInstance().isWindowActive

    /**
     * GUI units per Compose dp for the current window framebuffer size and Minecraft [guiScale].
     *
     * Defaults to `1f` (matching vanilla Minecraft's GUI scale). Must return a finite positive value. Override to adapt
     * scale dynamically, for example stepping down one integer scale while keeping density at least `1`: `if
     * (guiScale > 1) (guiScale - 1f) / guiScale else 1f`.
     */
    protected open fun guiUnitsPerDp(framebufferWidth: Int, framebufferHeight: Int, guiScale: Int): Float = 1f

    /**
     * Handles external URIs requested via Compose's `LocalUriHandler` after input handling completes. Defaults to
     * validating `http`/`https` URLs and delegating to Minecraft's `Blaze3D.openUri`. Override to customize
     * confirmation dialogs or handle custom URI schemes.
     */
    protected open fun openUri(uri: String) = MinecraftUriHandler.openUri(uri)

    final override fun containerTick() {
        layer.tick()
        inventoryTick()
        inventory.refresh()
        layer.tickContent()
    }

    override fun slotBehavior(slot: Slot?): SlotBehavior = inventory.adapter.behavior(slot)

    override fun localSlotAction(slot: Slot?, action: SlotIntent.Local) = inventory.adapter.localAction(slot, action)

    override fun executeInventoryClick(slotId: Int, button: Int, type: ContainerInput) {
        if (
            Minecraft.getInstance().player?.containerMenu === container &&
                inventory.interactionsEnabled &&
                !sendingAction()
        )
            inventory.adapter.execute(slotId, button, type)
    }

    override fun slotAt(x: Double, y: Double): Slot? =
        if (inventory.interactionsEnabled) container.slots.getOrNull(inventory.slotAt(x, y))?.takeIf { it.isActive }
        else null

    override fun init() {
        cancelInteraction()
        // The pointer may have moved on a covering screen or the GUI scale may have changed.
        inventory.overlayInput = layer.overlays
        inventory.clearPointer()
        CoveredScreens.remove(this)
        ScreenExits.reclaim(layer)
        super.init()
        layer.open(width, height)
        updateViewport()
        // Lay out now, so initialization hooks already see the Compose container area.
        layer.layout()
        updateSlotCoordinates()
    }

    private fun updateViewport() {
        inventory.viewport(layer.currentMetrics(width, height))
    }

    private fun cancelInteraction() {
        nativePressButtons.clear()
        selectionKey = null
        isQuickCrafting = false
        quickCraftSlots.clear()
        cancelSlotClickCapture()
        inventory.reset()
    }

    private fun mirrorDrag() {
        inventory.nativeInteraction(
            quickCraftingType,
            if (isQuickCrafting) quickCraftSlots.mapTo(linkedSetOf()) { it.slot() } else emptySet(),
        )
    }

    // Keep vanilla's deferred subtitles and supply slot geometry even when a caller skips ScreenEvent.Render.Pre.
    override fun extractBackground(graphics: GuiGraphicsExtractor) {
        Minecraft.getInstance().gui.hud.extractDeferredSubtitles()
        if (!layer.framePrepared) prepareFrame()
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor) {
        if (!layer.framePrepared) prepareFrame()
        layer.render(graphics, width, height)
        // Preserve native extraction hooks used by recipe overlays and other container integrations.
        super.extractRenderState(graphics)
        inventory.overlay(graphics, graphics.mouseX(), graphics.mouseY(), drawCursor = false)
    }

    internal fun renderOverlay(graphics: GuiGraphicsExtractor) = layer.renderOverlay(graphics)

    internal fun prepareFrame() {
        updateViewport()
        if (!isUiWindowFocused() || !inventory.interactionsEnabled || sendingAction()) cancelInteraction()
        mirrorDrag()
        inventory.keyboardFocus(focusedSlotWidget?.slot()?.index)
        inventory.refresh()
        layer.prepare(width, height)
        updateSlotCoordinates()
    }

    private fun updateSlotCoordinates() {
        inventory.renderAreaBounds()?.let { bounds ->
            leftPos = floor(bounds.left).toInt()
            topPos = floor(bounds.top).toInt()
            imageWidth = ceil(bounds.right - bounds.left).toInt()
            imageHeight = ceil(bounds.bottom - bounds.top).toInt()
        }
        val enabled = inventory.interactionsEnabled && !sendingAction()
        for (widget in slotWidgets) {
            val slot = widget.slot()
            val bounds = inventory.renderBounds(slot.index)
            if (bounds == null) {
                slot.x = -10000
                slot.y = -10000
            } else {
                slot.x = ((bounds.left + bounds.right) / 2 - leftPos - 8).roundToInt()
                slot.y = ((bounds.top + bounds.bottom) / 2 - topPos - 8).roundToInt()
            }
            widget.place(if (enabled) inventory.bounds(slot.index) else null)
        }
        for (child in children()) if (child is SlotGroup) child.syncBounds()
        val target = (focused as? SlotGroup)?.focused as? SlotWidget
        if (target != null && !target.isActive) {
            clearFocus()
            inventory.keyboardFocus(null)
            cancelInteraction()
        }
        if (!enabled || quickCraftSlots.any { !it.isActive }) cancelInteraction()
    }

    // Keep vanilla's extractSlots: it validates the drag set before extracting our non-drawing widgets.
    override fun extractLabels(graphics: GuiGraphicsExtractor) {}

    override fun extractCarriedItem(graphics: GuiGraphicsExtractor) {
        if (focusedSlotWidget != null) {
            super.extractCarriedItem(graphics)
            return
        }
        val mouseX = graphics.mouseX()
        val mouseY = graphics.mouseY()
        val rendered = inventory.renderPoint(mouseX.toDouble(), mouseY.toDouble())
        graphics.pose().pushMatrix()
        try {
            graphics.pose().translate(rendered.x - mouseX, rendered.y - mouseY)
            super.extractCarriedItem(graphics)
        } finally {
            graphics.pose().popMatrix()
        }
    }

    override fun hasClickedOutside(mouseX: Double, mouseY: Double): Boolean {
        val bounds = inventory.areaBounds() ?: return super.hasClickedOutside(mouseX, mouseY)
        return mouseX < bounds.left || mouseX >= bounds.right || mouseY < bounds.top || mouseY >= bounds.bottom
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (layer.overlays.press(event.x(), event.y(), event.button().toMouseButton())) return true
        val x = event.x()
        val y = event.y()
        val button = event.button()
        for (child in children().asReversed()) if (child !is SlotGroup && child.mouseClicked(event, doubleClick)) {
            nativeCapture = child
            setFocused(child)
            return true
        }
        if (focused.isNativeWidget) setFocused(null)
        if (selectionKey != null) cancelInteraction()
        inventory.move(x, y)
        val area = inventory.areaBounds()
        val outside = area != null && (x < area.left || x >= area.right || y < area.top || y >= area.bottom)
        val press = !sendingAction() && inventory.interactionsEnabled && (slotAt(x, y) != null || outside)
        if (press) nativePressButtons += button
        val handled = if (press) withPointer(event) { super.mouseClicked(event, doubleClick) } else false
        val ui = layer.press(x, y, button)
        mirrorDrag()
        inventory.refresh()
        return layer.handled(ui) || handled
    }

    override fun mouseMoved(x: Double, y: Double) {
        inventory.move(x, y)
        val ui = layer.move(x, y)
        super.mouseMoved(x, y)
        layer.handled(ui)
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        if (layer.overlays.drag(event.x(), event.y())) return true
        nativeCapture?.let {
            return it.mouseDragged(event, dx, dy)
        }
        val handled =
            if (event.button() in nativePressButtons && inventory.interactionsEnabled && !sendingAction()) {
                duringDrag = true
                try {
                    withPointer(event) { super.mouseDragged(event, dx, dy) }
                } finally {
                    duringDrag = false
                }
            } else false
        mirrorDrag()
        inventory.refresh()
        // The hovered slot follows the pointer while a button is held, as it does when the pointer moves.
        inventory.move(event.x(), event.y())
        return layer.handled(layer.move(event.x(), event.y())) || handled
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (layer.overlays.release(event.x(), event.y(), event.button().toMouseButton())) return true
        nativeCapture?.let {
            nativeCapture = null
            it.mouseReleased(event)
            return true
        }
        val pressed = nativePressButtons.remove(event.button())
        val handled =
            if (pressed && inventory.interactionsEnabled && !sendingAction())
                withPointer(event) { super.mouseReleased(event) }
            else false
        mirrorDrag()
        inventory.refresh()
        return layer.handled(layer.release(event.x(), event.y(), event.button())) || handled
    }

    override fun mouseScrolled(x: Double, y: Double, sx: Double, sy: Double): Boolean {
        if (layer.overlays.scroll(x, y, sx, sy)) return true
        for (child in children().asReversed()) if (
            child !is SlotGroup && child.isMouseOver(x, y) && child.mouseScrolled(x, y, sx, sy)
        )
            return true
        cancelInteraction()
        if (super.mouseScrolled(x, y, sx, sy)) return true
        return inventory.inputRegions.scroll(layer, x, y, sx, sy) { id ->
            !sendingAction() && slotAt(x, y)?.index == id
        }
    }

    // Every handler reports real consumption, so keys and text that nothing uses reach the Post events.
    override fun keyPressed(event: KeyEvent): Boolean {
        val escape = event.isEscape()
        if (escape && layer.ownsOverlayEscape) return true
        if (!escape && layer.overlays.key(event.key(), true) { layer.keyPressed(event) }) return true
        if (!escape && focused !is SlotGroup && focused?.keyPressed(event) == true) return true
        val offeredEscape = if (escape) layer.offerEscapeToKeyboardOverlay { layer.keyPressed(event) } else null
        if (offeredEscape == true) return true
        if (escape && offeredEscape == null && focused?.keyPressed(event) == true) return true
        // An overlay that declined Escape must not get a second copy via the normal Compose fallback.
        fun compose() = offeredEscape ?: layer.handled(layer.keyPressed(event))

        if (
            sendingAction() &&
                !hasTextInputFocus &&
                Minecraft.getInstance()
                    .options
                    .keyInventory
                    .isActiveAndMatches(com.mojang.blaze3d.platform.InputConstants.getKey(event))
        ) {
            onClose()
            return true
        }
        if (hasTextInputFocus || !inventory.interactionsEnabled || sendingAction())
            return compose() || closeOnEscape(event)
        // Give the focused control first use of navigation while retaining vanilla inventory shortcuts.
        if (focused is ComposeFocusProxy && isFocusNavigationKey(event.key()))
            return compose() || super.keyPressed(event)
        if (event.isSelection && !event.repeat() && focusedSlotWidget != null) selectionKey = event.key()
        return super.keyPressed(event) || compose()
    }

    override fun keyReleased(event: KeyEvent): Boolean {
        if (!(event.isEscape()) && layer.overlays.key(event.key(), false) { layer.keyReleased(event) }) return true
        if (event.isEscape() && layer.releaseOverlayEscape()) return true
        // 26.4 can place the carried stack on release. A press owned by a text field or a
        // dismissed dialog must never turn into a transaction on a newly focused slot.
        if (event.isSelection) {
            val ownsPress = selectionKey == event.key()
            if (ownsPress) selectionKey = null
            if (!ownsPress || hasTextInputFocus || focusedSlotWidget == null) {
                if (ownsPress) cancelInteraction()
                return focused?.keyReleased(event) == true || layer.handled(layer.keyReleased(event))
            }
        }
        return super.keyReleased(event) || layer.handled(layer.keyReleased(event))
    }

    override fun charTyped(event: CharacterEvent): Boolean =
        layer.overlays.text { layer.charTyped(event) } ||
            focused?.charTyped(event) == true ||
            layer.handled(layer.charTyped(event))

    override fun setFocused(listener: GuiEventListener?) {
        if (listener is ComposeFocusProxy && (!listener.isFocused || listener === focused)) return
        super.setFocused(listener)
        layer.nativeFocusChanged(listener.isNativeWidget)
    }

    override fun preeditUpdated(event: PreeditEvent?): Boolean =
        layer.overlays.text { layer.preedit(event) } ||
            focused?.preeditUpdated(event) == true ||
            layer.handled(layer.preedit(event))

    /** Where native key handling is bypassed, an Escape that Compose leaves still closes the screen. */
    private fun closeOnEscape(event: KeyEvent): Boolean {
        if (!event.isEscape() || !shouldCloseOnEsc()) return false
        onClose()
        return true
    }

    private fun sendingAction() =
        (container as? dev.compixel.forge.sync.SyncedMenu)?.menuSync()?.isSendingAction() == true

    override fun onClose() {
        cancelInteraction()
        closing = true
        super.onClose()
    }

    override fun removed() {
        cancelInteraction()
        val menuStillOpen = !closing && menuOpen()
        closing = false
        if (menuStillOpen) {
            // A recipe viewer or another screen only covers this one and may show it again, as it was.
            layer.suspend()
            CoveredScreens.add(this, ::menuOpen, ::closeCovered)
            return
        }
        // The menu is gone; the content can still draw its last slots while it plays its exit.
        inventory.freeze()
        try {
            ScreenExits.close(layer) { inventory.close() }
        } finally {
            endMenu()
        }
    }

    private fun menuOpen() = Minecraft.getInstance().player?.containerMenu === container

    // The menu closed while another screen covered this one, which will not show again.
    private fun closeCovered() {
        try {
            layer.close()
        } finally {
            inventory.close()
            endMenu()
        }
    }

    // The screen lets go of its menu once, even when something removes it again.
    private fun endMenu() {
        if (menuEnded) return
        menuEnded = true
        super.removed()
        menuClosed()
    }
}
