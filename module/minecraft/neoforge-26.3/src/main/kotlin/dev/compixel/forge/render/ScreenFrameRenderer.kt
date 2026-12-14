package dev.compixel.forge.render

import com.mojang.renderpearl.api.textures.GpuTexture
import dev.compixel.host.ScreenMetrics
import dev.compixel.render.FramePlacement
import dev.compixel.render.FrameRenderer
import dev.compixel.render.RenderBackend
import dev.compixel.render.UiFrameProfiler
import java.util.concurrent.atomic.AtomicLong
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.jetbrains.skia.Image

internal data class ScreenRenderDestination(
    val graphics: GuiGraphicsExtractor,
    val metrics: ScreenMetrics,
    val placement: FramePlacement? = null,
)

internal interface ScreenFrameRenderer : FrameRenderer<ScreenRenderDestination> {
    val profiler: UiFrameProfiler?
    /** GPU copies of native targets for Compose; null where pixels must be read back instead. */
    val nativeSnapshots: NativeSnapshots?
        get() = null
}

internal interface NativeSnapshots {
    /** Whether native GUI work recorded in this frame is visible to [snapshot] in the same frame. */
    val immediate: Boolean

    /**
     * A Skia-owned GPU copy of the top-left [width]x[height] region of [texture]. Where not [immediate], the texture's
     * contents are consumed: redraw it completely before the next snapshot.
     */
    fun snapshot(texture: GpuTexture, width: Int, height: Int): Image

    fun release(image: Image)
}

internal fun createScreenRenderer(backend: RenderBackend, profiler: UiFrameProfiler? = null): ScreenFrameRenderer =
    when (backend) {
        RenderBackend.OPENGL -> OpenGlScreenFrameRenderer(profiler)
        RenderBackend.VULKAN -> VulkanScreenFrameRenderer(profiler)
        RenderBackend.CPU_RASTER -> CpuScreenFrameRenderer(profiler)
    }

internal fun configuredRenderBackend(value: String = System.getProperty("compixel.backend", "auto")): RenderBackend =
    when (value.lowercase(java.util.Locale.ROOT)) {
        "auto" -> if (minecraftUsesVulkan()) RenderBackend.VULKAN else RenderBackend.OPENGL
        "opengl" -> RenderBackend.OPENGL
        "vulkan" -> RenderBackend.VULKAN
        "cpu",
        "cpu_raster" -> RenderBackend.CPU_RASTER
        else -> error("Unknown CompixelUI backend '$value'; use auto, opengl, vulkan or cpu")
    }

/** Reload callbacks publish an epoch; the render thread owns retirement. */
internal object RendererResources {
    private val version = AtomicLong()
    val epoch: Long
        get() = version.get()

    fun reloaded() {
        version.incrementAndGet()
    }
}
