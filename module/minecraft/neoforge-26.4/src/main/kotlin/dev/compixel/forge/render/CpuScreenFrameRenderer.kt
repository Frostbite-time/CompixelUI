package dev.compixel.forge.render

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import dev.compixel.render.*
import java.util.concurrent.atomic.AtomicLong
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.renderer.texture.TextureResources
import net.minecraft.resources.Identifier

/** Explicit CPU/PNG reference presenter, independent of the active Minecraft graphics API. */
internal class CpuScreenFrameRenderer(override val profiler: UiFrameProfiler?) : ScreenFrameRenderer {
    private var texture: TextureResources? = null
    private val textureId = Identifier.fromNamespaceAndPath("compixel", "frame_" + nextTexture.incrementAndGet())
    private var closed = false
    private var frames = 0L
    private var allocations = 0L
    private var uploads = 0L
    private var generation = 0L
    private var hasFrame = false
    override val statistics
        get() =
            RendererStatistics(
                RenderBackend.CPU_RASTER,
                frames,
                allocations,
                uploads,
                generation,
                if (texture == null) 0 else 1,
            )

    override val needsFrame
        get() = !hasFrame

    private fun checkOpen() {
        RenderSystem.assertOnRenderThread()
        check(!closed) { "Renderer is closed" }
    }

    override fun render(frame: RecordedFrame) {
        checkOpen()
        val nativeImage =
            profiler.measureDetail(CpuDetail.IMAGE_IMPORT) {
                NativeImage.read(frame.encodePng())
            }
        nativeImage.use { image ->
            val existing = texture?.texture()
            if (existing != null && existing.getWidth(0) == image.width && existing.getHeight(0) == image.height) {
                image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), existing)
            } else {
                resetTexture()
                texture = TextureResources.from2dImage({ textureId.toString() }, image)
                allocations++
            }
        }
        uploads++
        generation = frame.generation
        frames++
        hasFrame = true
    }

    override fun present(destination: ScreenRenderDestination) {
        checkOpen()
        if (!hasFrame || texture == null) return
        val current = checkNotNull(texture)
        presentFrame(
            destination,
            GuiPipeline.TEXTURED,
            current.textureView(),
            current.sampler(),
            flipY = false,
        )
    }

    override fun reset() {
        checkOpen()
        hasFrame = false
        resetTexture()
    }

    private fun resetTexture() {
        val old = texture
        if (old != null) FrameRetirement.afterFrame { old.close() }
        texture = null
    }

    override fun close() {
        RenderSystem.assertOnRenderThread()
        if (closed) return
        reset()
        closed = true
    }

    private companion object {
        val nextTexture = AtomicLong()
    }
}
