package dev.compixel.forge

import dev.compixel.forge.constants.CompixelGuiLayers
import dev.compixel.forge.render.RendererResources
import dev.compixel.forge.resources.BuiltinResources
import dev.compixel.forge.resources.MinecraftResources
import dev.compixel.forge.theme.ColorEditorScreen
import dev.compixel.forge.theme.ColorSchemeReloadListener
import dev.compixel.forge.theme.MinecraftColorSchemes
import dev.compixel.forge.theme.SoundSchemeReloadListener
import dev.compixel.ui.ore.theme.OreDesign
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.minecraftforge.client.ConfigScreenHandler
import net.minecraftforge.client.event.ClientPlayerNetworkEvent
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent
import net.minecraftforge.client.event.ScreenEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.TickEvent
import net.minecraftforge.eventbus.api.EventPriority
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.fml.ModLoadingContext

internal object ClientBootstrap {
    fun register(modEventBus: IEventBus) {
        // The player's scheme choices and colors, which the color editor saves.
        MinecraftColorSchemes.store.reload()
        // The mod list's Config button opens the color editor for CompixelUI's own Ore schemes.
        // ModLoadingContext.get() is required for Forge 47.2.18+ runtime compatibility.
        @Suppress("DEPRECATION")
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory::class.java) {
            ConfigScreenHandler.ConfigScreenFactory { parent -> ColorEditorScreen(parent, OreDesign()) }
        }
        MinecraftForge.EVENT_BUS.addListener(dev.compixel.forge.sync.ClientMenuSync::tick)
        MinecraftForge.EVENT_BUS.addListener(::tick)
        MinecraftForge.EVENT_BUS.addListener(::leaveWorld)
        OverlayEvents.register(MinecraftForge.EVENT_BUS)
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ::prepareScreen)
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ::renderScreenOverlay)
        // The warm-up takes one step in each frame a screen draws; in the world, the exit layer gives it its frames.
        MinecraftForge.EVENT_BUS.addListener(::warmUp)
        modEventBus.addListener(::registerReloadListeners)
        modEventBus.addListener(BuiltinResources::register)
        modEventBus.addListener(::registerOverlays)
    }

    private fun registerReloadListeners(event: RegisterClientReloadListenersEvent) {
        event.registerReloadListener(ColorSchemeReloadListener)
        event.registerReloadListener(SoundSchemeReloadListener)
        event.registerReloadListener(
            ResourceManagerReloadListener {
                MinecraftResources.resources.reload()
                RendererResources.reloaded()
            }
        )
    }

    // Screens play their exits above every HUD overlay.
    private fun registerOverlays(event: RegisterGuiOverlaysEvent) =
        event.registerAboveAll(CompixelGuiLayers.SCREEN_EXITS.path, ScreenExits)

    // Capture native images before screen animations can affect their cached pixels.
    private fun prepareScreen(event: ScreenEvent.Render.Pre) {
        OverlayEvents.begin(event)
        when (val screen = event.screen) {
            is ComposeScreen -> screen.prepareFrame(event.guiGraphics)
            is ComposeInventoryScreen<*> -> screen.prepareFrame(event.guiGraphics)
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
    private fun tick(event: TickEvent.ClientTickEvent) {
        if (event.phase != TickEvent.Phase.END) return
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
