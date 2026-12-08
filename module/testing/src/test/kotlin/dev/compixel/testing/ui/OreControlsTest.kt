package dev.compixel.testing.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.UiSoundPlayer
import kotlin.test.*
import org.junit.jupiter.api.Test

class OreControlsTest {
    @Test
    fun `custom icon actions retain mouse keyboard feedback and disabled behavior in every style`() {
        for (style in OreButtonStyle.entries) {
            val enabled = mutableStateOf(true)
            var clicks = 0
            val played = mutableListOf<SoundSpec>()
            Fixture { bound ->
                CompositionLocalProvider(LocalSoundPlayer provides UiSoundPlayer { played += it }) {
                    OreIconButton(
                        "Custom action",
                        { clicks++ },
                        bound("custom"),
                        enabled = enabled.value,
                        style = style,
                    ) {
                        val color = OreTheme.contentColor
                        Canvas(Modifier.size(8.dp)) { drawRect(color) }
                    }
                    OreIconButton(
                        "Disabled",
                        { fail("Disabled icon activated: $style") },
                        bound("disabled"),
                        enabled = false,
                        style = style,
                    ) {
                        val color = OreTheme.contentColor
                        Canvas(Modifier.size(8.dp)) { drawRect(color) }
                    }
                }
            }
                .use { fixture ->
                    fixture.click("custom")
                    fixture.key(UiKey.ENTER)
                    assertEquals(2, clicks, "Mouse and keyboard: $style")
                    assertEquals(
                        listOf(SoundSpec.DefaultClick, SoundSpec.DefaultClick),
                        played,
                        "Exactly one sound per activation: $style",
                    )
                    enabled.value = false
                    fixture.frame()
                    fixture.key(UiKey.ENTER)
                    fixture.click("custom")
                    fixture.click("disabled")
                    assertEquals(2, clicks, "Disabling a focused icon must block activation: $style")
                    assertEquals(2, played.size, "Disabled icons must stay silent: $style")
                }
        }
    }

    @Test
    fun `slot keeps its content geometry independent from its frame`() {
        var defaultContent = Rect.Zero
        var customContent = Rect.Zero
        Fixture { bound ->
            OreSlot(bound("default-slot").size(28.dp)) {
                Box(Modifier.fillMaxSize().onGloballyPositioned { defaultContent = it.boundsInRoot() })
            }
            OreSlot(bound("custom-slot").size(40.dp), contentModifier = Modifier.size(24.dp)) {
                Box(Modifier.fillMaxSize().onGloballyPositioned { customContent = it.boundsInRoot() })
            }
        }
            .use { fixture ->
                val defaultFrame = fixture.bounds.getValue("default-slot")
                val customFrame = fixture.bounds.getValue("custom-slot")
                val defaultArea = defaultContent
                val customArea = customContent
                assertEquals(28f, defaultFrame.width)
                assertEquals(40f, customFrame.width)
                assertEquals(16f, defaultArea.width)
                assertEquals(24f, customArea.width)
            }
    }

    @Test
    fun `integer editor preserves partial edits and saturates full signed range without overflow`() {
        val value = mutableIntStateOf(-5)
        Fixture { bound -> OreIntField(value.intValue, { value.intValue = it }, bound("number").width(300.dp)) }
            .use { fixture ->
                fixture.click("number")
                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("-")
                fixture.frame()
                value.intValue = 42
                fixture.frame()
                fixture.session.commitText("7")
                fixture.frame()
                fixture.key(UiKey.ENTER)
                assertEquals(-7, value.intValue)
                val p = fixture.point("number")
                fixture.session.pointer(
                    PointerInput(PointerAction.SCROLL, p.x, p.y, scrollY = -1f, modifiers = ctrlOrCmd)
                )
                fixture.frame()
                assertEquals(93, value.intValue)
                value.intValue = Int.MAX_VALUE - 1
                fixture.frame()
                fixture.key(UiKey.UP, ctrlOrCmd)
                assertEquals(Int.MAX_VALUE, value.intValue)
                value.intValue = Int.MIN_VALUE + 1
                fixture.frame()
                fixture.key(UiKey.DOWN, ctrlOrCmd)
                assertEquals(Int.MIN_VALUE, value.intValue)
                fixture.session.pointer(PointerInput(PointerAction.PRESS, p.x + 143, p.y, MouseButton.LEFT))
                fixture.session.pointer(PointerInput(PointerAction.RELEASE, p.x + 143, p.y, MouseButton.LEFT))
                fixture.frame()
                assertEquals(Int.MIN_VALUE + 1, value.intValue)
            }
    }

    @Test
    fun `integer editor commits complete values clamps overflow and bounds keyboard steps`() {
        val value = mutableIntStateOf(20)
        val enabled = mutableStateOf(true)
        val updates = mutableListOf<Int>()
        Fixture { bound ->
            OreIntField(
                value.intValue,
                {
                    value.intValue = it
                    updates += it
                },
                bound("number").width(300.dp),
                range = 0..100,
                enabled = enabled.value,
            )
            OreButton("Other", {}, bound("other"))
        }
            .use { fixture ->
                fixture.click("number")
                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("90")
                fixture.frame()
                assertEquals(20, value.intValue)
                fixture.key(UiKey.ENTER)
                assertEquals(listOf(90), updates)
                fixture.key(UiKey.UP, ctrlOrCmd)
                assertEquals(100, value.intValue)
                fixture.key(UiKey.UP)
                assertEquals(listOf(90, 100), updates)
                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("2147483648")
                fixture.frame()
                fixture.key(UiKey.ENTER)
                assertEquals(100, value.intValue)
                fixture.click("other")
                fixture.click("number")
                fixture.key(UiKey.DOWN, Modifiers(shift = true))
                assertEquals(90, value.intValue)
                enabled.value = false
                fixture.frame()
                fixture.key(UiKey.DOWN)
                assertEquals(90, value.intValue)
            }
    }

    @Test
    fun `integer editor steps from the committed value when its draft is out of range`() {
        val value = mutableIntStateOf(20)
        val updates = mutableListOf<Int>()
        Fixture { bound ->
            OreIntField(
                value.intValue,
                {
                    value.intValue = it
                    updates += it
                },
                bound("number").width(300.dp),
                range = 0..100,
            )
            OreButton("Other", {}, bound("other"))
        }
            .use { fixture ->
                fixture.click("number")
                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("200")
                fixture.frame()
                fixture.key(UiKey.DOWN)
                assertEquals(19, value.intValue)
                assertEquals(listOf(19), updates)

                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("2147483648")
                fixture.frame()
                fixture.click("other")
                assertEquals(100, value.intValue)
                fixture.click("number")
                fixture.key(UiKey.DOWN)
                assertEquals(99, value.intValue)
            }
    }

    @Test
    fun `integer editor clamps out of range drafts on enter and focus loss`() {
        val value = mutableIntStateOf(20)
        Fixture { bound ->
            OreIntField(value.intValue, { value.intValue = it }, bound("number").width(300.dp), range = 10..100)
            OreButton("Other", {}, bound("other"))
        }
            .use { fixture ->
                fixture.click("number")
                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("200")
                fixture.frame()
                assertEquals(20, value.intValue)
                fixture.key(UiKey.ENTER)
                assertEquals(100, value.intValue)

                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("0")
                fixture.frame()
                fixture.click("other")
                assertEquals(10, value.intValue)
            }
    }

    private class Fixture(content: @Composable (ModifierFactory) -> Unit) : AutoCloseable {
        val bounds = mutableMapOf<String, Rect>()
        var time = 1_000_000_000L
        val session =
            UiSession(Viewport(400, 350)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        content { id -> Modifier.onGloballyPositioned { bounds[id] = it.boundsInRoot() } }
                    }
                }
            }

        init {
            frame()
        }

        fun frame() {
            time += 16_666_667
            session.frame(time)?.close()
        }

        fun point(id: String) = bounds.getValue(id).center

        fun click(id: String) {
            val p = point(id)
            session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
            session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, MouseButton.LEFT))
            session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, MouseButton.LEFT))
            frame()
        }

        fun key(key: UiKey, modifiers: Modifiers = Modifiers()) {
            session.key(KeyInput(key, true, modifiers))
            session.key(KeyInput(key, false, modifiers))
            frame()
        }

        override fun close() = session.close()
    }

    @Test
    fun `buttons activate by mouse and keyboard while disabled buttons stay inactive`() {
        var clicks = 0
        val played = mutableListOf<SoundSpec>()
        Fixture { bound ->
            CompositionLocalProvider(LocalSoundPlayer provides UiSoundPlayer { played += it }) {
                OreButton("Enabled", { clicks++ }, bound("enabled").width(200.dp))
                OreButton("Disabled", { clicks += 100 }, bound("disabled").width(200.dp), enabled = false)
            }
        }
            .use { fixture ->
                fixture.click("enabled")
                assertEquals(1, clicks)
                fixture.key(UiKey.ENTER)
                assertEquals(2, clicks)
                fixture.click("disabled")
                assertEquals(2, clicks)
                assertEquals(listOf(SoundSpec.DefaultClick, SoundSpec.DefaultClick), played)
            }
    }

    @Test
    fun `Ore field preserves text selection Unicode and focus semantics`() {
        val value = mutableStateOf("")
        Fixture { bound ->
            OreTextField(value.value, { value.value = it }, bound("field").width(300.dp), placeholder = "Name")
        }
            .use { fixture ->
                fixture.click("field")
                assertTrue(fixture.session.hasTextInputFocus)
                assertTrue(fixture.session.commitText("石英😀"))
                fixture.frame()
                assertEquals("石英😀", value.value)
                fixture.key(UiKey.A, ctrlOrCmd)
                fixture.session.commitText("World")
                fixture.frame()
                assertEquals("World", value.value)
                fixture.session.setFocused(false)
                assertFalse(fixture.session.commitText("ignored"))
            }
    }

    @Test
    fun `checkbox and switch retain toggle behavior and disabled state`() {
        val checked = mutableStateOf(false)
        val switched = mutableStateOf(false)
        Fixture { bound ->
            OreCheckbox(checked.value, { checked.value = it }, bound("check"), label = "Check")
            OreSwitch(switched.value, { switched.value = it }, bound("switch"))
            OreCheckbox(false, { fail("Disabled checkbox changed") }, bound("disabled"), enabled = false)
        }
            .use { fixture ->
                fixture.click("check")
                fixture.click("switch")
                fixture.click("disabled")
                assertTrue(checked.value && switched.value)
            }
    }

    @Test
    fun `slider supports captured drag and disable without taking focus`() {
        val value = mutableFloatStateOf(.5f)
        val enabled = mutableStateOf(true)
        Fixture { bound ->
            OreSlider(
                value.floatValue,
                { value.floatValue = it },
                bound("slider").width(300.dp),
                enabled = enabled.value,
            )
        }
            .use { fixture ->
                val p = fixture.point("slider")
                fixture.session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, MouseButton.LEFT))
                fixture.session.pointer(PointerInput(PointerAction.MOVE, 500f, p.y))
                fixture.session.pointer(PointerInput(PointerAction.RELEASE, 500f, p.y, MouseButton.LEFT))
                fixture.frame()
                assertEquals(1f, value.floatValue)
                assertFalse(fixture.session.hasTextInputFocus)
                enabled.value = false
                fixture.frame()
                fixture.click("slider")
                assertEquals(1f, value.floatValue, .001f)
            }
    }

    @Test
    fun `discrete slider snaps to the nearest step on drag and release`() {
        val value = mutableFloatStateOf(3f)
        var finishedCount = 0
        Fixture { bound ->
            OreSlider(
                value.floatValue,
                { value.floatValue = it },
                bound("discrete").width(300.dp),
                valueRange = 0f..10f,
                steps = 10,
                onValueChangeFinished = { finishedCount++ },
            )
        }
            .use { fixture ->
                val bounds = fixture.bounds.getValue("discrete")
                val y = bounds.center.y
                // Drag near 6.6 -> snaps logically to 7f on release while remaining smooth during drag.
                val x = bounds.left + bounds.width * 0.66f
                fixture.session.pointer(PointerInput(PointerAction.PRESS, bounds.center.x, y, MouseButton.LEFT))
                fixture.session.pointer(PointerInput(PointerAction.MOVE, x, y))
                fixture.session.pointer(PointerInput(PointerAction.RELEASE, x, y, MouseButton.LEFT))
                repeat(12) { fixture.frame() }
                assertEquals(7f, value.floatValue, .001f)
                assertEquals(1, finishedCount)
            }
    }
}

private typealias ModifierFactory = (String) -> Modifier
