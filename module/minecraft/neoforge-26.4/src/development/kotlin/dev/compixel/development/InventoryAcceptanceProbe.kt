package dev.compixel.development

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.compixel.forge.ComposeInventoryScreen
import dev.compixel.forge.item.MinecraftItemIcon
import dev.compixel.forge.slots.ComposeMenuSlots
import dev.compixel.forge.slots.MenuSlotState
import dev.compixel.forge.slots.VanillaMenuSlotAdapter
import dev.compixel.host.gameState
import java.util.concurrent.CompletableFuture
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.inventory.SlotGroup
import net.minecraft.client.gui.components.inventory.SlotWidget
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.MouseButtonInfo
import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.neoforged.neoforge.client.ClientHooks as LoaderHooks

/**
 * Real native container prediction, slot-render hooks, mouse translation, the slot tooltip while a button is held,
 * server acknowledgement, the screen's game state and the tasks its content posts, run at the next tick or during the
 * click that posted them, and screen release on a close request from its content.
 */
internal class InventoryAcceptanceProbe(private val done: () -> Unit) {
    private val mc
        get() = Minecraft.getInstance()

    private val player
        get() = checkNotNull(mc.player)

    private enum class Cover {
        PANEL,
        MODAL,
        NONE,
    }

    private var cover by mutableStateOf(Cover.PANEL)
    private var overlayClicks = 0
    private var stage = 0
    private var ticks = 0
    private var slotHooks = 0
    private var tooltips = 0
    private var heldTooltips = 0
    private var heldHooks = 0
    private var initialized: CompletableFuture<Void>? = null
    private var serverVerified: CompletableFuture<Boolean>? = null
    private var screen: AcceptanceScreen? = null

    /**
     * Shows the first two hotbar slots' counts as game state; after the slots, its content has a press and a close
     * button.
     */
    private inner class AcceptanceScreen :
        ComposeInventoryScreen<InventoryMenu>(
            player.inventoryMenu,
            Component.literal("Native inventory acceptance"),
            ComposeMenuSlots(
                player.inventoryMenu,
                // Counts the tooltips the screen asks for instead of drawing them.
                object : VanillaMenuSlotAdapter(player.inventoryMenu) {
                    override fun tooltip(graphics: GuiGraphicsExtractor, slot: Slot, x: Int, y: Int) {
                        if (!slot.item.isEmpty) tooltips++
                    }
                },
            ),
        ) {
        /** The second slot's game state the content composed last. */
        var composed = -1
            private set

        /** The first slot's game state the content composed last. */
        var composedFirst = -2
            private set

        /** Presses the content's tasks ran on the game thread. */
        var presses = 0
            private set

        /** Reads of the second slot's game state on the game thread. */
        var reads = 0
            private set

        /** Calls of [menuClosed]; the menu closes once. */
        var menuCloses = 0
            private set

        /** What the slot that draws itself showed in its latest composition. */
        var drawnSlot: MenuSlotState? = null

        override fun isUiWindowFocused() = SuiteEnvironment.uiFocused(super.isUiWindowFocused())

        private var firstWidgets: Map<Int, SlotWidget>? = null

        fun checkSlotWidgets() {
            val widgets = children().filterIsInstance<SlotGroup>().flatMap { it.children() }
            check(widgets.size == container.slots.size)
            val byId = widgets.associateBy { it.slot().index }
            check(byId.size == widgets.size)
            for (slot in container.slots) {
                val widget = byId.getValue(slot.index)
                check(widget.slot() === slot)
                firstWidgets?.let { check(it[slot.index] === widget) { "Replaced widget for slot ${slot.index}" } }
                val bounds = inventory.bounds(slot.index)
                check(widget.isVisible == (bounds != null))
                if (bounds != null) {
                    check(widget.x <= bounds.left && widget.right >= bounds.right)
                    check(widget.y <= bounds.top && widget.bottom >= bounds.bottom)
                } else check(!widget.isActive)
            }
            firstWidgets = byId
        }

        override fun extractSlots(graphics: GuiGraphicsExtractor) {
            slotHooks++
            super.extractSlots(graphics)
        }

        override fun menuClosed() {
            menuCloses++
        }

        @Composable
        @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
        override fun Content(slots: ComposeMenuSlots<InventoryMenu>) {
            val held by gameState {
                reads++
                player.inventory.getItem(1).count
            }
            val shown = held
            val first by gameState { player.inventory.getItem(0).count }
            val firstShown = first
            SideEffect {
                composed = shown
                composedFirst = firstShown
            }
            Column(Modifier.fillMaxSize().background(Color(0xFF204060)).padding(20.dp)) {
                Row(slots.areaModifier()) {
                    // No consumer-side Interaction guard. The panel covers the first slot only.
                    when (cover) {
                        Cover.PANEL ->
                            Popup(properties = PopupProperties(focusable = false, dismissOnClickOutside = false)) {
                                Box(Modifier.size(18.dp).clickable { overlayClicks++ })
                            }
                        Cover.MODAL ->
                            Dialog(
                                onDismissRequest = {},
                                properties = DialogProperties(animateTransition = false, dismissOnClickOutside = false),
                            ) {
                                Box(Modifier.size(32.dp))
                            }
                        Cover.NONE -> Unit
                    }
                    slots.Slot(36, overlay = { Box(Modifier.size(36.dp)) })
                    // A slot that draws itself clicks and places items as a slot in Ore's look does.
                    slots.Slot(37, Modifier.size(18.dp)) { slot ->
                        SideEffect { drawnSlot = slot }
                        slot.icon?.let { MinecraftItemIcon(it, Modifier.fillMaxSize().padding(1.dp)) }
                    }
                    slots.Slot(5)
                    slots.Slot(45)
                    // Slot-sized buttons inside the container area: their clicks reach Compose alone.
                    Box(Modifier.size(18.dp).clickable { gameThread.post { presses++ } })
                    Box(Modifier.size(18.dp).clickable { requestClose() })
                }
            }
        }

        /** Posts a press as the content's press button does. */
        fun press() = gameThread.post { presses++ }
    }

    fun tick() {
        check(++ticks < 600) { "Inventory acceptance timed out at stage $stage" }
        when (stage) {
            0 -> {
                initialized =
                    checkNotNull(mc.singleplayerServer)
                        .submit(
                            Runnable {
                                val remote = checkNotNull(mc.singleplayerServer).playerList.players.first()
                                remote.inventory.setItem(0, ItemStack(Items.DIAMOND, 8))
                                remote.inventory.setItem(1, ItemStack.EMPTY)
                                remote.inventoryMenu.broadcastChanges()
                            }
                        )
                stage++
            }
            1 ->
                if (initialized!!.isDone && player.inventory.getItem(0).count == 8) {
                    initialized!!.join()
                    screen = AcceptanceScreen()
                    SuitePlatform.setScreen(screen)
                    stage = -1
                }
            -1 ->
                if (slotHooks > 0) {
                    clickThroughLoader()
                    click(36, SuitePlatform.MOUSE_LEFT)
                    check(overlayClicks == 2 && player.containerMenu.carried.isEmpty) {
                        "Panel did not own both clicks over slot 36"
                    }
                    heldTooltips = tooltips
                    heldHooks = slotHooks
                    cover = Cover.MODAL
                    stage = -2
                }
            -2 ->
                if (slotHooks > heldHooks && !screen!!.inventory.interactionsEnabled) {
                    check(tooltips == heldTooltips) { "Modal leaked a slot tooltip" }
                    clickThroughLoader()
                    click(36, SuitePlatform.MOUSE_LEFT)
                    val (x, y) = center(36)
                    check(screen!!.mouseScrolled(x, y, 0.0, -1.0))
                    check(player.containerMenu.carried.isEmpty && player.inventory.getItem(0).count == 8) {
                        "Modal leaked a slot click"
                    }
                    cover = Cover.NONE
                    stage = 2
                }
            2 ->
                // Layout already ran during init; the hooks run in the same pass as the first rendered frame.
                if (
                    screen!!.inventory.interactionsEnabled &&
                        screen!!.inventory.bounds(36) != null &&
                        screen!!.rendererStatistics.renderedFrames > 0
                ) {
                    screen!!.checkSlotWidgets()
                    check(slotHooks > 0) { "The native slot group render hook was not dispatched" }
                    check(screen!!.composed == 0 && screen!!.composedFirst == 8) {
                        "The first composition did not show both slots' game state"
                    }
                    val decorated = checkNotNull(screen!!.inventory.bounds(36))
                    val plain = checkNotNull(screen!!.inventory.bounds(5))
                    check(kotlin.math.abs((decorated.right - decorated.left) - (plain.right - plain.left)) < 1.0) {
                        "An oversized overlay changed the slot's hit area"
                    }
                    val (x, y) = center(36)
                    screen!!.mouseMoved(x, y)
                    check(!screen!!.mouseScrolled(x, y, 0.0, -1.0)) {
                        "An ordinary slot swallowed the wheel before container listeners could handle it"
                    }
                    click(36, SuitePlatform.MOUSE_LEFT)
                    check(player.containerMenu.carried.count == 8) { "Left-click did not pick up the stack" }
                    stage++
                }
            3 -> {
                click(37, SuitePlatform.MOUSE_RIGHT)
                check(player.containerMenu.carried.count == 7 && player.inventory.getItem(1).count == 1) {
                    "Right-click did not place one item"
                }
                stage++
            }
            4 -> {
                click(37, SuitePlatform.MOUSE_LEFT)
                check(player.containerMenu.carried.isEmpty && player.inventory.getItem(1).count == 8) {
                    "Left-click did not place the rest"
                }
                stage++
            }
            5 -> {
                // A button held with an empty cursor keeps the tooltip of the slot under the pointer, as a vanilla
                // container does: press on the empty slot, then move over the filled one.
                val active = checkNotNull(screen)
                val (emptyX, emptyY) = center(36)
                val (filledX, filledY) = center(37)
                active.mouseMoved(emptyX, emptyY)
                active.mouseClicked(emptyX, emptyY, SuitePlatform.MOUSE_LEFT)
                // SDL can report a position outside the hidden window. GUI extraction reads the game mouse
                // separately from the screen's input events, so give both the same simulated pointer.
                val window = mc.window
                mc.mouseHandler.onMove(
                    window.handle(),
                    filledX * window.screenWidth / window.guiScaledWidth,
                    filledY * window.screenHeight / window.guiScaledHeight,
                    0.0,
                    0.0,
                )
                active.mouseMoved(filledX, filledY)
                heldTooltips = tooltips
                heldHooks = slotHooks
                stage++
            }
            6 ->
                // Once a frame has been drawn with the button still held
                if (slotHooks > heldHooks) {
                    val active = checkNotNull(screen)
                    active.checkSlotWidgets()
                    check(tooltips > heldTooltips) { "The slot tooltip was hidden while a mouse button was held" }
                    val (x, y) = center(37)
                    active.mouseReleased(x, y, SuitePlatform.MOUSE_LEFT)
                    mc.mouseHandler.resyncMousePosition()
                    check(player.containerMenu.carried.isEmpty && player.inventory.getItem(1).count == 8) {
                        "Holding a button over a slot moved its items"
                    }
                    stage++
                }
            7 ->
                // The next tick's game state shows the placed stack and the emptied first slot; then the content posts
                // a task.
                if (screen!!.composed == 8 && screen!!.composedFirst == 0) {
                    val drawn = screen!!.drawnSlot
                    check(drawn != null && drawn.icon != null && drawn.amount == "8" && drawn.hovered) {
                        "The slot that draws itself showed $drawn"
                    }
                    check(screen!!.press()) { "The screen rejected its content's task" }
                    stage++
                }
            8 ->
                if (screen!!.presses == 1) {
                    // A click on the press button runs its task and reads the game state once before the input event
                    // returns, as a vanilla button acts, not at the next tick.
                    val active = checkNotNull(screen)
                    val reads = active.reads
                    clickButton(0)
                    check(active.presses == 2 && active.reads == reads + 1) {
                        "The click was not handled during its input event: ${active.presses} presses, " +
                            "${active.reads - reads} reads"
                    }
                    stage++
                }
            9 -> {
                serverVerified =
                    checkNotNull(mc.singleplayerServer)
                        .submit(
                            java.util.function.Supplier {
                                val remote = checkNotNull(mc.singleplayerServer).playerList.players.first()
                                remote.inventory.getItem(0).isEmpty &&
                                    remote.inventory.getItem(1).count == 8 &&
                                    remote.containerMenu.carried.isEmpty
                            }
                        )
                stage++
            }
            10 ->
                if (serverVerified!!.isDone) {
                    if (serverVerified!!.join()) {
                        // The close button closes the screen before its input event returns.
                        clickButton(1)
                        check(SuitePlatform.screen !== screen) { "The close button did not close the screen at once" }
                        stage++
                    } else stage = 9 // Client packets may arrive after the queued server task.
                }
            11 ->
                if (SuitePlatform.screen !== screen) {
                    val closed = checkNotNull(screen)
                    check(
                        closed.rendererStatistics.liveSurfaces == 0 &&
                            closed.rendererStatistics.liveNativeImages == 0 &&
                            closed.rendererStatistics.strandedNativeImages == 0
                    ) {
                        "The inventory screen kept its renderer after closing: ${closed.rendererStatistics}"
                    }
                    check(!closed.contentState.isOpen && !closed.press()) {
                        "The closed inventory screen kept its state"
                    }
                    check(closed.presses == 2) { "The closed inventory screen ran a late task" }
                    check(closed.menuCloses == 1) { "The inventory screen reported ${closed.menuCloses} menu closes" }
                    stage++
                    done()
                }
        }
    }

    private fun clickThroughLoader() {
        val active = checkNotNull(screen)
        val (x, y) = center(36)
        active.mouseMoved(x, y)
        val event = MouseButtonEvent(x, y, MouseButtonInfo(SuitePlatform.MOUSE_LEFT, 0))
        check(LoaderHooks.onScreenMouseClickedPre(active, event, false))
        check(LoaderHooks.onScreenMouseReleasedPre(active, event))
    }

    private fun click(slot: Int, button: Int) {
        val (x, y) = center(slot)
        clickAt(x, y, button)
    }

    private fun center(slot: Int): Pair<Double, Double> {
        val bounds = checkNotNull(checkNotNull(screen).inventory.bounds(slot)) { "Slot $slot is not laid out" }
        return (bounds.left + bounds.right) / 2 to (bounds.top + bounds.bottom) / 2
    }

    /** Clicks the content's button [index]; the buttons follow the last slot and have its size. */
    private fun clickButton(index: Int) {
        val slot = checkNotNull(checkNotNull(screen).inventory.bounds(45)) { "Slot 45 is not laid out" }
        val width = slot.right - slot.left
        clickAt(slot.right + width * (index + 0.5), (slot.top + slot.bottom) / 2, SuitePlatform.MOUSE_LEFT)
    }

    private fun clickAt(x: Double, y: Double, button: Int) {
        val active = checkNotNull(screen)
        active.mouseMoved(x, y)
        active.mouseClicked(x, y, button)
        active.mouseReleased(x, y, button)
    }
}
