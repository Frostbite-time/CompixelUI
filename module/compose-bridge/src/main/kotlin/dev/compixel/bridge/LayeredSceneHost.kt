@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@file:Suppress("DEPRECATION")

package dev.compixel.bridge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.areAnyPressed
import androidx.compose.ui.platform.FrameRecomposer
import androidx.compose.ui.platform.PlatformContext
import androidx.compose.ui.scene.ComposeScene
import androidx.compose.ui.scene.ComposeSceneContext
import androidx.compose.ui.scene.ComposeSceneLayer
import androidx.compose.ui.scene.PlatformLayersComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.round
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import dev.compixel.platform.UiCursor
import dev.compixel.platform.Viewport
import dev.compixel.render.FramePlacement
import dev.compixel.render.RecordedFrame
import kotlin.math.ceil
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect

/** One host and frame clock for all roots. Only the output policy differs between screens and HUDs. */
internal class LayeredSceneHost(
    private val recomposer: FrameRecomposer,
    private val platform: (SessionTextInput, (UiCursor) -> Unit) -> PlatformContext,
    initialDensity: Density,
    initialSize: IntSize,
    private val onDirty: () -> Unit,
) : AutoCloseable {
    private var size: IntSize = initialSize
    private var layoutDirection: LayoutDirection = LayoutDirection.Ltr
    private var showLayoutBounds: Boolean = false

    private val layers = ArrayList<OverlayLayer>()
    private var mainDirty = true
    private var overlayDirty = false
    private var overlayBoundsMoved = false
    private var lastOverlayPlacement: FramePlacement? = null
    private var lastOverlaySingleLayerBounds: IntRect? = null
    private var lastOverlayBucketWidth = 0
    private var lastOverlayBucketHeight = 0

    private var gestureTarget: ComposeScene? = null
    // An outside press belongs to the layer that stopped it, even if it closes before release.
    private var outsideOwner: OverlayLayer? = null
    private var outsideButton: PointerButton? = null
    var overlayGesture = false
        private set

    private var lastHoverTarget: ComposeScene? = null
    private var pointerPosition = Offset.Unspecified
    private var pointerTime = 0L
    private var pointerModifiers = PointerKeyboardModifiers()

    private val focusedLayer
        get() = layers.lastOrNull { it.focusable }

    /** Interactive overlays participate in keyboard routing; passive visual layers never do. */
    val hasKeyboardOverlay: Boolean
        get() = focusedLayer != null

    val keyboardOwner: Any?
        get() = focusedLayer?.inputToken

    val modal: Boolean
        get() = layers.isNotEmpty() && layers.any { it.consumePointerInputOutside }

    val textInput
        get() = focusedLayer?.context?.input ?: mainContext.input

    // Each root owns its IME session, hovered pointer cursor and Back input. A modal may suspend a
    // field without destroying its focus or selection.
    private inner class Context : ComposeSceneContext {
        val input = SessionTextInput()
        val back = LayerBack()
        var cursor: UiCursor = UiCursor.DEFAULT
        override val platformContext = platform(input) { cursor = it }

        @Composable
        fun Content(content: @Composable () -> Unit) {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides back, content = content)
        }

        override fun createLayer(
            density: Density,
            layoutDirection: LayoutDirection,
            focusable: Boolean,
            consumePointerInputOutside: Boolean,
        ): ComposeSceneLayer {
            if (focusable) textInput.setComposing(null)
            val layer = OverlayLayer(density, layoutDirection, focusable, consumePointerInputOutside)
            layers.add(layer)
            invalidateOverlay()
            return layer
        }
    }

    private val mainContext = Context()
    private val mainScene: ComposeScene =
        PlatformLayersComposeScene(
            frameRecomposer = recomposer,
            density = initialDensity,
            layoutDirection = layoutDirection,
            size = initialSize,
            composeSceneContext = mainContext,
            invalidateLayout = { invalidateMain() },
            invalidateDraw = { invalidateMain() },
        )

    private fun invalidateMain() {
        mainDirty = true
        onDirty()
    }

    private fun invalidateOverlay() {
        overlayDirty = true
        onDirty()
    }

    private inner class OverlayLayer(
        initialDensity: Density,
        initialLayoutDirection: LayoutDirection,
        focusable: Boolean,
        override var consumePointerInputOutside: Boolean,
    ) : ComposeSceneLayer {
        val inputToken = Any()
        var closed = false
            private set

        val context = Context()
        override var focusable = focusable
            set(value) {
                if (field == value) return
                textInput.setComposing(null)
                field = value
            }

        var onPreviewKey: ((KeyEvent) -> Boolean)? = null
        var onKey: ((KeyEvent) -> Boolean)? = null
        var onOutsidePointer: ((PointerEventType, PointerButton?) -> Unit)? = null

        val scene: ComposeScene =
            PlatformLayersComposeScene(
                    frameRecomposer = recomposer,
                    density = initialDensity,
                    layoutDirection = initialLayoutDirection,
                    size = this@LayeredSceneHost.size,
                    composeSceneContext = context,
                    invalidateLayout = { invalidateOverlay() },
                    invalidateDraw = { invalidateOverlay() },
                )
                .also {
                    it.showLayoutBounds = this@LayeredSceneHost.showLayoutBounds
                }

        override var density: Density
            get() = scene.density
            set(value) {
                if (scene.density == value) return
                scene.density = value
                invalidateOverlay()
            }

        override var layoutDirection: LayoutDirection
            get() = scene.layoutDirection
            set(value) {
                if (scene.layoutDirection == value) return
                scene.layoutDirection = value
                invalidateOverlay()
            }

        override var boundsInWindow: IntRect = IntRect.Zero
            set(value) {
                if (field != value) {
                    val translationOnly = !field.isEmpty && field.width == value.width && field.height == value.height
                    field = value
                    if (translationOnly) {
                        overlayBoundsMoved = true
                        onDirty()
                    } else {
                        invalidateOverlay()
                    }
                }
            }

        override var compositionLocalContext: CompositionLocalContext?
            get() = scene.compositionLocalContext
            set(value) {
                if (scene.compositionLocalContext == value) return
                scene.compositionLocalContext = value
                invalidateOverlay()
            }

        override var scrimColor: Color? = null
            set(value) {
                if (field != value) {
                    field = value
                    invalidateMain()
                    invalidateOverlay()
                }
            }

        override fun setContent(parentCompositionContext: CompositionContext, content: @Composable () -> Unit) {
            scene.setContent(parentCompositionContext) { context.Content(content) }
            invalidateOverlay()
        }

        override fun setKeyEventListener(
            onPreviewKeyEvent: ((KeyEvent) -> Boolean)?,
            onKeyEvent: ((KeyEvent) -> Boolean)?,
        ) {
            onPreviewKey = onPreviewKeyEvent
            onKey = onKeyEvent
        }

        override fun setOutsidePointerEventListener(
            onOutsidePointerEvent: ((PointerEventType, PointerButton?) -> Unit)?
        ) {
            onOutsidePointer = onOutsidePointerEvent
        }

        override fun calculateLocalPosition(positionInWindow: IntOffset): IntOffset = positionInWindow

        override fun close() {
            if (closed) return
            closed = true
            if (gestureTarget === scene) gestureTarget = null
            if (outsideOwner === this) outsideOwner = null
            if (lastHoverTarget === scene) lastHoverTarget = null
            context.cursor = UiCursor.DEFAULT
            layers.remove(this)
            try {
                scene.close()
            } finally {
                context.back.close()
            }
            if (scrimColor != null) invalidateMain()
            invalidateOverlay()
        }
    }

    private val hasOverlayLayers
        get() = layers.isNotEmpty()

    val hasPendingMeasureOrLayout: Boolean
        get() = mainScene.hasPendingMeasureOrLayout || layers.any { it.scene.hasPendingMeasureOrLayout }

    val hasPendingDraw: Boolean
        get() =
            mainDirty ||
                overlayDirty ||
                overlayBoundsMoved ||
                mainScene.hasPendingDraw ||
                layers.any { it.scene.hasPendingDraw }

    val hasFocus: Boolean
        get() = (focusedLayer?.scene ?: mainScene).focusManager.hasFocus

    private fun contextFor(scene: ComposeScene?): Context? {
        if (scene == null) return null
        if (scene === mainScene) return mainContext
        return layers.firstOrNull { it.scene === scene }?.context
    }

    private val pointerOwnerScene: ComposeScene?
        get() = gestureTarget ?: lastHoverTarget

    /** Cursor requested by the scene root currently owning pointer hover or drag capture. */
    val cursor: UiCursor
        get() = contextFor(pointerOwnerScene)?.cursor ?: UiCursor.DEFAULT

    /**
     * True when an overlay layer owns pointer hover/capture, or blocks pointer input outside its bounds (such as over a
     * modal dialog scrim).
     */
    val overlayOwnsPointer: Boolean
        get() {
            if (overlayGesture) return true
            val owner = pointerOwnerScene
            if (owner != null) return owner !== mainScene
            return pointerPosition != Offset.Unspecified && layers.any { it.focusable || it.consumePointerInputOutside }
        }

    fun releaseFocus() {
        mainScene.focusManager.releaseFocus()
        mainContext.input.stopInput()
        for (layer in layers.toList()) {
            layer.scene.focusManager.releaseFocus()
            layer.context.input.stopInput()
        }
    }

    fun takeFocus(direction: FocusDirection): Boolean {
        val target = focusedLayer?.scene ?: mainScene
        return target.focusManager.takeFocus(direction)
    }

    fun setContent(content: @Composable () -> Unit) {
        mainScene.setContent { mainContext.Content(content) }
        mainDirty = true
    }

    fun resize(newDensity: Density, newSize: IntSize) {
        size = newSize
        mainScene.density = newDensity
        mainScene.size = newSize
        for (layer in layers.toList()) {
            layer.scene.density = newDensity
            layer.scene.size = newSize
        }
        lastOverlayPlacement = null
        lastOverlaySingleLayerBounds = null
        lastOverlayBucketWidth = 0
        lastOverlayBucketHeight = 0
        overlayBoundsMoved = false
        mainDirty = true
        if (hasOverlayLayers) overlayDirty = true
    }

    fun configure(rtl: Boolean, layoutBounds: Boolean) {
        val dir = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        layoutDirection = dir
        showLayoutBounds = layoutBounds
        mainScene.layoutDirection = dir
        mainScene.showLayoutBounds = layoutBounds
        for (layer in layers.toList()) {
            layer.scene.layoutDirection = dir
            layer.scene.showLayoutBounds = layoutBounds
        }
        mainDirty = true
        if (hasOverlayLayers) overlayDirty = true
    }

    fun invalidateAll() {
        mainDirty = true
        if (hasOverlayLayers) overlayDirty = true
    }

    fun measureAndLayout() {
        mainScene.measureAndLayout()
        // Re-check layers.size because layout of a layer may attach or detach another layer.
        var i = 0
        while (i < layers.size) {
            layers[i].scene.measureAndLayout()
            i++
        }
        // A modal opened mid-drag must cancel the old gesture, without giving its release to the modal.
        val captured = gestureTarget
        if (captured != null) {
            for (index in layers.lastIndex downTo 0) {
                val layer = layers[index]
                if (layer.scene === captured) break
                if (layer.consumePointerInputOutside) {
                    gestureTarget = null
                    overlayGesture = true
                    captured.cancelPointerInput()
                    break
                }
            }
        }
        // A new modal or a moving popup can change the hovered root without a GLFW move.
        // Route the exit before a pending tooltip on the covered control can finish its delay.
        if (pointerPosition != Offset.Unspecified && pointerTarget(pointerPosition) !== lastHoverTarget) {
            sendPointerEvent(
                PointerEventType.Move,
                pointerPosition,
                Offset.Zero,
                pointerTime,
                PointerButtons(),
                pointerModifiers,
                null,
            )
        }
    }

    // SrcAtop preserves destination alpha. Apply the same tint to the main image and to the
    // overlays already below each dialog, so the game remains visible through transparent pixels.
    private fun drawScrim(layer: OverlayLayer, canvas: Canvas, w: Float, h: Float) {
        val scrim = layer.scrimColor ?: return
        if (scrim.alpha == 0f) return
        val paint =
            Paint().apply {
                color = scrim
                blendMode = BlendMode.SrcAtop
            }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawLayer(layer: OverlayLayer, canvas: Canvas, w: Float, h: Float) {
        drawScrim(layer, canvas, w, h)
        layer.scene.draw(canvas)
    }

    /** Records a single combined frame (main + all layers in Z-order) for single-surface callers. */
    fun recordCombined(viewport: Viewport, force: Boolean, nextGeneration: () -> Long): RecordedFrame? {
        val needed = force || hasPendingDraw
        if (!needed) return null
        if (hasPendingMeasureOrLayout) measureAndLayout()
        mainDirty = false
        overlayDirty = false
        overlayBoundsMoved = false
        val w = viewport.width.toFloat()
        val h = viewport.height.toFloat()
        return PictureRecorder().use { recorder ->
            val skCanvas = recorder.beginRecording(Rect.makeWH(w, h))
            val canvas = skCanvas.asComposeCanvas()
            mainScene.draw(canvas)
            for (layer in layers.toList()) {
                drawLayer(layer, canvas, w, h)
            }
            RecordedFrame(nextGeneration(), viewport, recorder.finishRecordingAsPicture())
        }
    }

    /** Records main and overlay planes independently, skipping whichever plane is clean. */
    fun recordSplit(
        viewport: Viewport,
        forceMain: Boolean,
        forceOverlay: Boolean,
        nextGeneration: () -> Long,
    ): RecordedLayers {
        if (hasPendingMeasureOrLayout) measureAndLayout()
        val overlayLayers = layers.toList()
        val hasOverlay = overlayLayers.isNotEmpty()

        val w = viewport.width.toFloat()
        val h = viewport.height.toFloat()

        val needMain = forceMain || mainDirty || mainScene.hasPendingDraw
        val mainFrame =
            if (needMain) {
                mainDirty = false
                PictureRecorder().use { recorder ->
                    val skCanvas = recorder.beginRecording(Rect.makeWH(w, h))
                    val canvas = skCanvas.asComposeCanvas()

                    mainScene.draw(canvas)
                    for (layer in overlayLayers) drawScrim(layer, canvas, w, h)
                    RecordedFrame(nextGeneration(), viewport, recorder.finishRecordingAsPicture())
                }
            } else {
                null
            }

        if (!hasOverlay) {
            overlayDirty = false
            overlayBoundsMoved = false
            lastOverlayPlacement = null
            lastOverlaySingleLayerBounds = null
            return RecordedLayers(mainFrame, null, overlayPlacement = null)
        }

        try {
            val placement = computeOverlayPlacement(viewport, overlayLayers)
            val prevPlacement = lastOverlayPlacement
            val prevSingleBounds = lastOverlaySingleLayerBounds
            val singleLayer = if (overlayLayers.size == 1) overlayLayers[0] else null
            val canReuseTranslated =
                !forceOverlay &&
                    !overlayDirty &&
                    singleLayer != null &&
                    (singleLayer.scrimColor == null || singleLayer.scrimColor!!.alpha <= 0f) &&
                    !singleLayer.scene.hasPendingDraw &&
                    prevPlacement != null &&
                    prevSingleBounds != null &&
                    placement.contentWidth == prevPlacement.contentWidth &&
                    placement.contentHeight == prevPlacement.contentHeight &&
                    placement.surfaceWidth == prevPlacement.surfaceWidth &&
                    placement.surfaceHeight == prevPlacement.surfaceHeight &&
                    (placement.x - singleLayer.boundsInWindow.left) == (prevPlacement.x - prevSingleBounds.left) &&
                    (placement.y - singleLayer.boundsInWindow.top) == (prevPlacement.y - prevSingleBounds.top)

            val overlayFrame =
                if (canReuseTranslated) {
                    overlayBoundsMoved = false
                    lastOverlayPlacement = placement
                    lastOverlaySingleLayerBounds = singleLayer.boundsInWindow
                    null
                } else {
                    val needOverlay =
                        forceOverlay ||
                            overlayDirty ||
                            overlayBoundsMoved ||
                            overlayLayers.any { it.scene.hasPendingDraw } ||
                            prevPlacement == null ||
                            placement != prevPlacement
                    if (needOverlay) {
                        overlayDirty = false
                        overlayBoundsMoved = false
                        lastOverlayBucketWidth = placement.surfaceWidth
                        lastOverlayBucketHeight = placement.surfaceHeight
                        lastOverlayPlacement = placement
                        lastOverlaySingleLayerBounds = singleLayer?.boundsInWindow
                        val overlayViewport =
                            Viewport(placement.surfaceWidth, placement.surfaceHeight, viewport.density)
                        PictureRecorder().use { recorder ->
                            val skCanvas =
                                recorder.beginRecording(
                                    Rect.makeWH(placement.surfaceWidth.toFloat(), placement.surfaceHeight.toFloat())
                                )
                            skCanvas.clipRect(
                                Rect.makeWH(placement.contentWidth.toFloat(), placement.contentHeight.toFloat())
                            )
                            if (placement.x != 0 || placement.y != 0) {
                                skCanvas.translate(-placement.x.toFloat(), -placement.y.toFloat())
                            }
                            val canvas = skCanvas.asComposeCanvas()
                            for (layer in overlayLayers) {
                                drawLayer(layer, canvas, w, h)
                            }
                            RecordedFrame(nextGeneration(), overlayViewport, recorder.finishRecordingAsPicture())
                        }
                    } else {
                        null
                    }
                }

            return RecordedLayers(mainFrame, overlayFrame, overlayPlacement = placement)
        } catch (error: Throwable) {
            mainFrame?.close()
            throw error
        }
    }

    /**
     * Computes a tight-bounds, bucket-sized [FramePlacement] for active overlay layers. Falls back to full-screen when
     * an overlay has not reported non-empty bounds.
     */
    private fun computeOverlayPlacement(viewport: Viewport, overlayLayers: List<OverlayLayer>): FramePlacement {
        val fullW = viewport.width
        val fullH = viewport.height
        val fullScreen = FramePlacement(0, 0, fullW, fullH, fullW, fullH)
        if (overlayLayers.any { it.boundsInWindow.isEmpty }) {
            return fullScreen
        }

        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxY = Int.MIN_VALUE
        for (layer in overlayLayers) {
            val b = layer.boundsInWindow
            if (b.left < minX) minX = b.left
            if (b.top < minY) minY = b.top
            if (b.right > maxX) maxX = b.right
            if (b.bottom > maxY) maxY = b.bottom
        }

        val pad = ceil(OVERLAY_SHADOW_PADDING_DP * viewport.density).toInt().coerceAtLeast(MIN_OVERLAY_PADDING_PX)
        val left = (minX - pad).coerceIn(0, fullW)
        val top = (minY - pad).coerceIn(0, fullH)
        val right = (maxX + pad).coerceIn(0, fullW)
        val bottom = (maxY + pad).coerceIn(0, fullH)
        val contentW = right - left
        val contentH = bottom - top
        if (contentW <= 0 || contentH <= 0) return fullScreen

        val neededW = bucketDimension(contentW, fullW)
        val neededH = bucketDimension(contentH, fullH)
        val reuseBucket =
            lastOverlayBucketWidth in contentW..fullW &&
                lastOverlayBucketHeight in contentH..fullH &&
                lastOverlayBucketWidth <= maxOf(neededW * 2, MIN_REUSE_CEILING_PX) &&
                lastOverlayBucketHeight <= maxOf(neededH * 2, MIN_REUSE_CEILING_PX)
        val surfaceW = if (reuseBucket) lastOverlayBucketWidth else neededW
        val surfaceH = if (reuseBucket) lastOverlayBucketHeight else neededH
        return FramePlacement(left, top, contentW, contentH, surfaceW, surfaceH)
    }

    private companion object {
        const val OVERLAY_SHADOW_PADDING_DP = 24f
        const val MIN_OVERLAY_PADDING_PX = 16
        const val OVERLAY_BUCKET_STEP_PX = 128
        const val MIN_REUSE_CEILING_PX = 256

        fun bucketDimension(content: Int, maxDimension: Int): Int {
            val rounded = ((content + OVERLAY_BUCKET_STEP_PX - 1) / OVERLAY_BUCKET_STEP_PX) * OVERLAY_BUCKET_STEP_PX
            return rounded.coerceIn(content.coerceAtLeast(1), maxDimension.coerceAtLeast(1))
        }
    }

    // A hit targets one scene, a scrim consumes without targeting a scene, and a miss reaches main.
    // Only a press may invoke callbacks that mutate the stack. Ordinary hit tests allocate nothing.
    private fun pointerTarget(
        position: Offset,
        press: Boolean = false,
        notify: Boolean = false,
        button: PointerButton? = null,
    ): ComposeScene? {
        if (layers.isEmpty()) return mainScene
        val point = position.round()
        val stack = if (notify) layers.toList() else layers
        for (i in stack.lastIndex downTo 0) {
            val layer = stack[i]
            if (layer.closed) continue
            if (layer.boundsInWindow.contains(point)) return layer.scene
            val blocks = layer.consumePointerInputOutside || (!press && layer.focusable)
            if (notify) {
                if (blocks) {
                    outsideOwner = layer
                    outsideButton = button
                }
                layer.onOutsidePointer?.invoke(PointerEventType.Press, button)
            }
            if (blocks) return null
        }
        return mainScene
    }

    fun overlayAt(position: Offset, press: Boolean): Boolean {
        if (press && (overlayGesture || gestureTarget != null)) return overlayGesture
        return pointerTarget(position, press) !== mainScene
    }

    fun sendPointerEvent(
        eventType: PointerEventType,
        position: Offset,
        scrollDelta: Offset,
        timeMillis: Long,
        buttons: PointerButtons,
        keyboardModifiers: PointerKeyboardModifiers,
        button: PointerButton?,
    ) {
        pointerPosition =
            if (buttons.areAnyPressed || eventType == PointerEventType.Exit) Offset.Unspecified else position
        pointerTime = timeMillis
        pointerModifiers = keyboardModifiers
        fun dispatch(target: ComposeScene?, type: PointerEventType = eventType) {
            target?.sendPointerEvent(
                eventType = type,
                position = position,
                scrollDelta = scrollDelta,
                timeMillis = timeMillis,
                type = PointerType.Mouse,
                buttons = buttons,
                keyboardModifiers = keyboardModifiers,
                button = button,
            )
        }

        fun hover(target: ComposeScene?) {
            if (lastHoverTarget !== target) {
                val previous = lastHoverTarget
                dispatch(previous, PointerEventType.Exit)
                contextFor(previous)?.cursor = UiCursor.DEFAULT
                lastHoverTarget = target
                dispatch(target, PointerEventType.Enter)
            } else if (eventType == PointerEventType.Move) dispatch(target)
        }

        when (eventType) {
            PointerEventType.Exit -> hover(null)
            PointerEventType.Move -> hover(if (buttons.areAnyPressed) gestureTarget else pointerTarget(position))
            PointerEventType.Press -> {
                // Capture lasts until all buttons are up, including drags across popup boundaries.
                if (gestureTarget == null && !overlayGesture) {
                    gestureTarget = pointerTarget(position, press = true, notify = true, button = button)
                    overlayGesture = gestureTarget !== mainScene
                }
                dispatch(gestureTarget)
            }
            PointerEventType.Release -> {
                dispatch(gestureTarget)
                val outside = outsideOwner
                if (outside != null && button == outsideButton) {
                    outsideOwner = null
                    if (outside === focusedLayer && pointerTarget(position) == null) {
                        outside.onOutsidePointer?.invoke(eventType, button)
                    }
                }
                if (!buttons.areAnyPressed) {
                    gestureTarget = null
                    overlayGesture = false
                    outsideOwner = null
                    hover(pointerTarget(position))
                }
            }
            else -> dispatch(pointerTarget(position))
        }
    }

    fun cancelPointerInput() {
        pointerPosition = Offset.Unspecified
        overlayGesture = false
        outsideOwner = null
        gestureTarget = null
        lastHoverTarget = null
        mainContext.cursor = UiCursor.DEFAULT
        mainScene.cancelPointerInput()
        for (layer in layers.toList()) {
            layer.context.cursor = UiCursor.DEFAULT
            layer.scene.cancelPointerInput()
        }
    }

    fun sendKeyEvent(event: KeyEvent): Boolean {
        val focusedLayer = this.focusedLayer
        val back = event.type == KeyEventType.KeyDown && event.key == Key.Escape
        if (focusedLayer != null) {
            if (!focusedLayer.scene.focusManager.hasFocus && event.key != Key.Escape) {
                focusedLayer.scene.focusManager.takeFocus(FocusDirection.Next)
            }
            if (focusedLayer.onPreviewKey?.invoke(event) == true) return true
            if (focusedLayer.scene.sendKeyEvent(event)) return true
            if (focusedLayer.onKey?.invoke(event) == true) return true
            // A layer can handle Back without focusing an individual control. Never ask a different
            // root to handle this key: Compose registers native Popup/Dialog defaults in their parent.
            return back && !focusedLayer.closed && focusedLayer.context.back.dispatch()
        }
        return mainScene.sendKeyEvent(event) || (back && mainContext.back.dispatch())
    }

    override fun close() {
        for (layer in layers.toList()) {
            layer.close()
        }
        try {
            mainScene.close()
        } finally {
            mainContext.back.close()
        }
    }
}

private class LayerBack : NavigationEventDispatcherOwner, NavigationEventInput(), AutoCloseable {
    private var unhandled = false
    override val navigationEventDispatcher = NavigationEventDispatcher(onBackCompletedFallback = { unhandled = true })
    private var hasEnabledHandlers = false

    init {
        navigationEventDispatcher.addInput(this)
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        this.hasEnabledHandlers = hasEnabledHandlers
    }

    fun dispatch(): Boolean {
        if (!hasEnabledHandlers) return false
        // NavigationEventInput reports both directions. A forward-only listener does not own Back.
        unhandled = false
        dispatchOnBackCompleted()
        return !unhandled
    }

    override fun close() {
        hasEnabledHandlers = false
        navigationEventDispatcher.dispose()
    }
}
