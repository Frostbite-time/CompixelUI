package dev.compixel.forge

import com.mojang.blaze3d.platform.InputConstants
import dev.compixel.forge.render.configuredRenderBackend
import kotlin.test.*
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler
import net.minecraft.client.gui.components.events.GuiEventListener
import org.junit.jupiter.api.Test

class AdapterContractsTest {
    @Test
    fun `the proxy hands off focus once and stays out of native navigation`() {
        val screen =
            object : AbstractContainerEventHandler() {
                override fun children() = emptyList<GuiEventListener>()
            }
        var transfers = 0
        val proxy = ComposeFocusProxy(screen) { transfers++ }
        proxy.sync(true)
        proxy.sync(true)
        assertSame(proxy, screen.focused)
        assertTrue(proxy.isFocused)
        assertFalse(proxy.isNativeWidget)
        assertTrue(screen.children().isEmpty())
        proxy.sync(false)
        assertNull(screen.focused)
        assertEquals(0, transfers)
        proxy.sync(true)
        screen.setFocused(null)
        proxy.setFocused(true)
        assertFalse(proxy.isFocused)
        assertEquals(1, transfers)
        assertTrue(isFocusNavigationKey(InputConstants.KEY_TAB))
        assertTrue(isFocusNavigationKey(InputConstants.KEY_LEFT))
        assertFalse(isFocusNavigationKey(InputConstants.KEY_E))
        assertFalse(isFocusNavigationKey(InputConstants.KEY_1))
    }

    @Test
    fun unsupportedBackendsFailWithoutFallback() {
        assertEquals(dev.compixel.render.RenderBackend.OPENGL, configuredRenderBackend("auto"))
        assertEquals(dev.compixel.render.RenderBackend.OPENGL, configuredRenderBackend("opengl"))
        assertEquals(dev.compixel.render.RenderBackend.CPU_RASTER, configuredRenderBackend("cpu"))
        assertFailsWith<IllegalStateException> { configuredRenderBackend("vulkan") }
        assertFailsWith<IllegalStateException> { configuredRenderBackend("unknown") }
    }
}
