package dev.compixel.forge.item

import com.mojang.blaze3d.systems.RenderSystem
import dev.compixel.bridge.NativeImageAtlas
import dev.compixel.bridge.NativeImageMailbox
import dev.compixel.bridge.NativeImageRegion
import dev.compixel.forge.drawing.NativeDrawingClock
import dev.compixel.forge.drawing.scheduled
import dev.compixel.forge.render.FrameRetirement
import dev.compixel.forge.render.NativeSnapshots
import dev.compixel.host.NativeImageSource
import dev.compixel.host.ScreenMetrics
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.roundToInt
import net.minecraft.client.Minecraft
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

data class NativeItemStatistics(
    val activeVariants: Int = 0,
    val cachedImages: Int = 0,
    val pendingImages: Int = 0,
    val preparedImages: Long = 0,
    val retiredImages: Long = 0,
    val lastRequestGeneration: Long = 0,
    val dynamicVariants: Int = 0,
    val animationRefreshes: Long = 0,
    /** Atlas pages currently holding icons. */
    val pages: Int = 0,
    /** Icons drawn into their cells; a page redraws only its due icons. */
    val drawnIcons: Long = 0,
)

/**
 * Draws the shared [NativeImageAtlas] schedule into native GUI pages, which keep the pixels of icons that are not due.
 * With [snapshots], each page is copied to a Skia image on the GPU: OpenGL copies the page immediately, while Vulkan
 * first copies it into a buffer, because its snapshot consumes the source, and publishes it on the next frame. The CPU
 * reference renderer has no snapshots; it reads each page back and publishes it once the copy arrives.
 */
internal class NativeItemAtlas(
    private val mailbox: NativeImageMailbox<ItemIcon>,
    private val options: NativeItemOptions,
    private val snapshots: NativeSnapshots?,
) : NativeImageSource {
    private class Readback(val request: Long, val pixels: ByteArray, val width: Int, val height: Int)

    private val animations = NativeIconAnimation()
    private val atlas = NativeImageAtlas(options.cacheCapacity, options.preparationsPerFrame, Pages())
    private var capture: NativeGuiCapture? = null
    private var generation = 0L
    // Copies may complete on another thread. Only the latest request of each page is current.
    private val readbacks = ConcurrentHashMap<Int, Readback>()
    private val requested = HashMap<Int, Long>()
    private var requests = 0L

    val statistics
        get() =
            atlas.statistics.let {
                NativeItemStatistics(
                    it.activeVariants,
                    it.cachedImages,
                    it.pendingImages,
                    it.preparedImages,
                    it.retiredImages,
                    generation,
                    it.dynamicVariants,
                    it.animationRefreshes,
                    it.pages,
                    it.drawnImages,
                )
            }

    override fun laidOut(frame: Long) {
        val requests = mailbox.activeRequests()
        // A fixed image size draws each icon once; icons shown at other sizes resample that image.
        atlas.recorded(
            options.imageSize?.let { size ->
                requests.map { NativeImageAtlas.Request(it.icon, NativeImageAtlas.Size(size, size)) }
            } ?: requests
        )
        generation = frame
    }

    /** Draws at most preparationsPerFrame icons per host frame, on pages of up to 64. */
    override fun prepare(now: Long, current: ScreenMetrics): Boolean {
        RenderSystem.assertOnRenderThread()
        return atlas.prepare(now, NativeDrawingClock.tick(), current.viewport.density.toDouble())
    }

    override fun reset() {
        RenderSystem.assertOnRenderThread()
        requested.clear()
        readbacks.clear()
        try {
            atlas.reset()
        } finally {
            capture?.close()
            capture = null
        }
    }

    override fun close() {
        RenderSystem.assertOnRenderThread()
        requested.clear()
        readbacks.clear()
        try {
            atlas.close()
        } finally {
            capture?.close()
            capture = null
        }
    }

    private inner class Pages : NativeImageAtlas.Host<ItemIcon> {
        override val immediate
            get() = snapshots?.immediate ?: false

        override fun layout(size: NativeImageAtlas.Size, capacity: Int): NativeImageAtlas.Layout {
            require(size.width == size.height)
            val gutter = ceil(size.width / 8.0).toInt()
            return NativeImageAtlas.Layout.grid(size, capacity, gutter, gutter)
        }

        override fun id(icon: ItemIcon) = icon.id

        override fun refresh(icon: ItemIcon) = animations.resolve(icon).scheduled()

        override fun appearance(icon: ItemIcon) = animations.appearance(icon)

        override fun draw(
            page: Int,
            buffer: Int,
            size: NativeImageAtlas.Size,
            width: Int,
            height: Int,
            icons: List<NativeImageAtlas.Placement<ItemIcon>>,
        ) {
            val target = capture ?: NativeGuiCapture(width, height, atlas.buffers).also { capture = it }
            // Pages of different image sizes share the capture; each page target keeps its own size.
            target.resize(width, height)
            val font = Minecraft.getInstance().font
            val imageSize = size.width
            target.renderPage(page, icons.map { it.cell }, imageSize) { graphics ->
                icons.forEach { placement ->
                    val icon = placement.icon
                    val drawing = icon.drawing
                    graphics.pose().pushMatrix()
                    try {
                        val left = placement.x * 16f / imageSize
                        val top = placement.y * 16f / imageSize
                        if (drawing == null) {
                            // Give item render hooks the GUI coordinates. Only the fractional offset needs a transform.
                            val x = left.roundToInt()
                            val y = top.roundToInt()
                            val dx = left - x
                            val dy = top - y
                            if (dx != 0f || dy != 0f) graphics.pose().translate(dx, dy)
                            // Held by the local player, as in a container slot; compass and clock models need a holder.
                            graphics.item(icon.stack, x, y)
                            graphics.itemDecorations(font, icon.stack, x, y)
                        } else {
                            // Custom drawings expect a local origin at the top left of the icon.
                            graphics.pose().translate(left, top)
                            drawing.accept(graphics)
                        }
                    } finally {
                        graphics.pose().popMatrix()
                    }
                }
            }
            when {
                snapshots == null -> {
                    val request = ++requests
                    requested[page] = request
                    target.readbackPage(page) { pixels, width, height ->
                        readbacks.merge(page, Readback(request, pixels, width, height)) { old, new ->
                            if (new.request > old.request) new else old
                        }
                    }
                }
                !snapshots.immediate -> target.copyPage(page, buffer)
            }
        }

        override fun snapshot(page: Int, buffer: Int, width: Int, height: Int): Image? {
            val target = checkNotNull(capture)
            if (snapshots != null) {
                val texture = if (snapshots.immediate) target.pageTexture(page) else target.pageCopy(page, buffer)
                return snapshots.snapshot(texture, width, height)
            }
            val copy = readbacks[page]?.takeIf { it.request == requested[page] } ?: return null
            readbacks.remove(page, copy)
            return Image.makeRaster(
                ImageInfo(copy.width, copy.height, ColorType.RGBA_8888, ColorAlphaType.PREMUL),
                copy.pixels,
                copy.width * 4,
            )
        }

        override fun release(image: Image) {
            if (snapshots != null) snapshots.release(image) else FrameRetirement.afterFrame { image.close() }
        }

        override fun discard(page: Int) {
            requested.remove(page)
            readbacks.remove(page)
            capture?.discardPage(page)
        }

        override fun publish(
            regions: Map<NativeImageAtlas.Variant, NativeImageRegion>,
            changed: Set<NativeImageAtlas.Variant>,
            removed: Set<NativeImageAtlas.Variant>,
        ) {
            mailbox.publish(regions, changed, removed)
        }

        override fun clear() = mailbox.clear()
    }
}
