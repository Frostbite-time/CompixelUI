package dev.compixel.forge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalFontFamilyResolver
import com.mojang.blaze3d.platform.InputConstants
import com.mojang.logging.LogUtils
import dev.compixel.bridge.NativeImageMailbox
import dev.compixel.forge.drawing.*
import dev.compixel.forge.input.toModifiers
import dev.compixel.forge.input.toMouseButton
import dev.compixel.forge.input.uiKey
import dev.compixel.forge.item.ItemIcon
import dev.compixel.forge.item.ItemTooltipMailbox
import dev.compixel.forge.item.LocalItemImages
import dev.compixel.forge.item.LocalItemTooltips
import dev.compixel.forge.item.NativeItemAtlas
import dev.compixel.forge.item.NativeItemOptions
import dev.compixel.forge.item.NativeItemStatistics
import dev.compixel.forge.item.NativeTooltipRenderer
import dev.compixel.forge.item.NativeTooltipStatistics
import dev.compixel.forge.render.RendererResources
import dev.compixel.forge.render.ScreenRenderDestination
import dev.compixel.forge.render.configuredRenderBackend
import dev.compixel.forge.render.createScreenRenderer
import dev.compixel.forge.resources.MinecraftResources
import dev.compixel.forge.theme.MinecraftColorSchemes
import dev.compixel.forge.theme.MinecraftSoundPlayer
import dev.compixel.forge.theme.SoundSchemeReloadListener
import dev.compixel.host.ScreenMetrics
import dev.compixel.host.UiLayer
import dev.compixel.host.UiLayerSurface
import dev.compixel.host.UiStateBinding
import dev.compixel.platform.KeyInput
import dev.compixel.platform.Modifiers
import dev.compixel.platform.SoundSpec
import dev.compixel.render.FramePlacement
import dev.compixel.render.NativeImageStatistics
import dev.compixel.render.RenderBackend
import dev.compixel.render.UiFrameProfiler
import dev.compixel.ui.UiDesign
import dev.compixel.ui.ore.theme.OreDesign
import dev.compixel.ui.resources.LocalResources
import dev.compixel.ui.theme.ColorSchemes
import dev.compixel.ui.theme.SoundSchemes
import kotlin.math.roundToInt
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen

/**
 * The shared [UiLayer] on Minecraft: the window, clipboard, click sound, item icons, tooltips and native drawings, and
 * Minecraft's input events. Every member runs on the client thread, as the content does.
 */
internal class ComposeLayer(
    renderBackend: RenderBackend = configuredRenderBackend(),
    private val guiUnitsPerDp: (framebufferWidth: Int, framebufferHeight: Int, guiScale: Int) -> Float = { _, _, _ ->
        1f
    },
    private val nativeItemOptions: NativeItemOptions = NativeItemOptions(),
    minimumUiDensity: Float = 1f,
    design: UiDesign = OreDesign(),
    private val nativeDrawingOptions: NativeDrawingOptions = NativeDrawingOptions(),
    windowFocused: () -> Boolean,
    screen: Screen? = null,
    /** Runs after each frame's layout and before its drawing; true when it changed state the content reads. */
    prepareFrameContent: () -> Boolean = { false },
    /** The content's game state, opened before each session composes and closed with it. */
    contentState: UiStateBinding,
    /** Closes the host when its content asks to. */
    closeHost: () -> Unit = {},
    /** Opens the color editor over the host; null where none can open, as in HUD layers. */
    openColorEditor: (() -> Unit)? = null,
    /** Handles external URIs opened via Compose's `LocalUriHandler`. */
    private val onOpenUri: (String) -> Unit = MinecraftUriHandler::openUri,
    content: @Composable () -> Unit,
) :
    UiLayer<GuiGraphics, ScreenRenderDestination>(
        renderBackend,
        minimumUiDensity,
        design,
        windowFocused,
        prepareFrameContent,
        contentState,
        closeHost,
        openColorEditor,
        content,
    ) {
    private val separateOverlays = screen != null
    private val focusProxy = screen?.let { ComposeFocusProxy(it, ::releaseKeyboardFocus) }

    override fun syncKeyboardFocus(focused: Boolean) {
        focusProxy?.sync(focused)
    }

    private val logger = LogUtils.getLogger()
    private val itemMailbox = NativeImageMailbox<ItemIcon> { it.id }
    private val drawingMailbox = NativeImageMailbox<NativeDrawing> { it.id }
    private val tooltipMailbox = ItemTooltipMailbox()
    // The latest session's, kept after it closes so their final statistics stay readable.
    private var nativeItems: NativeItemAtlas? = null
    private var nativeTooltips: NativeTooltipRenderer? = null
    private var nativeDrawings: NativeDrawingRenderer? = null

    val nativeItemStatistics: NativeItemStatistics
        get() = nativeItems?.statistics ?: NativeItemStatistics()

    val nativeTooltipStatistics: NativeTooltipStatistics
        get() = nativeTooltips?.statistics ?: NativeTooltipStatistics()

    val nativeDrawingStatistics: NativeImageStatistics
        get() = nativeDrawings?.statistics ?: NativeImageStatistics()

    val nativeTooltipBounds
        get() = tooltipMailbox.bounds

    override val thread = ClientThread

    override val framebufferWidth: Int
        get() = Minecraft.getInstance().window.width

    override val framebufferHeight: Int
        get() = Minecraft.getInstance().window.height

    override val guiScale: Float
        get() = Minecraft.getInstance().window.guiScale.toFloat()

    override fun guiUnitsPerDp(framebufferWidth: Int, framebufferHeight: Int, guiScale: Float): Float =
        guiUnitsPerDp(framebufferWidth, framebufferHeight, guiScale.roundToInt().coerceAtLeast(1))

    override var systemClipboard: String
        get() = Minecraft.getInstance().keyboardHandler.clipboard
        set(text) {
            Minecraft.getInstance().keyboardHandler.clipboard = text
        }

    override fun playSound(sound: SoundSpec) = MinecraftSoundPlayer.play(sound)

    override fun openUri(uri: String) = onOpenUri(uri)

    // Physical keys, as key events report them: vanilla's hasControlDown() means Command on macOS.
    override fun pointerModifiers() =
        Modifiers(
            Screen.hasShiftDown(),
            keyDown(InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL),
            Screen.hasAltDown(),
            keyDown(InputConstants.KEY_LWIN, InputConstants.KEY_RWIN),
        )

    private fun keyDown(left: Int, right: Int): Boolean {
        val window = Minecraft.getInstance().window.window
        return InputConstants.isKeyDown(window, left) || InputConstants.isKeyDown(window, right)
    }

    override val resourceEpoch: Long
        get() = RendererResources.epoch

    override val colorSchemes: ColorSchemes
        get() = MinecraftColorSchemes.current

    override val soundSchemes: SoundSchemes
        get() = SoundSchemeReloadListener.schemes

    override fun warn(message: String) = logger.warn("{}", message)

    override fun createSurface(profiler: UiFrameProfiler?): UiLayerSurface<ScreenRenderDestination> {
        val backend = createScreenRenderer(renderBackend, profiler)
        try {
            val items = NativeItemAtlas(backend, itemMailbox, nativeItemOptions)
            val drawings = NativeDrawingRenderer(backend, drawingMailbox, nativeDrawingOptions)
            val tooltips = NativeTooltipRenderer(backend, tooltipMailbox)
            nativeItems = items
            nativeDrawings = drawings
            nativeTooltips = tooltips
            return UiLayerSurface(
                backend,
                items,
                tooltips,
                drawings,
                createOverlayRenderer =
                    if (separateOverlays) ({ createScreenRenderer(renderBackend, profiler) }) else null,
            )
        } catch (error: Throwable) {
            backend.close()
            throw error
        }
    }

    override fun overlayDestination(
        graphics: GuiGraphics,
        metrics: ScreenMetrics,
        placement: FramePlacement,
    ): ScreenRenderDestination {
        return ScreenRenderDestination(graphics, metrics, placement)
    }

    override fun destination(graphics: GuiGraphics, metrics: ScreenMetrics) = ScreenRenderDestination(graphics, metrics)

    // No pointer cursor support: Minecraft 1.20.1 has no screen cursor API. The 26.x layers override
    // applyMainCursor/applyOverlayCursor here; keep this difference when comparing or syncing adapters.

    @Composable
    override fun ProvideContent(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalResources provides MinecraftResources.resources,
            LocalFontFamilyResolver provides MinecraftResources.resources.fontFamilyResolver,
            LocalItemImages provides itemMailbox,
            LocalNativeDrawings provides drawingMailbox,
            LocalItemTooltips provides tooltipMailbox,
            content = content,
        )
    }

    override fun dismissTransient() = tooltipMailbox.dismiss()

    // Native item capture draws through GuiGraphics; draw what the screen batched first.
    override fun beforePrepare(graphics: GuiGraphics?) {
        graphics?.flush()
    }

    // OpenGL composites directly, above everything batched so far.
    override fun beforePresent(graphics: GuiGraphics) = graphics.flush()

    override fun profileResources(profiler: UiFrameProfiler) {
        val items = nativeItems?.statistics ?: return
        profiler.resources(
            items.activeVariants,
            items.cachedImages,
            items.pendingImages,
            nativeTooltips?.statistics?.visible ?: false,
        )
    }

    fun press(x: Double, y: Double, button: Int): Boolean = press(x, y, button.toMouseButton())

    fun release(x: Double, y: Double, button: Int): Boolean = release(x, y, button.toMouseButton())

    fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
        key(KeyInput(uiKey(keyCode, scanCode), true, modifiers.toModifiers()))

    fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
        key(KeyInput(uiKey(keyCode, scanCode), false, modifiers.toModifiers()))

    fun charTyped(character: Char): Boolean = typeCharacter(character)

    // No IME support: Minecraft 1.20.1 has neither text input control nor preedit events. The 26.x
    // layers add text input and composition hooks here (see their MinecraftTextInput.kt); keep this
    // difference when comparing or syncing adapters.
}
