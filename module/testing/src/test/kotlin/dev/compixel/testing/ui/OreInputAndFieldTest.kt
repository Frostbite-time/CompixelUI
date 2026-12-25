package dev.compixel.testing.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.LocalTextContextMenu
import androidx.compose.foundation.text.TextContextMenu
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.compixel.platform.*
import dev.compixel.platform.Modifiers
import dev.compixel.platform.MouseButton
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.UiKey
import dev.compixel.ui.clearFocusOnOutsidePress
import dev.compixel.ui.keepFocusOnPress
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.display.OreProgressBar
import dev.compixel.ui.ore.input.OreColorPicker
import dev.compixel.ui.ore.input.OreDoubleField
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreLongField
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.scroll.OreHorizontalScrollTrack
import dev.compixel.ui.ore.scroll.OreScrollTrack
import dev.compixel.ui.ore.selection.OreSegmentedButton
import kotlin.test.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class OreInputAndFieldTest {
    @Test
    fun `integer editor preserves partial edits and saturates full signed range without overflow`() {
        val value = mutableIntStateOf(-5)
        ColumnFixture { bound -> OreIntField(value.intValue, { value.intValue = it }, bound("number").width(300.dp)) }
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
    fun `number stepper buttons apply shift and control step modifiers`() {
        val value = mutableIntStateOf(20)
        ColumnFixture { bound ->
            OreIntField(value.intValue, { value.intValue = it }, bound("number").width(300.dp), range = 0..200)
        }
            .use { fixture ->
                val rect = fixture.bounds.getValue("number")
                val minusX = rect.left + 7f
                val plusX = rect.right - 7f
                val y = rect.center.y
                fun clickButton(x: Float, modifiers: Modifiers = Modifiers()) {
                    fixture.session.pointer(
                        PointerInput(PointerAction.PRESS, x, y, MouseButton.LEFT, modifiers = modifiers)
                    )
                    fixture.session.pointer(
                        PointerInput(PointerAction.RELEASE, x, y, MouseButton.LEFT, modifiers = modifiers)
                    )
                    fixture.frame()
                }

                clickButton(plusX)
                assertEquals(21, value.intValue)
                clickButton(plusX, Modifiers(shift = true))
                assertEquals(31, value.intValue)
                clickButton(plusX, ctrlOrCmd)
                assertEquals(131, value.intValue)
                clickButton(minusX, Modifiers(shift = true))
                assertEquals(121, value.intValue)
                clickButton(minusX, ctrlOrCmd)
                assertEquals(21, value.intValue)
                clickButton(minusX)
                assertEquals(20, value.intValue)

                // A cancelled shift-press dragged off the button must not leak its modifier to the next click.
                fixture.session.pointer(
                    PointerInput(PointerAction.PRESS, plusX, y, MouseButton.LEFT, modifiers = Modifiers(shift = true))
                )
                fixture.session.pointer(
                    PointerInput(
                        PointerAction.MOVE,
                        rect.center.x,
                        rect.bottom + 30f,
                        modifiers = Modifiers(shift = true),
                    )
                )
                fixture.session.pointer(
                    PointerInput(
                        PointerAction.RELEASE,
                        rect.center.x,
                        rect.bottom + 30f,
                        MouseButton.LEFT,
                        modifiers = Modifiers(shift = true),
                    )
                )
                fixture.frame()
                assertEquals(20, value.intValue)
                clickButton(plusX)
                assertEquals(21, value.intValue)
            }
    }

    @Test
    fun `integer editor commits complete values clamps overflow and bounds keyboard steps`() {
        val value = mutableIntStateOf(20)
        val enabled = mutableStateOf(true)
        val updates = mutableListOf<Int>()
        ColumnFixture { bound ->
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
        ColumnFixture { bound ->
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
        ColumnFixture { bound ->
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

    @Test
    fun `a modal popup suspends the underlying field text session and restores it on close`() {
        val value = mutableStateOf("")
        val show = mutableStateOf(false)
        ColumnFixture { bound ->
            OreTextField(value.value, { value.value = it }, bound("field").width(300.dp))
            if (show.value)
                Popup(properties = PopupProperties(focusable = true)) {
                    Box(Modifier.size(60.dp))
                }
        }
            .use { fixture ->
                fixture.click("field")
                assertTrue(fixture.session.commitText("a"))
                fixture.frame()
                show.value = true
                fixture.frame()
                assertFalse(fixture.session.hasTextInputFocus)
                assertFalse(fixture.session.commitText("b"))
                show.value = false
                fixture.frame()
                assertTrue(fixture.session.hasTextInputFocus)
                assertTrue(fixture.session.commitText("c"))
                fixture.frame()
                assertEquals("ac", value.value)
            }
    }

    @Test
    fun `Ore field preserves text selection Unicode and focus semantics`() {
        val value = mutableStateOf("")
        ColumnFixture { bound ->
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
    fun `clearFocusOnOutsidePress is opt-in and supports keepFocusOnPress and focus transfer`() {
        val search = mutableStateOf("")
        val other = mutableStateOf("")
        val dismissEnabled = mutableStateOf(true)
        var keepClicks = 0
        ColumnFixture { bound ->
            OreTextField(
                search.value,
                { search.value = it },
                bound("search").width(220.dp).clearFocusOnOutsidePress(dismissEnabled.value),
            )
            OreTextField(other.value, { other.value = it }, bound("other").width(220.dp))
            OreButton("Keep", { keepClicks++ }, bound("keep").keepFocusOnPress())
        }
            .use { fixture ->
                val blank = Offset(380f, 320f)
                var eventTime = 1_000L
                fun clickAt(p: Offset, button: MouseButton = MouseButton.LEFT) {
                    eventTime += 1_000L
                    fixture.session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y, timeMillis = eventTime))
                    fixture.session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, button, timeMillis = eventTime))
                    fixture.session.pointer(
                        PointerInput(PointerAction.RELEASE, p.x, p.y, button, timeMillis = eventTime + 10L)
                    )
                    fixture.frame()
                }

                // Default field without clearFocusOnOutsidePress keeps focus on blank presses.
                clickAt(fixture.point("other"))
                assertTrue(fixture.session.hasTextInputFocus)
                clickAt(blank)
                assertTrue(fixture.session.hasTextInputFocus)
                assertTrue(fixture.session.commitText("ok"))
                fixture.frame()
                assertEquals("ok", other.value)

                // Opt-in field keeps focus on inside press and on keepFocusOnPress buttons, but clears on blank press.
                clickAt(fixture.point("search"))
                assertTrue(fixture.session.hasTextInputFocus)
                clickAt(fixture.point("search"))
                assertTrue(fixture.session.hasTextInputFocus)
                clickAt(fixture.point("keep"))
                assertEquals(1, keepClicks)
                assertTrue(fixture.session.hasTextInputFocus)
                clickAt(blank)
                assertFalse(fixture.session.hasTextInputFocus)

                // Clicking directly into another text field transfers focus cleanly instead of clearing it.
                clickAt(fixture.point("search"))
                assertTrue(fixture.session.hasTextInputFocus)
                clickAt(fixture.point("other"))
                assertTrue(fixture.session.hasTextInputFocus)
                assertTrue(fixture.session.commitText("!"))
                fixture.frame()
                assertEquals("", search.value)
                assertEquals("ok!", other.value)

                // Keyboard focus traversal still reaches a keepFocusOnPress button.
                fixture.key(UiKey.TAB)
                fixture.key(UiKey.ENTER)
                assertEquals(2, keepClicks)

                // Disabling clearFocusOnOutsidePress restores default focus retention.
                dismissEnabled.value = false
                fixture.frame()
                clickAt(fixture.point("search"))
                assertTrue(fixture.session.hasTextInputFocus)
                clickAt(blank)
                assertTrue(fixture.session.hasTextInputFocus)
            }
    }

    @Test
    fun `Ore text field right-click menu owns Escape and still pastes after reopening`() {
        val clipboard = MemoryClipboard().apply { text = "quartz" }
        val value = mutableStateOf("")
        val clicks = mutableIntStateOf(0)
        ColumnFixture(clipboard) { bound ->
                OreTextField(value.value, { value.value = it }, bound("field").width(300.dp))
                OreButton("Ping", { clicks.intValue++ }, bound("ping"))
            }
            .use { fixture ->
                val p = fixture.point("field")
                fun openMenu() {
                    fixture.session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
                    fixture.session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, MouseButton.RIGHT))
                    fixture.session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, MouseButton.RIGHT))
                    fixture.frame()
                    fixture.frame()
                }

                openMenu()
                assertTrue(
                    fixture.session.key(KeyInput(UiKey.ESCAPE, true)),
                    "the text menu, not its host, owns Escape",
                )
                fixture.session.key(KeyInput(UiKey.ESCAPE, false))
                fixture.frame()
                assertEquals("", value.value)
                fixture.click("ping")
                assertEquals(1, clicks.intValue, "Escape actually removed the menu layer")

                openMenu()
                // Cut/Copy/SelectAll are disabled on an empty field, so Down lands directly on enabled Paste.
                fixture.key(UiKey.DOWN)
                fixture.key(UiKey.ENTER)
                val deadline = System.nanoTime() + 2_000_000_000L
                while (value.value != "quartz" && System.nanoTime() < deadline) {
                    Thread.sleep(10)
                    fixture.frame()
                }
                assertEquals("quartz", value.value)

                fixture.click("ping")
                assertEquals(2, clicks.intValue)
            }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun `Ore text context menu closes immediately when all menu items are hidden`() {
        val value = mutableStateOf("")
        val clicks = mutableIntStateOf(0)
        ColumnFixture { bound ->
            CompositionLocalProvider(LocalTextContextMenu provides TextContextMenu.HideDisabledMenuItems) {
                OreTextField(value.value, { value.value = it }, bound("field").width(300.dp))
            }
            OreButton("Ping", { clicks.intValue++ }, bound("ping"))
        }
            .use { fixture ->
                val p = fixture.point("field")
                fixture.session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
                fixture.session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, MouseButton.RIGHT))
                fixture.session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, MouseButton.RIGHT))
                fixture.frame()
                fixture.frame()

                // No stuck focusable empty menu popup should swallow the next click.
                fixture.click("ping")
                assertEquals(1, clicks.intValue)
            }
    }

    @Test
    fun `controlled Ore field reverts rejected edits without dropping rapid valid input`() {
        val filtered = mutableStateOf("")
        val color = mutableStateOf(Color.Red)
        BoxFixture { bound ->
            Column {
                OreTextField(
                    filtered.value,
                    { if (it.length <= 5 && it.all(Char::isDigit)) filtered.value = it },
                    bound("filtered").width(300.dp),
                )
                OreColorPicker(color.value, { color.value = it }, bound("picker").width(220.dp))
            }
        }
            .use { fixture ->
                fixture.click("filtered")
                "12a34b567".forEach { fixture.session.commitText(it.toString()) }
                fixture.frame()
                assertEquals("12345", filtered.value)
                fixture.key(UiKey.BACKSPACE)
                assertEquals("1234", filtered.value)
                fixture.session.commitText("9")
                fixture.frame()
                assertEquals("12349", filtered.value)
                filtered.value = "00"
                fixture.frame()
                fixture.session.commitText("7")
                fixture.frame()
                assertEquals("007", filtered.value)

                val rect = fixture.rect("picker")
                fixture.clickAt(Offset(rect.center.x + 15, rect.bottom - 12))
                fixture.key(UiKey.A, ctrlOrCmd)
                "#112233Z44".forEach { fixture.session.commitText(it.toString()) }
                fixture.frame()
                fixture.key(UiKey.ENTER)
                assertEquals(0x44112233, color.value.toArgb())
            }
    }

    @Test
    fun `slider supports captured drag and disable without taking focus`() {
        val value = mutableFloatStateOf(.5f)
        val enabled = mutableStateOf(true)
        ColumnFixture { bound ->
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
        ColumnFixture { bound ->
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

    @Test
    fun `long editing retains values beyond double precision and saturates signed endpoints`() {
        val number = mutableLongStateOf(9_007_199_254_740_993L)
        BoxFixture { b -> OreLongField(number.longValue, { number.longValue = it }, b("field").width(320.dp)) }
            .use { f ->
                f.click("field")
                f.key(UiKey.UP)
                assertEquals(9_007_199_254_740_994L, number.longValue)
                f.replace("9223372036854775807")
                f.key(UiKey.ENTER)
                f.key(UiKey.UP, ctrlOrCmd)
                assertEquals(Long.MAX_VALUE, number.longValue)
                f.replace("-9223372036854775808")
                f.key(UiKey.ENTER)
                f.key(UiKey.DOWN, ctrlOrCmd)
                assertEquals(Long.MIN_VALUE, number.longValue)
                f.replace("9223372036854775808")
                f.key(UiKey.ENTER)
                assertEquals(Long.MAX_VALUE, number.longValue)
                f.replace("-9223372036854775809")
                f.key(UiKey.ENTER)
                assertEquals(Long.MIN_VALUE, number.longValue)
                f.key(UiKey.ESCAPE)
                f.click("field")
                f.key(UiKey.UP)
                assertEquals(Long.MIN_VALUE + 1, number.longValue)
            }
    }

    @Test
    fun `double editor supports partial scientific input and clamps out of range values`() {
        val number = mutableDoubleStateOf(.3)
        BoxFixture { b ->
            Column {
                OreDoubleField(
                    number.doubleValue,
                    { number.doubleValue = it },
                    b("field").width(320.dp),
                    range = -2000.0..2000.0,
                    step = .1,
                )
                OreButton("Other", {}, b("other"))
            }
        }
            .use { f ->
                f.click("field")
                f.key(UiKey.UP)
                assertEquals(.4, number.doubleValue)
                f.replace("1e3")
                f.key(UiKey.ENTER)
                assertEquals(1000.0, number.doubleValue)
                f.replace("1e999999999999")
                f.key(UiKey.ENTER)
                assertEquals(2000.0, number.doubleValue)
                f.click("other")
                f.click("field")
                f.replace("-")
                number.doubleValue = 100.0
                f.frame()
                f.session.commitText(".5")
                f.frame()
                f.key(UiKey.ENTER)
                assertEquals(-.5, number.doubleValue)
                f.replace("3000")
                f.key(UiKey.ENTER)
                assertEquals(2000.0, number.doubleValue)
                f.replace("-3000")
                f.key(UiKey.ENTER)
                assertEquals(-2000.0, number.doubleValue)
            }
    }

    @Test
    fun `color hex uses RGBA and plane interaction preserves alpha`() {
        val color = mutableStateOf(Color.Red)
        val enabled = mutableStateOf(true)
        BoxFixture { b -> OreColorPicker(color.value, { color.value = it }, b("picker").width(220.dp), enabled.value) }
            .use { f ->
                val rect = f.rect("picker")
                f.clickAt(Offset(rect.center.x + 15, rect.bottom - 12))
                f.replace("#11223344")
                f.key(UiKey.ENTER)
                assertEquals(0x44112233, color.value.toArgb())
                f.clickAt(Offset(55f, 25f))
                assertEquals(0x44, color.value.toArgb() ushr 24)
                assertEquals(.75f, maxOf(color.value.red, color.value.green, color.value.blue), .02f)
                val old = color.value
                enabled.value = false
                f.frame()
                f.clickAt(Offset(120f, 70f))
                assertEquals(old, color.value)
            }
    }

    @Test
    fun `color plane keeps its own saturation in dark colors`() {
        val color = mutableStateOf(Color.Red)
        BoxFixture { b -> OreColorPicker(color.value, { color.value = it }, b("picker").width(220.dp)) }
            .use { f ->
                fun hsv(): FloatArray = colorHsv(color.value)
                val rect = f.rect("picker")
                // 30 % saturation at 3 % brightness: 8 bits per channel turn it into 37.5 %
                f.clickAt(Offset(rect.left + 66f, rect.top + 97f))
                repeat(8) { f.key(UiKey.UP, Modifiers(shift = true)) }
                assertEquals(.3f, hsv()[1], .01f)
                assertEquals(.83f, hsv()[2], .01f)
                // A color the picker did not choose replaces its own
                color.value = Color(0xFF336699)
                f.frame()
                f.key(UiKey.RIGHT)
                assertEquals(.6f, hsv()[2], .01f)
            }
    }

    @Test
    fun `color plane keeps its hue while the value returns step by step`() {
        val color = mutableStateOf(Color.hsv(200f, 1f, 1f))
        var frame = 0L
        val requests = ArrayDeque<Pair<Long, Color>>()
        BoxFixture { b ->
            // Returns each change two frames later, at most one per frame, as a host passing changes through the
            // game thread and back in snapshots may
            LaunchedEffect(Unit) {
                while (true) withFrameNanos {
                    frame++
                    if (requests.firstOrNull()?.let { it.first <= frame - 2 } == true)
                        color.value = requests.removeFirst().second
                }
            }
            OreColorPicker(color.value, { requests.addLast(frame to it) }, b("picker").width(220.dp))
        }
            .use { f ->
                val rect = f.rect("picker")
                fun pointer(action: PointerAction, x: Float, y: Float) =
                    f.session.pointer(PointerInput(action, rect.left + x, rect.top + y, MouseButton.LEFT))
                // Three steps at 2 % brightness; read back from 8-bit channels, their hues are 200°, 195° and 204°
                f.hoverAt(Offset(rect.left + 150f, rect.top + 98f))
                pointer(PointerAction.PRESS, 150f, 98f)
                pointer(PointerAction.MOVE, 180f, 98f)
                pointer(PointerAction.MOVE, 210f, 98f)
                f.advance(8)
                pointer(PointerAction.MOVE, 219f, 0f)
                pointer(PointerAction.RELEASE, 219f, 0f)
                f.advance(8)
                assertEquals(200f, colorHsv(color.value)[0], 1f)
            }
    }

    private fun colorHsv(c: Color): FloatArray {
        val argb = c.toArgb()
        return java.awt.Color.RGBtoHSB(argb shr 16 and 255, argb shr 8 and 255, argb and 255, null).also {
            it[0] *= 360f
        }
    }

    @Test
    fun `data-driven controls clamp out-of-range and non-finite values instead of throwing`() {
        val intValue = mutableIntStateOf(-5)
        val longValue = mutableLongStateOf(999L)
        val doubleValue = mutableDoubleStateOf(Double.NaN)
        val sliderValue = mutableFloatStateOf(Float.NaN)
        val progressValue = mutableFloatStateOf(Float.NaN)
        val trackFraction = mutableFloatStateOf(Float.NaN)
        val selected = mutableIntStateOf(-1)
        ColumnFixture { bound ->
            OreIntField(intValue.intValue, { intValue.intValue = it }, bound("int").width(200.dp), range = 10..20)
            OreLongField(
                longValue.longValue,
                { longValue.longValue = it },
                bound("long").width(200.dp),
                range = 0L..10L,
            )
            OreDoubleField(
                doubleValue.doubleValue,
                { doubleValue.doubleValue = it },
                bound("double").width(200.dp),
                range = 0.0..10.0,
            )
            OreSlider(
                sliderValue.floatValue,
                { sliderValue.floatValue = it },
                bound("slider").width(200.dp),
                valueRange = 0f..10f,
            )
            OreProgressBar(progressValue.floatValue, bound("progress").width(200.dp))
            OreScrollTrack(0, 10, trackFraction.floatValue, {}, bound("vtrack").height(40.dp))
            OreHorizontalScrollTrack(0, 10, trackFraction.floatValue, {}, bound("htrack").width(60.dp))
            OreSegmentedButton(
                listOf("A", "B"),
                selected.intValue,
                { selected.intValue = it },
                bound("seg").width(120.dp),
            )
        }
            .use { fixture ->
                // Stepping from an out-of-range initial value starts from the clamped range bound.
                fixture.click("int")
                fixture.key(UiKey.UP)
                assertEquals(11, intValue.intValue)

                // Exercise positive/negative infinities and upper out-of-range indices without throwing.
                doubleValue.doubleValue = Double.POSITIVE_INFINITY
                sliderValue.floatValue = Float.POSITIVE_INFINITY
                progressValue.floatValue = Float.POSITIVE_INFINITY
                trackFraction.floatValue = Float.POSITIVE_INFINITY
                selected.intValue = 99
                fixture.frame()

                doubleValue.doubleValue = Double.NEGATIVE_INFINITY
                sliderValue.floatValue = Float.NEGATIVE_INFINITY
                progressValue.floatValue = Float.NEGATIVE_INFINITY
                trackFraction.floatValue = Float.NEGATIVE_INFINITY
                selected.intValue = -1
                fixture.frame()

                // Clicking the first segment recovers a valid selection from an out-of-range index.
                val seg = fixture.bounds.getValue("seg")
                val x = seg.left + seg.width * 0.25f
                val y = seg.center.y
                fixture.session.pointer(PointerInput(PointerAction.MOVE, x, y))
                fixture.session.pointer(PointerInput(PointerAction.PRESS, x, y, MouseButton.LEFT))
                fixture.session.pointer(PointerInput(PointerAction.RELEASE, x, y, MouseButton.LEFT))
                fixture.frame()
                assertEquals(0, selected.intValue)
            }
    }
}
