package dev.compixel.forge.render

import com.mojang.renderpearl.api.pipeline.RenderPipeline
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTextureView
import dev.compixel.host.ScreenMetrics
import dev.compixel.render.FramePlacement
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.state.gui.BlitRenderState
import org.joml.Matrix3x2f
import org.joml.Matrix3x2fc

// Skia stores premultiplied RGBA. The ordinary GUI blend multiplies RGB by alpha
// again, darkening translucent controls and text edges.
internal fun presentPremultiplied(
    destination: ScreenRenderDestination,
    view: GpuTextureView,
    sampler: GpuSampler,
    flipY: Boolean,
) {
    presentFrame(destination, RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, view, sampler, flipY)
}

internal fun presentFrame(
    destination: ScreenRenderDestination,
    pipeline: RenderPipeline,
    view: GpuTextureView,
    sampler: GpuSampler,
    flipY: Boolean,
) {
    val graphics = destination.graphics
    graphics.submitGuiElementRenderState(
        frameBlitRenderState(
            destination.metrics,
            graphics.pose(),
            pipeline,
            TextureSetup.singleTexture(view, sampler),
            graphics.peekScissorStack(),
            flipY,
            destination.placement,
        )
    )
}

internal fun frameBlitRenderState(
    metrics: ScreenMetrics,
    pose: Matrix3x2fc,
    pipeline: RenderPipeline,
    texture: TextureSetup,
    scissor: ScreenRectangle?,
    flipY: Boolean,
    placement: FramePlacement? = null,
): BlitRenderState {
    val x0 = placement?.x ?: 0
    val y0 = placement?.y ?: 0
    val x1 = if (placement != null) placement.x + placement.contentWidth else metrics.framebufferWidth
    val y1 = if (placement != null) placement.y + placement.contentHeight else metrics.framebufferHeight
    val u1 = placement?.uMax ?: 1f
    val vMax = placement?.vMax ?: 1f
    val v0 = if (flipY) 1f else 0f
    val v1 = if (flipY) 1f - vMax else vMax
    return BlitRenderState(
        pipeline,
        texture,
        // Minecraft projects GUI units at exactly guiScale pixels, not framebufferWidth / guiWidth.
        // Submit pixel dimensions and cancel that scale so rounded GUI sizes cannot stretch the frame.
        Matrix3x2f(pose).scale(metrics.renderCoordinate(1f)),
        x0,
        y0,
        x1,
        y1,
        0f,
        u1,
        v0,
        v1,
        -1,
        scissor,
    )
}
