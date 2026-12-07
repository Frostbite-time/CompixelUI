package dev.compixel.host

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.platform.Viewport
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.Test

class HotReloadTest {
    @Test
    fun `hotReload recomposes skippable content and preserves external state`() {
        var externalState = "page-3"
        var executions = 0

        @Composable
        fun SkippableLeaf(label: String) {
            executions++
            Box(Modifier.size(label.length.dp))
        }

        UiSession(Viewport(160, 120)) { SkippableLeaf(externalState) }
            .use { session ->
                assertNotNull(session.frame(1_000_000_000L)).close()
                assertEquals(1, executions)
                // Idle frames stay cached when nothing changed.
                assertNull(session.frame(1_020_000_000L))
                assertEquals(1, executions)

                session.hotReload()
                assertNotNull(session.frame(1_040_000_000L)).close()
                assertEquals(2, executions)
                assertEquals("page-3", externalState)
                assertNull(session.frame(1_060_000_000L))
            }
    }

    @Test
    fun `hotswap generation property automatically triggers a single hot reload`() {
        val previous = System.getProperty(PROPERTY)
        var executions = 0
        try {
            System.setProperty(PROPERTY, "0")
            UiSession(Viewport(160, 120)) {
                    executions++
                    Box(Modifier.size(16.dp))
                }
                .use { session ->
                    assertNotNull(session.frame(1_000_000_000L)).close()
                    assertEquals(1, executions)
                    // Matching generation must not recompose.
                    assertNull(session.frame(1_020_000_000L))
                    assertEquals(1, executions)

                    // Simulated IDE HotSwap generation bump from HotSwapAgent.
                    System.setProperty(PROPERTY, "1")
                    assertNotNull(session.frame(1_040_000_000L)).close()
                    assertEquals(2, executions)

                    // Subsequent idle frames stay cached until another HotSwap occurs.
                    assertNull(session.frame(1_060_000_000L))
                    assertEquals(2, executions)
                }
        } finally {
            if (previous == null) System.clearProperty(PROPERTY) else System.setProperty(PROPERTY, previous)
        }
    }

    private companion object {
        const val PROPERTY = "compixel.hotswap.generation"
    }
}
