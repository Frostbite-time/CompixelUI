package dev.compixel.forge

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.components.events.ContainerEventHandler
import net.minecraft.client.gui.components.events.GuiEventListener

/** Represents the focused Compose control to native overlays. It never participates in hit testing or tab order. */
internal class ComposeFocusProxy(private val screen: ContainerEventHandler, private val release: () -> Unit) :
    GuiEventListener {
    private var active = false

    fun sync(focused: Boolean) {
        if (focused && screen.focused == null) {
            active = true
            screen.setFocused(this)
        } else if (!focused && screen.focused === this) {
            // Compose already cleared focus. Avoid sending the loss back into the scene.
            active = false
            screen.setFocused(null)
        }
    }

    override fun isFocused() = active

    override fun setFocused(focused: Boolean) {
        // Only Compose can focus a control. A native overlay may try to restore its saved listener afterwards.
        if (!focused && active) {
            active = false
            release()
        }
    }
}

/** These keys can make Screen move or clear focus before Compose sees the event. */
internal fun isFocusNavigationKey(key: Int): Boolean =
    when (key) {
        InputConstants.KEY_TAB,
        InputConstants.KEY_LEFT,
        InputConstants.KEY_RIGHT,
        InputConstants.KEY_UP,
        InputConstants.KEY_DOWN -> true
        else -> false
    }

internal val GuiEventListener?.isNativeWidget: Boolean
    get() = this != null && this !is ComposeFocusProxy
