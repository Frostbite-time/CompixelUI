package dev.compixel.development

import com.mojang.blaze3d.platform.InputConstants
import com.mojang.blaze3d.systems.RenderSystem
import dev.compixel.forge.ComposeScreen
import dev.compixel.forge.render.RendererResources
import dev.compixel.forge.render.configuredRenderBackend
import dev.compixel.platform.Modifiers
import dev.compixel.render.RenderBackend
import dev.compixel.testing.suite.ScreenPixels
import java.io.File
import java.util.function.Consumer
import kotlin.math.roundToInt
import net.minecraft.client.InactivityFpsLimit
import net.minecraft.client.KeyboardHandler
import net.minecraft.client.Minecraft
import net.minecraft.client.Screenshot
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.PreeditEvent
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.Difficulty
import net.minecraft.world.level.GameType
import net.minecraft.world.level.LevelSettings
import net.minecraft.world.level.WorldDataConfiguration
import net.minecraft.world.level.levelgen.WorldOptions
import net.minecraft.world.level.levelgen.presets.WorldPresets
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.client.event.RenderTooltipEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.common.NeoForge
import org.lwjgl.sdl.SDLEvents
import org.lwjgl.sdl.SDLKeyboard
import org.lwjgl.sdl.SDLVideo

internal typealias SuiteComposeScreen = ComposeScreen

/** Every Minecraft 26.4 / NeoForge call the shared suite code needs, in one reviewable place. */
internal object SuitePlatform {
    fun nativeDrawingPreview(context: dev.compixel.forge.drawing.NativeDrawingContext) {
        net.minecraft.client.gui.screens.social.EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
            context.graphics,
            0,
            0,
            context.width,
            context.height,
            context.height / 3f,
            0f,
            checkNotNull(Minecraft.getInstance().player),
        )
    }

    const val MINECRAFT = "26.4"
    const val LOADER = "NeoForge"
    // SDL numbers mouse buttons from 1 and keys by scancode.
    const val MOUSE_LEFT = InputConstants.MOUSE_BUTTON_LEFT
    const val MOUSE_RIGHT = InputConstants.MOUSE_BUTTON_RIGHT
    const val KEY_A = InputConstants.KEY_A
    const val KEY_BACKSPACE = InputConstants.KEY_BACKSPACE
    const val KEY_ESCAPE = InputConstants.KEY_ESCAPE

    /** The modifier bits this version's key events carry for [modifiers]. */
    fun modifierBits(modifiers: Modifiers): Int =
        (if (modifiers.shift) InputConstants.MOD_SHIFT else 0) or
            (if (modifiers.control) InputConstants.MOD_CONTROL else 0) or
            (if (modifiers.alt) InputConstants.MOD_ALT else 0) or
            (if (modifiers.meta) InputConstants.MOD_SUPER else 0)

    private val minecraft
        get() = Minecraft.getInstance()

    private val window
        get() = minecraft.window.handle()

    val loaderProduction: Boolean
        get() = FMLEnvironment.isProduction()

    val backend: RenderBackend
        get() = configuredRenderBackend()

    val overlayActive: Boolean
        get() = minecraft.gui.overlay() != null

    val screen: Screen?
        get() = minecraft.gui.screen()

    val guiScale: Int
        get() = minecraft.window.guiScale

    /** Whether the vanilla HUD is hidden, as F1 toggles it. */
    var hudHidden: Boolean
        get() = minecraft.gui.hud.isHidden
        set(hidden) {
            if (hidden != minecraft.gui.hud.isHidden) minecraft.gui.hud.toggle()
        }

    val resourceEpoch: Long
        get() = RendererResources.epoch

    /** The UI warm-up: "pending", "running", "done", "failed" or "off"; and what it took once it ended. */
    val warmup: String
        get() = dev.compixel.forge.ClientWarmup.state

    val warmupSummary: String
        get() = dev.compixel.forge.ClientWarmup.summary

    /** Skia GPU contexts that exist now; every screen and HUD layer shares one. */
    val skiaContexts: Int
        get() = dev.compixel.forge.render.SkiaContexts.live

    val windowHidden: Boolean
        get() = SDLVideo.SDL_GetWindowFlags(window) and SDLVideo.SDL_WINDOW_HIDDEN != 0L

    val windowFocused: Boolean
        get() = minecraft.window.isFocused

    /** Whether the Compose host opened SDL text input, without which typed text never arrives. */
    fun textInputOpen(screen: Screen): Boolean =
        (screen as? SuiteComposeScreen)?.textInputOpen == true && SDLKeyboard.SDL_TextInputActive(window)

    /** Input method composition arrives as preedit events; [preedit] submits one as KeyboardHandler does. */
    val preeditSupported: Boolean
        get() = true

    fun preedit(screen: Screen, text: String?) =
        KeyboardHandler.submitPreeditEvent(screen, text?.let { PreeditEvent(it, it.length, listOf(it), 0) })

    fun setScreen(screen: Screen?) = minecraft.gui.setScreen(screen)

    fun defer(task: () -> Unit) = minecraft.schedule(Runnable(task))

    fun clearToasts() = minecraft.gui.toastManager().clear()

    /** The translation key of the category that holds the key mapping [name]. */
    fun keyCategory(name: String): String? =
        minecraft.options.keyMappings
            .firstOrNull { it.name == name }
            ?.category
            ?.label()
            ?.contents
            ?.let { (it as? TranslatableContents)?.key }

    fun setGuiScale(scale: Int) {
        minecraft.options.guiScale().set(scale)
        minecraft.resizeGui()
    }

    /**
     * Sizes the window for a [width] x [height] pixel framebuffer. SDL counts in screen points, which cover several
     * pixels on a Retina display.
     */
    fun setWindowSize(width: Int, height: Int) {
        val density = SDLVideo.SDL_GetWindowPixelDensity(window).roundToInt().coerceAtLeast(1)
        SDLVideo.SDL_SetWindowSize(window, width / density, height / density)
        SDLVideo.SDL_SyncWindow(window)
    }

    fun hideWindow() {
        SDLVideo.SDL_HideWindow(window)
        SDLVideo.SDL_SyncWindow(window)
        SDLEvents.SDL_PumpEvents()
    }

    /** Posts the same Screen key event a real F8 press produces; returns whether a handler consumed it. */
    fun pressPreviewKey(parent: Screen): Boolean {
        val key = InputConstants.KEY_F8
        val event =
            ScreenEvent.KeyPressed.Pre(
                parent,
                KeyEvent(key, SDLKeyboard.SDL_GetKeyFromScancode(key, 0, false), 0, false),
            )
        return NeoForge.EVENT_BUS.post(event).isCanceled
    }

    fun cancelTooltips(active: () -> Boolean): AutoCloseable {
        val listener = Consumer<RenderTooltipEvent.Pre> { if (active()) it.isCanceled = true }
        NeoForge.EVENT_BUS.addListener(listener)
        return AutoCloseable { NeoForge.EVENT_BUS.unregister(listener) }
    }

    /** Copies the last completed frame; 26.x delivers the pixels asynchronously on the render thread. */
    fun screenshot(file: File, done: (ScreenPixels) -> Unit) {
        Screenshot.takeScreenshot(minecraft.gameRenderer.mainRenderTarget()) { image ->
            image.use {
                it.writeToFile(file)
                done(
                    ScreenPixels(
                        it.width,
                        it.height,
                        IntArray(it.width * it.height) { index -> it.getPixel(index % it.width, index / it.width) },
                    )
                )
            }
        }
    }

    /** Pins pacing, layout and background work for the suites and returns the restore action. */
    fun prepareOptions(frameLimit: Int, width: Int, height: Int, guiScale: Int): () -> Unit {
        val options = minecraft.options
        val vsync = options.enableVsync().get()
        val limit = options.framerateLimit().get()
        val scale = options.guiScale().get()
        val distance = options.renderDistance().get()
        val inactivity = options.inactivityFpsLimit().get()
        val master = options.getSoundSourceOptionInstance(SoundSource.MASTER).get()
        val pause = options.pauseOnLostFocus
        options.enableVsync().set(false)
        options.framerateLimit().set(frameLimit)
        options.renderDistance().set(2)
        // The AFK limiter only sees real keyboard and mouse events, never the suites' Screen callbacks.
        options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED)
        options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0)
        options.pauseOnLostFocus = false
        setWindowSize(width, height)
        setGuiScale(guiScale)
        return {
            options.enableVsync().set(vsync)
            options.framerateLimit().set(limit)
            options.renderDistance().set(distance)
            options.inactivityFpsLimit().set(inactivity)
            options.getSoundSourceOptionInstance(SoundSource.MASTER).set(master)
            options.pauseOnLostFocus = pause
            setGuiScale(scale)
        }
    }

    fun device(): Map<String, Any?> =
        RenderSystem.getDevice().getDeviceInfo().let {
            linkedMapOf(
                "gpu" to it.name(),
                "vendor" to it.vendorName(),
                "driver" to it.driverInfo(),
                "api" to it.backendName(),
            )
        }

    fun resourcePacks(): List<String> = minecraft.resourcePackRepository.selectedPacks.map { it.id }

    fun createFlatWorld(name: String, parent: Screen) {
        val directory = minecraft.levelSource.baseDir.resolve(name).toFile()
        check(!directory.exists() || directory.deleteRecursively()) {
            "Cannot delete the previous test world $directory"
        }
        val settings =
            LevelSettings(
                name,
                GameType.CREATIVE,
                LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false),
                true,
                WorldDataConfiguration.DEFAULT,
            )
        minecraft
            .createWorldOpenFlows()
            .createFreshLevel(
                name,
                settings,
                WorldOptions(42L, false, false),
                { registries ->
                    registries
                        .lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT)
                        .value()
                        .createWorldDimensions()
                },
                parent,
            )
    }
}
