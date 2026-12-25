package dev.compixel.forge

import androidx.compose.runtime.Composable
import dev.compixel.forge.drawing.NativeDrawingOptions
import dev.compixel.forge.input.toMouseButton
import dev.compixel.forge.item.NativeItemOptions
import dev.compixel.forge.slots.ComposeMenuSlots
import dev.compixel.forge.slots.SlotBehaviorScreen
import dev.compixel.forge.slots.contains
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
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.Renderable
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ClickType
import net.minecraft.world.inventory.Slot
import org.lwjgl.glfw.GLFW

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
            openColorEditor = { Minecraft.getInstance().setScreen(ColorEditorScreen(this, design)) },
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
    private var quickCraftingType = 0
    private var nativeCapture: GuiEventListener? = null
    private var duringDrag = false
    private var nativeCoordinates = emptyMap<Pair<Int, Int>, Int>()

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
     * validating `http`/`https` URLs and delegating to Minecraft's `Util.getPlatform().openUri`. Override to customize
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

    override fun executeInventoryClick(slotId: Int, button: Int, type: ClickType) {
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

    // The first renderable, so container background hooks draw beneath Compose and widgets above it.
    private val composeRenderable = Renderable { graphics, _, _, _ -> layer.render(graphics, width, height) }

    override fun init() {
        cancelInteraction()
        // The pointer may have moved on a covering screen or the GUI scale may have changed.
        inventory.overlayInput = layer.overlays
        inventory.clearPointer()
        CoveredScreens.remove(this)
        ScreenExits.reclaim(layer)
        super.init()
        renderables.remove(composeRenderable)
        renderables.add(0, composeRenderable)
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
        isQuickCrafting = false
        quickCraftSlots.clear()
        cancelSlotClickCapture()
        inventory.reset()
    }

    private fun mirrorDrag() {
        inventory.nativeInteraction(
            quickCraftingType,
            if (isQuickCrafting) quickCraftSlots.toSet() else emptySet(),
        )
    }

    internal fun renderOverlay(graphics: GuiGraphics) = layer.renderOverlay(graphics)

    internal fun prepareFrame(graphics: GuiGraphics) {
        updateViewport()
        if (!isUiWindowFocused() || !inventory.interactionsEnabled || sendingAction()) cancelInteraction()
        mirrorDrag()
        inventory.refresh()
        // Lay out before the native background hooks, so they see this frame's container geometry.
        layer.prepare(graphics, width, height)
        updateSlotCoordinates()
    }

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        // Direct render calls can bypass NeoForge's screen pre-event.
        if (!layer.framePrepared) prepareFrame(graphics)
        // Preserve native render hooks used by recipe overlays and other container integrations.
        super.render(graphics, mouseX, mouseY, partialTick)
        inventory.overlay(graphics, mouseX, mouseY, drawCursor = false)
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun renderBg(
        graphics: GuiGraphics,
        partialTick: Float,
        mouseX: Int,
        mouseY: Int,
    ) {} // Drawn by composeRenderable.

    // Native slot and container coordinates are drawn at exactly guiScale pixels per GUI unit, like the frame. Mouse
    // tests keep Minecraft's rounded mapping: isHovering and hasClickedOutside compare with inventory.bounds.
    private fun updateSlotCoordinates() {
        inventory.renderAreaBounds()?.let { bounds ->
            leftPos = floor(bounds.left).toInt()
            topPos = floor(bounds.top).toInt()
            imageWidth = ceil(bounds.right - bounds.left).toInt()
            imageHeight = ceil(bounds.bottom - bounds.top).toInt()
        }
        val positions = HashMap<Pair<Int, Int>, Int>(inventory.visibleSlotIds.size)
        for (slot in container.slots) {
            val bounds = inventory.renderBounds(slot.index)
            if (bounds == null) {
                slot.x = -10000
                slot.y = -10000
            } else {
                slot.x = ((bounds.left + bounds.right) / 2 - leftPos - 8).roundToInt()
                slot.y = ((bounds.top + bounds.bottom) / 2 - topPos - 8).roundToInt()
                positions[slot.x to slot.y] = slot.index
            }
        }
        nativeCoordinates = positions
        if (
            !inventory.interactionsEnabled ||
                sendingAction() ||
                quickCraftSlots.any { !it.isActive || it.index !in inventory.visibleSlotIds }
        )
            cancelInteraction()
    }

    override fun renderSlot(graphics: GuiGraphics, slot: Slot) {} // The Compose slot owns its clipped icon and count.

    override fun renderSlotHighlight(graphics: GuiGraphics, slot: Slot, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun renderLabels(graphics: GuiGraphics, mouseX: Int, mouseY: Int) {}

    override fun hasClickedOutside(mouseX: Double, mouseY: Double, left: Int, top: Int, button: Int): Boolean {
        val bounds = inventory.areaBounds() ?: return super.hasClickedOutside(mouseX, mouseY, left, top, button)
        return mouseX < bounds.left || mouseX >= bounds.right || mouseY < bounds.top || mouseY >= bounds.bottom
    }

    override fun isHovering(x: Int, y: Int, w: Int, h: Int, mouseX: Double, mouseY: Double): Boolean {
        val id = if (w == 16 && h == 16) nativeCoordinates[x to y] else null
        if (id != null) {
            if (
                !inventory.interactionsEnabled ||
                    inventory.coveredByOverlay ||
                    sendingAction() ||
                    duringDrag && !inventory.adapter.canDragTo(container.slots[id])
            )
                return false
            return inventory.bounds(id)?.contains(mouseX, mouseY) == true
        }
        return super.isHovering(x, y, w, h, mouseX, mouseY)
    }

    override fun mouseClicked(x: Double, y: Double, button: Int): Boolean {
        if (layer.overlays.press(x, y, button.toMouseButton())) return true
        for (child in children().asReversed()) if (child.mouseClicked(x, y, button)) {
            nativeCapture = child
            setFocused(child)
            return true
        }
        if (focused.isNativeWidget) setFocused(null)
        inventory.move(x, y)
        val area = inventory.areaBounds()
        val outside = area != null && (x < area.left || x >= area.right || y < area.top || y >= area.bottom)
        val press = !sendingAction() && inventory.interactionsEnabled && (slotAt(x, y) != null || outside)
        if (press) {
            nativePressButtons += button
            if (!isQuickCrafting) {
                quickCraftingType =
                    when (button) {
                        com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT -> 0
                        com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT -> 1
                        else -> 2
                    }
            }
        }
        val handled = if (press) super.mouseClicked(x, y, button) else false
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

    override fun mouseDragged(x: Double, y: Double, button: Int, dx: Double, dy: Double): Boolean {
        if (layer.overlays.drag(x, y)) return true
        nativeCapture?.let {
            return it.mouseDragged(x, y, button, dx, dy)
        }
        val handled =
            if (button in nativePressButtons && inventory.interactionsEnabled && !sendingAction()) {
                duringDrag = true
                try {
                    super.mouseDragged(x, y, button, dx, dy)
                } finally {
                    duringDrag = false
                }
            } else false
        mirrorDrag()
        inventory.refresh()
        // The hovered slot follows the pointer while a button is held, as it does when the pointer moves.
        inventory.move(x, y)
        return layer.handled(layer.move(x, y)) || handled
    }

    override fun mouseReleased(x: Double, y: Double, button: Int): Boolean {
        if (layer.overlays.release(x, y, button.toMouseButton())) return true
        nativeCapture?.let {
            nativeCapture = null
            it.mouseReleased(x, y, button)
            return true
        }
        val pressed = nativePressButtons.remove(button)
        val handled =
            if (pressed && inventory.interactionsEnabled && !sendingAction()) super.mouseReleased(x, y, button)
            else false
        mirrorDrag()
        inventory.refresh()
        return layer.handled(layer.release(x, y, button)) || handled
    }

    override fun mouseScrolled(x: Double, y: Double, sx: Double, sy: Double): Boolean {
        if (layer.overlays.scroll(x, y, sx, sy)) return true
        for (child in children().asReversed()) if (child.isMouseOver(x, y) && child.mouseScrolled(x, y, sx, sy))
            return true
        cancelInteraction()
        if (super.mouseScrolled(x, y, sx, sy)) return true
        return inventory.inputRegions.scroll(layer, x, y, sx, sy) { id ->
            !sendingAction() && slotAt(x, y)?.index == id
        }
    }

    // Every handler reports real consumption, so keys and text that nothing uses reach the Post events.
    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        val escape = keyCode == GLFW.GLFW_KEY_ESCAPE
        if (escape && layer.ownsOverlayEscape) return true
        if (!escape && layer.overlays.key(keyCode, true) { layer.keyPressed(keyCode, scanCode, modifiers) }) return true
        if (!escape && focused?.keyPressed(keyCode, scanCode, modifiers) == true) return true
        val offeredEscape =
            if (escape) layer.offerEscapeToKeyboardOverlay { layer.keyPressed(keyCode, scanCode, modifiers) } else null
        if (offeredEscape == true) return true
        if (escape && offeredEscape == null && focused?.keyPressed(keyCode, scanCode, modifiers) == true) return true
        // An overlay that declined Escape must not get a second copy via the normal Compose fallback.
        fun compose() = offeredEscape ?: layer.handled(layer.keyPressed(keyCode, scanCode, modifiers))

        if (
            sendingAction() &&
                !hasTextInputFocus &&
                Minecraft.getInstance()
                    .options
                    .keyInventory
                    .isActiveAndMatches(com.mojang.blaze3d.platform.InputConstants.getKey(keyCode, scanCode))
        ) {
            onClose()
            return true
        }
        if (hasTextInputFocus || !inventory.interactionsEnabled || sendingAction())
            return compose() || closeOnEscape(keyCode)
        // Give the focused control first use of navigation while retaining vanilla inventory shortcuts.
        if (focused is ComposeFocusProxy && isFocusNavigationKey(keyCode))
            return compose() || super.keyPressed(keyCode, scanCode, modifiers)
        return super.keyPressed(keyCode, scanCode, modifiers) || compose()
    }

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
        (!(keyCode == GLFW.GLFW_KEY_ESCAPE) &&
            layer.overlays.key(keyCode, false) { layer.keyReleased(keyCode, scanCode, modifiers) }) ||
            (keyCode == GLFW.GLFW_KEY_ESCAPE && layer.releaseOverlayEscape()) ||
            super.keyReleased(keyCode, scanCode, modifiers) ||
            layer.handled(layer.keyReleased(keyCode, scanCode, modifiers))

    override fun charTyped(character: Char, modifiers: Int): Boolean =
        layer.overlays.text { layer.charTyped(character) } ||
            focused?.charTyped(character, modifiers) == true ||
            layer.handled(layer.charTyped(character))

    override fun setFocused(listener: GuiEventListener?) {
        if (listener is ComposeFocusProxy && (!listener.isFocused || listener === focused)) return
        super.setFocused(listener)
    }

    /** Where native key handling is bypassed, an Escape that Compose leaves still closes the screen. */
    private fun closeOnEscape(keyCode: Int): Boolean {
        if (keyCode != GLFW.GLFW_KEY_ESCAPE || !shouldCloseOnEsc()) return false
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
