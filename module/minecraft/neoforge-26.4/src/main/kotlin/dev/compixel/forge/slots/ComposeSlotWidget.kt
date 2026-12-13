package dev.compixel.forge.slots

import kotlin.math.ceil
import kotlin.math.floor
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.inventory.SlotGroup
import net.minecraft.client.gui.components.inventory.SlotWidget
import net.minecraft.world.inventory.Slot

/** Stable vanilla gesture and navigation target. The menu owns the slot, Compose owns its layout and pixels. */
internal class ComposeSlotWidget(slot: Slot, minecraft: Minecraft, width: Int) :
    SlotWidget(slot, minecraft, width, 0, 0, defaultTooltip(minecraft)) {
    private var bounds: MenuSlotBounds? = null

    fun place(region: MenuSlotBounds?) {
        bounds = region
        if (region == null) {
            if (isHovered) {
                onStopHovering()
                isHovered = false
            }
            setVisible(false)
            return
        }
        val left = floor(region.left).toInt()
        val top = floor(region.top).toInt()
        setRectangle(ceil(region.right).toInt() - left, ceil(region.bottom).toInt() - top, left, top)
        setVisible(true)
    }

    // Widget navigation uses integer bounds. Pointer hits must respect fractional clipping at adjacent slots.
    override fun areCoordinatesInRectangle(x: Double, y: Double): Boolean = bounds?.contains(x, y) == true

    // Slot.x/y locate a 16-unit item, not the clipped hit region.
    override fun updateX(leftPos: Int) {}

    override fun extractWidgetRenderState(graphics: GuiGraphicsExtractor) {}

    override fun extractTooltipForNextRenderPass(graphics: GuiGraphicsExtractor) {}
}

/** Group navigation must follow the visible children, including after vertical scrolling. */
internal fun SlotGroup.syncBounds() {
    var left = Int.MAX_VALUE
    var top = Int.MAX_VALUE
    var right = Int.MIN_VALUE
    var bottom = Int.MIN_VALUE
    for (widget in children()) {
        if (!widget.isActive) continue
        left = minOf(left, widget.x)
        top = minOf(top, widget.y)
        right = maxOf(right, widget.right)
        bottom = maxOf(bottom, widget.bottom)
    }
    setVisible(left < right && top < bottom)
    if (isVisible) setRectangle(right - left, bottom - top, left, top)
}
