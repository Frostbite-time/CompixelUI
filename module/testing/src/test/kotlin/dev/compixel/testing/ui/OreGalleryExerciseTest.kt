package dev.compixel.testing.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.*
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import kotlin.test.*
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class OreGalleryExerciseTest {
    @Test
    fun `adaptive gallery scaling keeps crisp integer density across 720p, 1080p, 2K, and 4K windows`() {
        fun effectiveScale(fbW: Int, fbH: Int, guiScale: Int): Float =
            dev.compixel.demo.preview.adaptiveGalleryGuiUnitsPerDp(fbW, fbH, guiScale) * guiScale

        // 2K maximized window (2560x1369): keep 4x on Auto(5) or manual 4, keep 3x on manual 3
        assertEquals(4f, effectiveScale(2560, 1369, 5), 0.001f)
        assertEquals(4f, effectiveScale(2560, 1369, 4), 0.001f)
        assertEquals(3f, effectiveScale(2560, 1369, 3), 0.001f)
        // 1080p maximized & fullscreen: step down at most to crisp 3x on Auto(4), stay native 3x on manual 3
        assertEquals(3f, effectiveScale(1920, 1017, 4), 0.001f)
        assertEquals(3f, effectiveScale(1920, 1080, 4), 0.001f)
        assertEquals(3f, effectiveScale(1920, 1017, 3), 0.001f)
        // 720p: step down to crisp integer 2x (never blurry 1.5x) and stay native 2x on windowed 720p
        assertEquals(2f, effectiveScale(1280, 720, 3), 0.001f)
        assertEquals(2f, effectiveScale(1280, 675, 2), 0.001f)
        // 4K Auto(9): step down only to crisp 7x
        assertEquals(7f, effectiveScale(3840, 2160, 9), 0.001f)
    }

    @Test
    fun `packaged component exercise drives the actual F8 pages`() {
        for (page in dev.compixel.testing.ui.oreComponentPages) {
            val model = dev.compixel.demo.preview.DemoModel().apply { this.page = page }
            val exercise = dev.compixel.testing.ui.OreComponentExercise(model, page)
            UiSession(Viewport(1280, 960, 2f)) {
                    dev.compixel.demo.preview.OreDemoScreen(model) { modifier ->
                        dev.compixel.demo.preview.ItemBrowserDemo(
                            model.itemBrowser,
                            List(256) { "Item $it" },
                            modifier,
                        ) { index, iconModifier ->
                            OreIcon(OreGlyph.entries[index % OreGlyph.entries.size], iconModifier)
                        }
                    }
                }
                .use { session ->
                    repeat(210) { frame ->
                        val now = 1_000_000_000L + frame * 20_000_000L
                        session.frame(now)?.close()
                        exercise.advance(session, now)
                    }
                    exercise.verify()
                }
        }
    }

    @Test
    fun `nested tooltip exercise waits for every lock at low and uneven frame rates`() {
        for (intervals in listOf(listOf(200L), listOf(500L), listOf(16L, 16L, 450L))) {
            val page = dev.compixel.demo.preview.DemoPage.Tooltips
            val model = dev.compixel.demo.preview.DemoModel().apply { this.page = page }
            val exercise = dev.compixel.testing.ui.OreComponentExercise(model, page)
            UiSession(Viewport(1280, 960, 2f)) { dev.compixel.demo.preview.OreDemoScreen(model) }
                .use { session ->
                    var now = 1_000_000_000L
                    repeat(90) { frame ->
                        now += intervals[frame % intervals.size] * 1_000_000L
                        session.frame(now)?.close()
                        exercise.advance(session, now)
                    }
                    exercise.verify()
                }
        }
    }

    @Test
    fun `settings profile field and modal dialog accept preview acceptance input`() {
        val model = dev.compixel.demo.preview.DemoModel()
        UiSession(Viewport(1280, 960, 2f)) { dev.compixel.demo.preview.OreDemoScreen(model) }
            .use { session ->
                var now = 1_000_000_000L
                fun step() {
                    now += 20_000_000L
                    session.frame(now)?.close()
                }
                step()
                model.page = dev.compixel.demo.preview.DemoPage.Settings
                repeat(4) { step() }
                val profile = checkNotNull(model.bounds["profile"]) { "Missing profile bounds" }
                val center = profile.center
                session.pointer(PointerInput(PointerAction.MOVE, center.x, center.y))
                session.pointer(PointerInput(PointerAction.PRESS, center.x, center.y, MouseButton.LEFT))
                session.pointer(PointerInput(PointerAction.RELEASE, center.x, center.y, MouseButton.LEFT))
                repeat(4) { step() }
                val text = "CompixelUI 界面 😀"
                text.forEach { session.commitText(it.toString()) }
                repeat(4) { step() }
                assertEquals(text, model.query, "profile bounds=$profile center=$center")

                model.page = dev.compixel.demo.preview.DemoPage.Modal
                repeat(4) { step() }
                val modalTrigger = checkNotNull(model.bounds["modal-confirm"]) { "Missing modal-confirm bounds" }
                val mc = modalTrigger.center
                session.pointer(PointerInput(PointerAction.MOVE, mc.x, mc.y))
                session.pointer(PointerInput(PointerAction.PRESS, mc.x, mc.y, MouseButton.LEFT))
                session.pointer(PointerInput(PointerAction.RELEASE, mc.x, mc.y, MouseButton.LEFT))
                repeat(4) { step() }
                assertEquals(1, model.modalKind)
                session.key(KeyInput(UiKey.ESCAPE, true))
                session.key(KeyInput(UiKey.ESCAPE, false))
                repeat(4) { step() }
                assertEquals(0, model.modalKind)
            }
    }
}
