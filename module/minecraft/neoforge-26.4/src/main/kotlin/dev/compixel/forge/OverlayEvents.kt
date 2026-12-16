package dev.compixel.forge

import dev.compixel.forge.input.toMouseButton
import dev.compixel.host.internal.overlays
import net.minecraft.client.gui.screens.Screen
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.client.event.RenderTooltipEvent
import net.neoforged.neoforge.client.event.ScreenEvent

/** A recipe viewer can act before Screen receives input. Claim only events owned by a Compose overlay. */
internal object OverlayEvents {
    fun register(bus: IEventBus) {
        bus.addListener(EventPriority.HIGHEST, ::press)
        bus.addListener(EventPriority.HIGHEST, ::release)
        bus.addListener(EventPriority.HIGHEST, ::drag)
        bus.addListener(EventPriority.HIGHEST, ::scroll)
        bus.addListener(EventPriority.HIGHEST, ::keyDown)
        bus.addListener(EventPriority.HIGHEST, ::keyUp)
        bus.addListener(EventPriority.HIGHEST, ::character)
        bus.addListener(EventPriority.HIGHEST, ::preedit)
        bus.addListener(EventPriority.HIGHEST, ::tooltip)
    }

    private val Screen.composeLayer: ComposeLayer?
        get() =
            when (this) {
                is ComposeScreen -> layer
                is ComposeInventoryScreen<*> -> layer
                else -> null
            }

    private fun press(event: ScreenEvent.MouseButtonPressed.Pre) {
        val input = event.screen.composeLayer?.overlays ?: return
        if (input.press(event.mouseX, event.mouseY, event.button.toMouseButton())) event.isCanceled = true
    }

    private fun release(event: ScreenEvent.MouseButtonReleased.Pre) {
        val input = event.screen.composeLayer?.overlays ?: return
        if (input.release(event.mouseX, event.mouseY, event.button.toMouseButton())) event.isCanceled = true
    }

    private fun drag(event: ScreenEvent.MouseDragged.Pre) {
        val input = event.screen.composeLayer?.overlays ?: return
        if (input.drag(event.mouseX, event.mouseY)) event.isCanceled = true
    }

    private fun scroll(event: ScreenEvent.MouseScrolled.Pre) {
        val input = event.screen.composeLayer?.overlays ?: return
        if (input.scroll(event.mouseX, event.mouseY, event.scrollDeltaX, event.scrollDeltaY)) event.isCanceled = true
    }

    private fun keyDown(event: ScreenEvent.KeyPressed.Pre) {
        val layer = event.screen.composeLayer ?: return
        if (event.keyEvent.isEscape()) {
            // Keep the screen's native Escape fallback when the overlay declines Back.
            if (!layer.ownsOverlayEscape && !layer.overlays.keyboard) return
            event.screen.keyPressed(event.keyEvent)
            event.isCanceled = true
        } else if (layer.overlays.key(event.keyEvent.key(), true) { layer.keyPressed(event.keyEvent) })
            event.isCanceled = true
    }

    private fun keyUp(event: ScreenEvent.KeyReleased.Pre) {
        val layer = event.screen.composeLayer ?: return
        if (event.keyEvent.isEscape()) {
            if (layer.releaseOverlayEscape()) event.isCanceled = true
        } else if (layer.overlays.key(event.keyEvent.key(), false) { layer.keyReleased(event.keyEvent) })
            event.isCanceled = true
    }

    private fun character(event: ScreenEvent.CharacterTyped.Pre) {
        val layer = event.screen.composeLayer ?: return
        if (layer.overlays.text { layer.charTyped(event.characterEvent) }) event.isCanceled = true
    }

    private fun preedit(event: ScreenEvent.Preedit.Pre) {
        val layer = event.screen.composeLayer ?: return
        if (layer.overlays.text { layer.preedit(event.preeditEvent) }) event.isCanceled = true
    }

    // The offscreen native tooltip renderer fires the same hook with its own graphics object.
    private var drawing: ScreenEvent.Render.Pre? = null

    fun begin(event: ScreenEvent.Render.Pre) {
        drawing = event.takeIf { it.screen.composeLayer != null }
    }

    fun end() {
        drawing = null
    }

    private fun tooltip(event: RenderTooltipEvent.Pre) {
        val frame = drawing ?: return
        if (event.graphics !== frame.guiGraphics) return
        val input = frame.screen.composeLayer?.overlays ?: return
        if (input.covers(frame.guiGraphics.mouseX().toDouble(), frame.guiGraphics.mouseY().toDouble()))
            event.isCanceled = true
    }
}
