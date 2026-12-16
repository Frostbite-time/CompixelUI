package dev.compixel.forge

import dev.compixel.forge.constants.CompixelGuiLayers
import dev.compixel.forge.render.FrameRetirement
import dev.compixel.forge.render.RendererResources
import dev.compixel.forge.resources.BuiltinResources
import dev.compixel.forge.resources.MinecraftResources
import dev.compixel.forge.theme.ColorEditorScreen
import dev.compixel.forge.theme.ColorSchemeReloadListener
import dev.compixel.forge.theme.MinecraftColorSchemes
import dev.compixel.forge.theme.SoundSchemeReloadListener
import dev.compixel.ui.ore.theme.OreDesign
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.client.gui.IConfigScreenFactory
import net.neoforged.neoforge.common.NeoForge

internal object ClientBootstrap {
    fun register(modEventBus: IEventBus, container: ModContainer) {
        // The player's scheme choices and colors, which the color editor saves.
        MinecraftColorSchemes.store.reload()
        // The mod list's Config button opens the color editor for CompixelUI's own Ore schemes.
        container.registerExtensionPoint(
            IConfigScreenFactory::class.java,
            IConfigScreenFactory { _, parent ->
                ColorEditorScreen(parent, OreDesign())
            },
        )
        NeoForge.EVENT_BUS.addListener(dev.compixel.forge.sync.ClientMenuSync::tick)
        NeoForge.EVENT_BUS.addListener(FrameRetirement::finish)
        NeoForge.EVENT_BUS.addListener(FrameRetirement::shutdown)
        NeoForge.EVENT_BUS.addListener(::tick)
        NeoForge.EVENT_BUS.addListener(::leaveWorld)
        OverlayEvents.register(NeoForge.EVENT_BUS)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ::prepareScreen)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ::renderScreenOverlay)
        // The warm-up takes one step in each frame a screen draws; in the world, the exit layer gives it its frames.
        NeoForge.EVENT_BUS.addListener(::warmUp)
        modEventBus.addListener(::registerReloadListeners)
        modEventBus.addListener(BuiltinResources::register)
        modEventBus.addListener(::registerLayers)
        modEventBus.addListener(dev.compixel.forge.drawing.NativePictureRenderers::registered)
    }

    private fun registerReloadListeners(event: AddClientReloadListenersEvent) {
        event.addListener(Identifier.fromNamespaceAndPath("compixel", "schemes"), ColorSchemeReloadListener)
        event.addListener(Identifier.fromNamespaceAndPath("compixel", "sounds"), SoundSchemeReloadListener)
        event.addListener(
            Identifier.fromNamespaceAndPath("compixel", "renderer_resources"),
            ResourceManagerReloadListener {
                MinecraftResources.resources.reload()
                RendererResources.reloaded()
            },
        )
    }

    // Screens play their exits above every HUD layer.
    private fun registerLayers(event: RegisterHudLayersEvent) =
        event.registerAboveAll(CompixelGuiLayers.SCREEN_EXITS, ScreenExits)

    // Capture native images before screen animations can affect their cached pixels.
    private fun prepareScreen(event: ScreenEvent.Render.Pre) {
        OverlayEvents.begin(event)
        when (val screen = event.screen) {
            is ComposeScreen -> screen.prepareFrame()
            is ComposeInventoryScreen<*> -> screen.prepareFrame()
        }
    }

    // Submit after other screen overlays, once the screen's own contents have been presented.
    private fun renderScreenOverlay(event: ScreenEvent.Render.Post) {
        OverlayEvents.end()
        when (val screen = event.screen) {
            is ComposeScreen -> screen.renderOverlay(event.guiGraphics)
            is ComposeInventoryScreen<*> -> screen.renderOverlay(event.guiGraphics)
        }
    }

    private fun warmUp(event: ScreenEvent.Render.Post) = ClientWarmup.frame(event.guiGraphics)

    // HUD layers publish their content's state once per client tick; covered screens and exits follow their menus.
    private fun tick(event: ClientTickEvent.Post) {
        tickHudLayers()
        CoveredScreens.tick()
        ScreenExits.tick()
        dev.compixel.forge.render.SkiaContexts.collect()
    }

    // HUD layers, covered screens and exits release their sessions with the world; the next drawn frame opens new HUDs.
    private fun leaveWorld(event: ClientPlayerNetworkEvent.LoggingOut) {
        closeHudLayers()
        CoveredScreens.closeAll()
        ScreenExits.closeAll()
    }
}
