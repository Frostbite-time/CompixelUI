package dev.compixel.forge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalFontFamilyResolver
import com.mojang.blaze3d.platform.InputConstants
import com.mojang.blaze3d.platform.cursor.CursorType
import com.mojang.blaze3d.platform.cursor.CursorTypes
import com.mojang.logging.LogUtils
import dev.compixel.bridge.NativeImageMailbox
import dev.compixel.forge.drawing.*
import dev.compixel.forge.input.MinecraftTextInput
import dev.compixel.forge.input.toModifiers
import dev.compixel.forge.input.toMouseButton
import dev.compixel.forge.input.toUiKey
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
import dev.compixel.host.UiSession
import dev.compixel.host.UiStateBinding
import dev.compixel.platform.KeyInput
import dev.compixel.platform.Modifiers
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UiCursor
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
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.PreeditEvent // IME
import org.lwjgl.glfw.GLFW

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
    UiLayer<GuiGraphicsExtractor, ScreenRenderDestination>(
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

    // IME support (26.x only). Minecraft's text input and input method composition are handled in
    // MinecraftTextInput.kt; 1.20.1 and 1.21.1 have neither, so their layers lack every line marked
    // "IME". Keep those lines when comparing or syncing this file with the other adapters.
    private val textInput = MinecraftTextInput() // IME
    /** Whether Compose holds Minecraft's text input for a focused text field. */
    val textInputOpen: Boolean
        get() = textInput.open // IME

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

    // Physical keys, as key events report them, with Command (Super) as meta.
    override fun pointerModifiers() =
        Minecraft.getInstance().let {
            Modifiers(
                it.hasShiftDown(),
                it.hasControlDown(),
                it.hasAltDown(),
                InputConstants.isKeyDown(it.window, InputConstants.KEY_LSUPER) ||
                    InputConstants.isKeyDown(it.window, InputConstants.KEY_RSUPER),
            )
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
            val items = NativeItemAtlas(itemMailbox, nativeItemOptions, backend.nativeSnapshots)
            val drawings = NativeDrawingRenderer(drawingMailbox, nativeDrawingOptions, backend.nativeSnapshots)
            val tooltips = NativeTooltipRenderer(tooltipMailbox, backend.nativeSnapshots)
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
        graphics: GuiGraphicsExtractor,
        metrics: ScreenMetrics,
        placement: FramePlacement,
    ): ScreenRenderDestination {
        graphics.nextStratum()
        return ScreenRenderDestination(graphics, metrics, placement)
    }

    override fun destination(graphics: GuiGraphicsExtractor, metrics: ScreenMetrics) =
        ScreenRenderDestination(graphics, metrics)

    override fun applyMainCursor(graphics: GuiGraphicsExtractor, cursor: UiCursor) {
        if (separateOverlays && cursor != UiCursor.DEFAULT) {
            graphics.requestCursor(cursor.toMinecraftCursor())
        }
    }

    override fun applyOverlayCursor(graphics: GuiGraphicsExtractor, cursor: UiCursor) {
        if (separateOverlays) {
            graphics.requestCursor(cursor.toMinecraftCursor())
        }
    }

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

    override fun afterFrame(session: UiSession, metrics: ScreenMetrics) = textInput.afterFrame(session, metrics) // IME

    override fun discardComposition(session: UiSession?) = textInput.discardComposition(session) // IME

    override fun beforeClose() = textInput.close() // IME

    override fun profileResources(profiler: UiFrameProfiler) {
        val items = nativeItems?.statistics ?: return
        profiler.resources(
            items.activeVariants,
            items.cachedImages,
            items.pendingImages,
            nativeTooltips?.statistics?.visible ?: false,
        )
    }

    /** Records and renders the next frame during extraction, before anything beneath Compose is extracted. */
    fun prepare(width: Int, height: Int) = prepare(null, width, height)

    fun press(x: Double, y: Double, button: Int): Boolean = press(x, y, button.toMouseButton())

    fun release(x: Double, y: Double, button: Int): Boolean = release(x, y, button.toMouseButton())

    fun keyPressed(event: KeyEvent): Boolean = key(KeyInput(event.toUiKey(), true, event.modifiers().toModifiers()))

    fun keyReleased(event: KeyEvent): Boolean = key(KeyInput(event.toUiKey(), false, event.modifiers().toModifiers()))

    fun charTyped(event: CharacterEvent): Boolean = typeText(event.codepointAsString())

    /** IME: called by the host after its native focus changes; see [MinecraftTextInput]. */
    fun nativeFocusChanged(focused: Boolean) = textInput.nativeFocusChanged(session, focused) // IME

    /** IME: the input method's composition for the focused text field; see [MinecraftTextInput]. */
    fun preedit(event: PreeditEvent?): Boolean = textInput.preedit(session, event) // IME
}

private val resizeNwseCursor: CursorType by lazy {
    CursorType.createStandardCursor(GLFW.GLFW_RESIZE_NWSE_CURSOR, "resize_nwse", CursorTypes.RESIZE_ALL)
}

private val resizeNeswCursor: CursorType by lazy {
    CursorType.createStandardCursor(GLFW.GLFW_RESIZE_NESW_CURSOR, "resize_nesw", CursorTypes.RESIZE_ALL)
}

private fun UiCursor.toMinecraftCursor(): CursorType =
    when (this) {
        UiCursor.DEFAULT -> CursorType.DEFAULT
        UiCursor.HAND -> CursorTypes.POINTING_HAND
        UiCursor.TEXT -> CursorTypes.IBEAM
        UiCursor.CROSSHAIR -> CursorTypes.CROSSHAIR
        UiCursor.RESIZE_NS -> CursorTypes.RESIZE_NS
        UiCursor.RESIZE_EW -> CursorTypes.RESIZE_EW
        UiCursor.RESIZE_NWSE -> resizeNwseCursor
        UiCursor.RESIZE_NESW -> resizeNeswCursor
        UiCursor.RESIZE_ALL -> CursorTypes.RESIZE_ALL
        UiCursor.NOT_ALLOWED -> CursorTypes.NOT_ALLOWED
    }
