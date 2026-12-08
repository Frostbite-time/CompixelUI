package dev.compixel.testing.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.*
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreColorPicker
import dev.compixel.ui.ore.input.OreDoubleField
import dev.compixel.ui.ore.input.OreLongField
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreSection
import dev.compixel.ui.ore.navigation.OreNavigationRail
import dev.compixel.ui.ore.navigation.OreNavigationRailItem
import dev.compixel.ui.ore.navigation.OreTreeNode
import dev.compixel.ui.ore.navigation.OreTreeView
import dev.compixel.ui.ore.overlay.OreContextMenuArea
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.overlay.OreWindow
import dev.compixel.ui.ore.overlay.OreWindowState
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreChip
import dev.compixel.ui.ore.selection.OreChipGroup
import dev.compixel.ui.ore.selection.OreRadioButton
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.test.*
import org.junit.jupiter.api.Test

class OreExtendedControlsTest {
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
    fun `mouse exit is not pinned by a clicked trigger focus before tooltip lock`() {
        Fixture { b ->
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
    fun `long editing retains values beyond double precision and saturates signed endpoints`() {
        val number = mutableLongStateOf(9_007_199_254_740_993L)
        Fixture { b -> OreLongField(number.longValue, { number.longValue = it }, b("field").width(320.dp)) }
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
        Fixture { b ->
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
    fun `radio and mixed checkbox activate once and honor disabled state`() {
        val choice = mutableIntStateOf(0)
        val check = mutableStateOf(ToggleableState.Indeterminate)
        Fixture { b ->
            Column {
                OreRadioButton(choice.intValue == 0, { choice.intValue = 0 }, b("a"), label = "A")
                OreRadioButton(choice.intValue == 1, { choice.intValue = 1 }, b("b"), label = "B")
                OreRadioButton(
                    false,
                    { error("Disabled radio") },
                    b("disabled"),
                    enabled = false,
                    label = "Disabled",
                )
                OreCheckbox(
                    check.value,
                    {
                        check.value = if (check.value == ToggleableState.On) ToggleableState.Off else ToggleableState.On
                    },
                    b("mixed"),
                    label = "All",
                )
            }
        }
            .use { f ->
                f.click("b")
                assertEquals(1, choice.intValue)
                f.click("disabled")
                assertEquals(1, choice.intValue)
                f.click("mixed")
                assertEquals(ToggleableState.On, check.value)
                f.key(UiKey.SPACE)
                assertEquals(ToggleableState.Off, check.value)
            }
    }

    @Test
    fun `segmented buttons retain one selection and arrow navigation skips disabled options`() {
        val choice = mutableIntStateOf(0)
        Fixture { b ->
            OreSegmentedButton(
                listOf("Peaceful", "Easy", "Normal", "Hard"),
                choice.intValue,
                { choice.intValue = it },
                b("tabs").width(400.dp),
                optionEnabled = { it != 1 },
            )
        }
            .use { f ->
                f.clickAt(Offset(50f, 10f))
                f.key(UiKey.RIGHT)
                assertEquals(2, choice.intValue)
                f.key(UiKey.RIGHT)
                assertEquals(3, choice.intValue)
                f.key(UiKey.RIGHT)
                assertEquals(0, choice.intValue)
                f.clickAt(Offset(150f, 10f))
                assertEquals(0, choice.intValue)
            }
    }

    @Test
    fun `chip card section and navigation rail respond to interaction`() {
        val chipSelected = mutableStateOf(false)
        val dismissed = mutableStateOf(false)
        val sectionExpanded = mutableStateOf(true)
        val cardClicks = mutableIntStateOf(0)
        val railMode = mutableIntStateOf(0)
        Fixture { b ->
            Row(Modifier.fillMaxSize()) {
                OreNavigationRail {
                    OreNavigationRailItem(
                        { OreIcon(OreGlyph.Bars) },
                        "Plan",
                        railMode.intValue == 0,
                        { railMode.intValue = 0 },
                        b("rail-0"),
                    )
                    OreNavigationRailItem(
                        { OreIcon(OreGlyph.Gear) },
                        "Config",
                        railMode.intValue == 1,
                        { railMode.intValue = 1 },
                        b("rail-1"),
                    )
                }
                Column(Modifier.weight(1f).padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OreChip(
                        "Filter",
                        chipSelected.value,
                        { chipSelected.value = !chipSelected.value },
                        b("chip"),
                        onDismiss = { dismissed.value = true },
                    )
                    OreCard(b("card"), selected = cardClicks.intValue > 0, onClick = { cardClicks.intValue++ }) {
                        OreText("Card body")
                    }
                    OreSection("Details", sectionExpanded.value, { sectionExpanded.value = it }, b("section")) {
                        OreText("Inside section", b("inside-section"))
                    }
                }
            }
        }
            .use { f ->
                f.click("rail-1")
                assertEquals(1, railMode.intValue)
                f.click("card")
                assertEquals(1, cardClicks.intValue)
                assertTrue(f.has("inside-section"))
                val sec = f.rect("section")
                f.clickAt(Offset(sec.left + 12f, sec.top + 6f))
                assertFalse(sectionExpanded.value)
                assertFalse(f.has("inside-section"))
                val chip = f.rect("chip")
                f.clickAt(Offset(chip.left + 12f, chip.center.y))
                assertTrue(chipSelected.value)
                f.clickAt(Offset(chip.right - 8f, chip.center.y))
                assertTrue(dismissed.value)
            }
    }

    @Test
    fun `select keyboard activation skips disabled options and escape cancels`() {
        val choice = mutableStateOf("A")
        Fixture { b ->
            OreSelect(
                listOf("A", "B", "C"),
                choice.value,
                { choice.value = it },
                b("select").width(180.dp),
                optionEnabled = { it != "B" },
            )
        }
            .use { f ->
                f.click("select")
                f.key(UiKey.DOWN)
                f.key(UiKey.ENTER)
                assertEquals("C", choice.value)
                f.key(UiKey.DOWN)
                f.key(UiKey.UP)
                f.key(UiKey.ESCAPE)
                assertEquals("C", choice.value)
                f.key(UiKey.DOWN)
                f.key(UiKey.UP)
                f.key(UiKey.ENTER)
                assertEquals("A", choice.value)
            }
    }

    @Test
    fun `context menu opens with zero pre-highlight consumes right click and navigates enabled commands`() {
        var command = ""
        var underlying = 0
        Fixture { b ->
            OreContextMenuArea(
                listOf(
                    OreMenuItem("disabled", "Disabled", false) { command = "bad" },
                    OreMenuItem("copy", "Copy") { command = "copy" },
                    OreMenuItem("delete", "Delete") { command = "delete" },
                ),
                b("area").size(100.dp, 30.dp),
            ) {
                OreButton("Target", { underlying++ }, Modifier.fillMaxSize())
            }
        }
            .use { f ->
                f.clickAt(f.point("area"), MouseButton.RIGHT)
                // Zero pre-highlight on open: Enter does not trigger any action until a row is highlighted.
                f.key(UiKey.ENTER)
                assertEquals("", command)
                f.key(UiKey.DOWN)
                f.key(UiKey.DOWN)
                f.key(UiKey.ENTER)
                assertEquals("delete", command)
                assertEquals(0, underlying)
            }
    }

    @Test
    fun `chip group supports independent multi-select toggles`() {
        val selected = mutableStateOf(setOf(0))
        Fixture { b ->
            OreChipGroup {
                listOf("Ore", "Fluid", "Energy").forEachIndexed { idx, label ->
                    val on = idx in selected.value
                    OreChip(
                        label,
                        on,
                        { selected.value = if (on) selected.value - idx else selected.value + idx },
                        b("chip-$idx"),
                    )
                }
            }
        }
            .use { f ->
                f.click("chip-2")
                assertEquals(setOf(0, 2), selected.value)
                f.click("chip-0")
                assertEquals(setOf(2), selected.value)
            }
    }

    @Test
    fun `tree keeps navigation distinct from selection and collapses descendants`() {
        val nodes =
            listOf(
                OreTreeNode(
                    "root",
                    "Root",
                    listOf(OreTreeNode("child", "Child"), OreTreeNode("off", "Disabled", enabled = false)),
                ),
                OreTreeNode("other", "Other"),
            )
        val selected = mutableStateOf<String?>(null)
        val expanded = mutableStateOf(emptySet<String>())
        Fixture { b ->
            OreTreeView(
                nodes,
                selected.value,
                { selected.value = it },
                expanded.value,
                { id, open -> expanded.value = if (open) expanded.value + id else expanded.value - id },
                Modifier.size(220.dp, 200.dp),
                nodeContent = { node -> OreText(node.label, b(node.id)) },
            )
        }
            .use { f ->
                f.click("root")
                assertEquals("root", selected.value)
                f.key(UiKey.RIGHT)
                assertTrue(f.has("child"))
                f.key(UiKey.DOWN)
                assertEquals("root", selected.value)
                f.key(UiKey.ENTER)
                assertEquals("child", selected.value)
                f.key(UiKey.LEFT)
                f.key(UiKey.ENTER)
                assertEquals("root", selected.value)
                f.key(UiKey.LEFT)
                assertFalse(f.has("child"))
            }
    }

    @Test
    fun `large tree composes bounded visible rows and keyboard reaches the final item`() {
        val nodes = List(10_000) { OreTreeNode("node-$it", "Node $it") }
        val selected = mutableStateOf<String?>(null)
        var composed = 0
        var maximum = 0
        Fixture { b ->
            OreTreeView(
                nodes,
                selected.value,
                { selected.value = it },
                emptySet(),
                { _, _ -> },
                Modifier.size(220.dp, 200.dp),
                nodeContent = { node ->
                    DisposableEffect(node.id) {
                        composed++
                        maximum = maxOf(maximum, composed)
                        onDispose { composed-- }
                    }
                    OreText(node.label, b(node.id))
                },
            )
        }
            .use { f ->
                f.click("node-0")
                f.key(UiKey.END)
                f.advance(60)
                f.key(UiKey.ENTER)
                assertEquals("node-9999", selected.value)
                assertTrue(maximum < 100, "Composed $maximum rows")
            }
        assertEquals(0, composed)
    }

    @Test
    fun `immediate tooltip closes on trigger exit even after a long hover and clicked focus`() {
        Fixture { b ->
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
        Fixture { b ->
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
        Fixture { b ->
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
        Fixture { b ->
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
    fun `color hex uses RGBA and plane interaction preserves alpha`() {
        val color = mutableStateOf(Color.Red)
        val enabled = mutableStateOf(true)
        Fixture { b -> OreColorPicker(color.value, { color.value = it }, b("picker").width(220.dp), enabled.value) }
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
        Fixture { b -> OreColorPicker(color.value, { color.value = it }, b("picker").width(220.dp)) }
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
        Fixture { b ->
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
    fun `floating window drags resizes and clamps when its viewport shrinks`() {
        val state = OreWindowState(DpOffset(30.dp, 40.dp), DpSize(200.dp, 150.dp))
        var closed = false
        Fixture { _ -> OreWindow("Window", { closed = true }, state) { OreText("Content") } }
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
        Fixture { b ->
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
    fun `menu dismisses outside without activating its item`() {
        val open = mutableStateOf(true)
        var calls = 0
        Fixture { _ ->
            Box(Modifier.size(100.dp, 25.dp)) {
                OreMenu(open.value, { open.value = false }, listOf(OreMenuItem("act", "Action") { calls++ }))
            }
        }
            .use { f ->
                f.clickAt(Offset(470f, 390f))
                assertFalse(open.value)
                assertEquals(0, calls)
            }
    }

    @Test
    fun `menu has a compact width and stays inside a near-edge viewport`() {
        Fixture { b ->
            Box(Modifier.offset(440.dp, 350.dp).size(30.dp, 25.dp)) {
                OreMenu(true, {}, listOf(OreMenuItem("act", "Action") {}), b("menu"))
            }
        }
            .use { f ->
                val rect = f.rect("menu")
                assertTrue(rect.width in 68f..160f, "Menu expanded to ${rect.width}px")
                assertTrue(
                    rect.left >= 0 && rect.right <= 480 && rect.top >= 0 && rect.bottom <= 400,
                    "Menu out of bounds: $rect",
                )
            }
    }

    private class Fixture(content: @Composable (@Composable (String) -> Modifier) -> Unit) : AutoCloseable {
        private val bounds = mutableMapOf<String, Rect>()
        private var time = 1_000_000_000L
        val session =
            UiSession(Viewport(480, 400)) {
                OreTheme {
                    Box(Modifier.fillMaxSize()) {
                        content { id ->
                            DisposableEffect(id) { onDispose { bounds.remove(id) } }
                            Modifier.onGloballyPositioned { bounds[id] = it.boundsInWindow() }
                        }
                    }
                }
            }

        init {
            frame()
            frame()
        }

        fun frame() {
            time += 20_000_000
            session.frame(time)?.close()
        }

        fun advance(count: Int) {
            repeat(count) { frame() }
        }

        fun has(id: String) = id in bounds

        fun rect(id: String) = bounds.getValue(id)

        fun point(id: String) = rect(id).center

        fun hover(id: String) = hoverAt(point(id))

        fun hoverAt(p: Offset) {
            session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
            frame()
            frame()
        }

        fun click(id: String) = clickAt(point(id))

        fun clickAt(p: Offset, button: MouseButton = MouseButton.LEFT) {
            hoverAt(p)
            session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, button))
            session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, button))
            frame()
            frame()
        }

        fun drag(a: Offset, b: Offset) {
            hoverAt(a)
            session.pointer(PointerInput(PointerAction.PRESS, a.x, a.y, MouseButton.LEFT))
            frame()
            session.pointer(PointerInput(PointerAction.MOVE, b.x, b.y))
            frame()
            session.pointer(PointerInput(PointerAction.RELEASE, b.x, b.y, MouseButton.LEFT))
            frame()
        }

        fun key(key: UiKey, modifiers: Modifiers = Modifiers()) {
            session.key(KeyInput(key, true, modifiers))
            session.key(KeyInput(key, false, modifiers))
            frame()
            frame()
        }

        fun replace(text: String) {
            key(UiKey.A, ctrlOrCmd)
            session.commitText(text)
            frame()
        }

        override fun close() = session.close()
    }
}
