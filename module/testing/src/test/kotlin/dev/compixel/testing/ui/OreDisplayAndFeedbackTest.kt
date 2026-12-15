package dev.compixel.testing.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.platform.KeyInput
import dev.compixel.platform.UiKey
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.display.OreCodeSnippet
import dev.compixel.ui.ore.display.OreCodeSnippetStyle
import dev.compixel.ui.ore.display.OreInlineLoading
import dev.compixel.ui.ore.display.OreLoading
import dev.compixel.ui.ore.display.OreLoadingStatus
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.overlay.OrePopover
import dev.compixel.ui.ore.overlay.OreToggletip
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.overlay.OreWindow
import dev.compixel.ui.ore.overlay.OreWindowState
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.test.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class OreDisplayAndFeedbackTest {
    @Test
    fun `mouse exit is not pinned by a clicked trigger focus before tooltip lock`() {
        BoxFixture { b ->
            OreTooltip(tooltip = { OreText("Details", b("body")) }, modifier = b("anchor"), lockDelayMillis = 600) {
                OreButton("Hover", {})
            }
        }
            .use { f ->
                f.click("anchor")
                assertTrue(f.has("body"))
                f.hoverAt(Offset(450f, 350f))
                assertFalse(f.has("body"))
            }
    }

    @Test
    fun `immediate tooltip closes on trigger exit even after a long hover and clicked focus`() {
        BoxFixture { b ->
            OreTooltip(
                tooltip = { OreText("Details", b("body")) },
                modifier = b("anchor").size(100.dp, 24.dp),
                lockDelayMillis = 40,
                exitDelayMillis = 60_000,
                mode = OreTooltipMode.Immediate,
            ) {
                OreButton("Hover", {})
            }
        }
            .use { f ->
                f.hover("anchor")
                assertTrue(f.has("body"))
                f.hoverAt(Offset(450f, 350f))
                assertFalse(f.has("body"))
                f.click("anchor")
                f.advance(40)
                assertTrue(f.has("body"))
                f.hover("body")
                assertFalse(f.has("body"))
                f.advance(40)
                assertFalse(f.has("body"))
                f.hover("anchor")
                assertTrue(f.has("body"))
            }
    }

    @Test
    fun `changing tooltip mode cancels retention and restarts delayed locking`() {
        val mode = mutableStateOf(OreTooltipMode.Delayed)
        BoxFixture { b ->
            OreTooltip(
                tooltip = { OreText("Details", b("body")) },
                modifier = b("anchor").size(100.dp, 24.dp),
                lockDelayMillis = 40,
                exitDelayMillis = 60_000,
                mode = mode.value,
            ) {
                OreText("Hover")
            }
        }
            .use { f ->
                f.hover("anchor")
                f.advance(10)
                f.hover("body")
                assertTrue(f.has("body"))
                mode.value = OreTooltipMode.Immediate
                f.frame()
                f.frame()
                assertFalse(f.has("body"))
                f.hover("anchor")
                assertTrue(f.has("body"))
                mode.value = OreTooltipMode.Delayed
                f.advance(10)
                f.hover("body")
                assertTrue(f.has("body"))
            }
    }

    @Test
    fun `tooltip appears immediately leaves immediately before lock and retains a nested hover chain`() {
        BoxFixture { b ->
            OreTooltip(
                tooltip = {
                    OreText("First layer", b("body"))
                    OreTooltip(
                        tooltip = { OreText("Second layer", b("child-body")) },
                        modifier = b("child-anchor"),
                        lockDelayMillis = 120,
                        exitDelayMillis = 100,
                    ) {
                        OreText("Hover details")
                    }
                },
                modifier = b("anchor").size(100.dp, 24.dp),
                lockDelayMillis = 120,
                exitDelayMillis = 100,
            ) {
                OreText("Hover me")
            }
        }
            .use { f ->
                assertFalse(f.has("body"))
                f.hover("anchor")
                assertTrue(f.has("body"))
                f.hoverAt(Offset(450f, 350f))
                assertFalse(f.has("body"))
                f.hover("anchor")
                f.advance(12)
                f.hover("child-anchor")
                assertTrue(f.has("body"))
                assertTrue(f.has("child-body"))
                f.advance(12)
                f.hover("child-body")
                f.advance(20)
                assertTrue(f.has("body"))
                assertTrue(f.has("child-body"))
                f.hoverAt(Offset(450f, 350f))
                f.advance(30)
                assertFalse(f.has("body"))
                assertFalse(f.has("child-body"))
            }
    }

    @Test
    fun `tooltip closes on window blur and disabling even after lock`() {
        val enabled = mutableStateOf(true)
        BoxFixture { b ->
            OreTooltip(
                tooltip = { OreText("Details", b("body")) },
                modifier = b("anchor").size(90.dp, 24.dp),
                enabled = enabled.value,
                lockDelayMillis = 40,
            ) {
                OreText("Hover")
            }
        }
            .use { f ->
                f.hover("anchor")
                f.advance(10)
                assertTrue(f.has("body"))
                f.session.setFocused(false)
                f.frame()
                assertFalse(f.has("body"))
                f.session.setFocused(true)
                f.hoverAt(Offset(450f, 350f))
                f.hover("anchor")
                f.advance(10)
                enabled.value = false
                f.frame()
                assertFalse(f.has("body"))
            }
    }

    @Test
    fun `floating window drags resizes and clamps when its viewport shrinks`() {
        val state = OreWindowState(DpOffset(30.dp, 40.dp), DpSize(200.dp, 150.dp))
        var closed = false
        BoxFixture { _ -> OreWindow("Window", { closed = true }, state) { OreText("Content") } }
            .use { f ->
                f.drag(Offset(90f, 54f), Offset(140f, 84f))
                assertEquals(80f, state.position.x.value, 1f)
                assertEquals(70f, state.position.y.value, 1f)
                f.drag(Offset(277f, 217f), Offset(337f, 267f))
                assertTrue(state.size.width > 245.dp)
                assertTrue(state.size.height > 185.dp)
                val right = state.position.x + state.size.width
                val bottom = state.position.y + state.size.height
                f.drag(
                    Offset(state.position.x.value + 2, state.position.y.value + 2),
                    Offset(state.position.x.value + 32, state.position.y.value + 22),
                )
                assertEquals(right, state.position.x + state.size.width)
                assertEquals(bottom, state.position.y + state.size.height)
                assertEquals(110f, state.position.x.value, 1f)
                assertEquals(90f, state.position.y.value, 1f)
                f.session.resize(Viewport(160, 100))
                f.frame()
                f.frame()
                assertTrue(state.size.width <= 160.dp && state.size.height <= 100.dp)
                assertEquals(0.dp, state.position.x)
                assertEquals(0.dp, state.position.y)
                assertFalse(closed)
            }
    }

    @Test
    fun `floating window blocks covered buttons but leaves the surrounding page usable`() {
        var behind = 0
        var inside = 0
        BoxFixture { b ->
            OreButton("Behind", { behind++ }, Modifier.fillMaxSize())
            OreWindow("Window", {}, OreWindowState(DpOffset(30.dp, 40.dp), DpSize(200.dp, 150.dp))) {
                OreButton("Inside", { inside++ }, b("inside"))
            }
        }
            .use { f ->
                f.clickAt(Offset(150f, 165f))
                assertEquals(0, behind)
                f.click("inside")
                assertEquals(1, inside)
                assertEquals(0, behind)
                f.clickAt(Offset(400f, 300f))
                assertEquals(1, behind)
            }
    }

    @Test
    fun `OrePopover and OreToggletip open on click, host interactive controls, and dismiss on Escape`() {
        val bounds = mutableMapOf<String, Rect>()
        var popoverOpen by mutableStateOf(false)
        var popoverActions = 0
        var toggletipActions = 0

        UiSession(Viewport(420, 260)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        Box {
                            OreButton(
                                "Filter",
                                { popoverOpen = !popoverOpen },
                                Modifier.onGloballyPositioned { bounds["pop-trigger"] = it.boundsInRoot() },
                            )
                            OrePopover(expanded = popoverOpen, onDismissRequest = { popoverOpen = false }) {
                                OreButton(
                                    "Apply",
                                    {
                                        popoverActions++
                                        popoverOpen = false
                                    },
                                    Modifier.onGloballyPositioned { bounds["pop-apply"] = it.boundsInRoot() },
                                )
                            }
                        }
                        OreToggletip(
                            tip = { dismiss ->
                                OreButton(
                                    "Details",
                                    {
                                        toggletipActions++
                                        dismiss()
                                    },
                                    Modifier.onGloballyPositioned { bounds["tip-action"] = it.boundsInRoot() },
                                )
                            },
                            modifier = Modifier.onGloballyPositioned { bounds["tip-trigger"] = it.boundsInRoot() },
                        )
                    }
                }
            }
            .use { session ->
                clickTarget(session, bounds, "pop-trigger")
                assertTrue(popoverOpen)
                clickTarget(session, bounds, "pop-apply")
                assertEquals(1, popoverActions)
                assertFalse(popoverOpen)

                // Reopen popover and dismiss via Escape key.
                clickTarget(session, bounds, "pop-trigger")
                assertTrue(popoverOpen)
                session.key(KeyInput(UiKey.ESCAPE, true))
                session.key(KeyInput(UiKey.ESCAPE, false))
                session.frame()
                assertFalse(popoverOpen)

                // Click toggletip trigger and click action inside its bubble.
                clickTarget(session, bounds, "tip-trigger")
                assertTrue("tip-action" in bounds)
                clickTarget(session, bounds, "tip-action")
                assertEquals(1, toggletipActions)
            }
    }

    @Test
    fun `OrePopover adapts low-contrast rowHover locally while keeping outer and high-contrast schemes intact`() {
        val light = OreColors.scheme("light")
        var lightOuterHover: Color? = null
        var lightInnerHover: Color? = null
        var lightInnerSelected: Color? = null
        UiSession(Viewport(320, 200)) {
                OreTheme(colors = light) {
                    lightOuterHover = OreTheme.colors[OreColors.rowHover]
                    Box {
                        OrePopover(expanded = true, onDismissRequest = {}) {
                            lightInnerHover = OreTheme.colors[OreColors.rowHover]
                            lightInnerSelected = OreTheme.colors[OreColors.rowSelected]
                        }
                    }
                }
            }
            .use { it.frame() }
        assertEquals(light[OreColors.rowHover], lightOuterHover)
        assertEquals(Color.Black.copy(alpha = 0.07f), lightInnerHover)
        assertEquals(light[OreColors.rowSelected], lightInnerSelected)

        var darkInnerHover: Color? = null
        UiSession(Viewport(320, 200)) {
                OreTheme(colors = OreColors.defaults) {
                    Box {
                        OrePopover(expanded = true, onDismissRequest = {}) {
                            darkInnerHover = OreTheme.colors[OreColors.rowHover]
                        }
                    }
                }
            }
            .use { it.frame() }
        assertEquals(OreColors.defaults[OreColors.rowHover], darkInnerHover)

        val customHover = Color(0x28245EA8)
        val customLight =
            OreColors.values(
                *OreColors.roles
                    .map { role -> role to if (role == OreColors.rowHover) customHover else light[role] }
                    .toTypedArray()
            )
        var customInnerHover: Color? = null
        UiSession(Viewport(320, 200)) {
                OreTheme(colors = customLight) {
                    Box {
                        OrePopover(expanded = true, onDismissRequest = {}) {
                            customInnerHover = OreTheme.colors[OreColors.rowHover]
                        }
                    }
                }
            }
            .use { it.frame() }
        assertEquals(customHover, customInnerHover)
    }

    @Test
    fun `OreCodeSnippet copies plain text from AnnotatedString and toggles multi-line collapse`() {
        val clipboard = MemoryClipboard()
        val bounds = mutableMapOf<String, Rect>()
        val copied = mutableListOf<String>()
        var softWrap by mutableStateOf(false)
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.Cyan)) { append("minecraft:diamond") }
        }

        UiSession(Viewport(420, 240), clipboard = clipboard) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        OreCodeSnippet(
                            code = annotated,
                            style = OreCodeSnippetStyle.Inline,
                            onCopy = { copied += it },
                            modifier = Modifier.onGloballyPositioned { bounds["inline"] = it.boundsInRoot() },
                        )
                        OreCodeSnippet(
                            code =
                                "./gradlew :desktop:run --console=plain -PcompixelTargets=none --args=\"--theme=default --lang=zh-CN --scale=1.5\"",
                            style = OreCodeSnippetStyle.SingleLine,
                            modifier =
                                Modifier.width(200.dp).onGloballyPositioned { bounds["single"] = it.boundsInRoot() },
                        )
                        OreCodeSnippet(
                            code =
                                (1..20).joinToString("\n") {
                                    "line_$it = \"https://cdn.example.com/assets/themes/v3/very-long-segment-$it\""
                                },
                            style = OreCodeSnippetStyle.MultiLine,
                            collapsedMaxLines = 3,
                            expandedMaxHeight = 80.dp,
                            softWrap = softWrap,
                            modifier =
                                Modifier.width(240.dp).onGloballyPositioned { bounds["multi"] = it.boundsInRoot() },
                        )
                    }
                }
            }
            .use { session ->
                clickTarget(session, bounds, "inline")
                assertEquals("minecraft:diamond", clipboard.text)
                assertEquals(listOf("minecraft:diamond"), copied)
                val singleBefore = bounds.getValue("single")
                // Click the far-right end of the SingleLine horizontal scrollbar so the right-edge fade hides;
                // the snippet height must remain completely unchanged.
                clickAt(
                    session,
                    Rect(
                        singleBefore.right - 12f,
                        singleBefore.bottom - 6f,
                        singleBefore.right - 4f,
                        singleBefore.bottom - 2f,
                    ),
                )
                session.frame()
                assertEquals(singleBefore, bounds.getValue("single"))
                val collapsedBounds = bounds.getValue("multi")
                assertTrue(collapsedBounds.height > 20f && collapsedBounds.height < 110f)
                // Click the bottom-right "Show more" toggle to expand up to expandedMaxHeight (bounded vertical scroll)
                clickAt(
                    session,
                    Rect(
                        collapsedBounds.right - 36f,
                        collapsedBounds.bottom - 14f,
                        collapsedBounds.right - 8f,
                        collapsedBounds.bottom - 2f,
                    ),
                )
                session.frame()
                val expandedBounds = bounds.getValue("multi")
                assertTrue(
                    expandedBounds.height > collapsedBounds.height && expandedBounds.height <= 130f,
                    "Expanded MultiLine snippet should grow and stay capped by expandedMaxHeight: collapsed=${collapsedBounds.height}, expanded=${expandedBounds.height}",
                )
                // Enabling softWrap keeps the expanded height bounded without horizontal scrollbar overflow
                softWrap = true
                session.frame()
                val wrappedBounds = bounds.getValue("multi")
                assertTrue(
                    wrappedBounds.height > collapsedBounds.height && wrappedBounds.height <= 130f,
                    "Soft-wrapped expanded MultiLine snippet should stay capped by expandedMaxHeight: ${wrappedBounds.height}",
                )
            }
    }

    @Test
    fun `OreLoading overlay intercepts pointer clicks and OreInlineLoading renders all statuses`() {
        val bounds = mutableMapOf<String, Rect>()
        var underlyingClicks = 0
        var overlayVisible by mutableStateOf(true)

        UiSession(Viewport(360, 220)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        OreInlineLoading(OreLoadingStatus.Active, "Syncing...")
                        OreInlineLoading(OreLoadingStatus.Finished, "Synced")
                        OreInlineLoading(OreLoadingStatus.Error, "Failed")
                        Box(Modifier.width(200.dp).height(80.dp)) {
                            OreButton(
                                "Under",
                                { underlyingClicks++ },
                                Modifier.onGloballyPositioned { bounds["under"] = it.boundsInRoot() },
                            )
                            if (overlayVisible) {
                                OreLoading(label = "Working...", overlay = true)
                            }
                        }
                    }
                }
            }
            .use { session ->
                clickTarget(session, bounds, "under")
                assertEquals(0, underlyingClicks, "Overlay scrim must block clicks to underlying controls")

                overlayVisible = false
                clickTarget(session, bounds, "under")
                assertEquals(1, underlyingClicks)
            }
    }
}
