package dev.compixel.testing.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.*
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UiKey
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreSection
import dev.compixel.ui.ore.layout.OreSectionChevronAlign
import dev.compixel.ui.ore.navigation.OreNavigationRail
import dev.compixel.ui.ore.navigation.OreNavigationRailItem
import dev.compixel.ui.ore.navigation.OreNavigationRailStyle
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreChip
import dev.compixel.ui.ore.selection.OreChipGroup
import dev.compixel.ui.ore.selection.OreRadioButton
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OrePreviewPager
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.UiSoundPlayer
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.jetbrains.skia.Surface
import org.junit.jupiter.api.Test

class OreSelectionAndLayoutTest {
    @Test
    fun `preview footer navigates a custom three-card pager`() {
        lateinit var pager: PagerState
        BoxFixture { b ->
            pager = rememberPagerState(pageCount = { 3 })
            OrePreviewPager("Design", pager, b("preview")) { page -> OreText("Card $page") }
        }
            .use { f ->
                val panel = f.rect("preview")
                assertEquals(0, pager.currentPage)
                val next = Offset(panel.right - 16f, panel.bottom - 16f)
                val previous = Offset(panel.left + 16f, panel.bottom - 16f)
                for ((button, expected) in listOf(next to 1, next to 2, next to 2, previous to 1)) {
                    f.clickAt(button)
                    f.advance(35)
                    assertEquals(expected, pager.currentPage)
                }
            }
    }

    @Test
    fun `docked rail keeps the same footprint and selects its pinned item`() {
        val settings = mutableStateOf(false)
        BoxFixture { b ->
            Row(Modifier.fillMaxSize()) {
                OreNavigationRail(OreNavigationRailStyle.Docked, b("rail"), width = 24.dp) {
                    OreNavigationRailItem(
                        { OreIcon(OreGlyph.Bars) },
                        "Main",
                        !settings.value,
                        { settings.value = false },
                        b("main"),
                    )
                    OreNavigationRailItem(
                        { OreIcon(OreGlyph.Lock) },
                        "Locked",
                        false,
                        { error("A disabled rail item was activated") },
                        b("locked"),
                        enabled = false,
                    )
                    Spacer(Modifier.weight(1f))
                    OreNavigationRailItem(
                        { OreIcon(OreGlyph.Gear) },
                        "Settings",
                        settings.value,
                        { settings.value = true },
                        b("settings"),
                    )
                }
                OreNavigationRail(b("flat"), width = 24.dp) {}
            }
        }
            .use { f ->
                val main = f.rect("main")
                assertEquals(25f, f.rect("rail").width)
                assertEquals(f.rect("flat").width, f.rect("rail").width)
                assertEquals(f.rect("rail").right, main.right)
                assertEquals(f.rect("rail").top, main.top)
                assertEquals(f.rect("rail").bottom, f.rect("settings").bottom)
                f.hover("settings")
                assertFalse(settings.value)
                f.click("locked")
                assertFalse(settings.value)
                f.key(UiKey.TAB)
                f.key(UiKey.TAB)
                f.key(UiKey.ENTER)
                assertTrue(settings.value, "Tab should skip the locked item and focus the pinned entry")
                f.click("main")
                assertFalse(settings.value)
                f.click("settings")
                assertTrue(settings.value)
                assertEquals(main, f.rect("main"))
                f.click("main")
                assertFalse(settings.value)
            }
    }

    @Test
    fun `docked fill and returns reach the outer edge and leave the panel side open`() {
        checkDockedPixels(LayoutDirection.Ltr)
        checkDockedPixels(LayoutDirection.Rtl)
    }

    private fun checkDockedPixels(direction: LayoutDirection) {
        UiSession(Viewport(200, 180, 2f)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    OreTheme {
                        Row(Modifier.fillMaxSize().padding(vertical = 2.dp)) {
                            for (active in 0..3) {
                                OreNavigationRail(
                                    OreNavigationRailStyle.Docked,
                                    width = 24.dp,
                                    showDivider = active != 3,
                                ) {
                                    OreNavigationRailItem({}, "Main", active == 0, {})
                                    OreNavigationRailItem({}, "Middle", active == 1 || active == 3, {})
                                    Spacer(Modifier.weight(1f))
                                    OreNavigationRailItem({}, "Settings", active == 2, {})
                                }
                            }
                        }
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(200, 180).use { surface ->
                    repeat(3) { frame ->
                        session.frame(1_000_000_000L + frame * 20_000_000L)?.use {
                            surface.canvas.clear(0)
                            it.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    val colors = OreColors.defaults
                    val panel = colors[OreColors.panel].toArgb()
                    val canvas = colors[OreColors.canvas].toArgb()
                    fun pixel(x: Int, y: Int) =
                        image.getRGB(if (direction == LayoutDirection.Ltr) x else image.width - 1 - x, y)
                    val seam = pixel(49, 70)
                    assertNotEquals(canvas, seam)
                    assertNotEquals(panel, seam)
                    assertNotEquals(colors[OreColors.indicator].toArgb(), seam)
                    // At 2x each empty row is 44px high. Check both cut ends and the complete open edge.
                    for ((index, top) in listOf(4, 50, 132, 50).withIndex()) {
                        val left = index * 50
                        val divider = index != 3
                        val width = if (divider) 50 else 48
                        for (y in 0 until 180) {
                            for (x in 0 until width) {
                                val expected =
                                    when {
                                        y !in 4 until 176 -> 0
                                        y in top until top + 44 -> panel
                                        divider && (x >= 48 || y in top - 2 until top + 46) -> seam
                                        else -> canvas
                                    }
                                assertEquals(expected, pixel(left + x, y), "$direction rail=$index at $x,$y")
                            }
                        }
                    }
                }
            }
    }

    @Test
    fun `single-line placeholders cannot grow a toolbar and tonal selection keeps its foreground`() {
        BoxFixture { b ->
            Column {
                for (id in listOf("short", "long", "multi")) {
                    OreTextField(
                        "",
                        {},
                        b(id).width(62.dp),
                        placeholder = if (id == "short") "Aa" else "Search ".repeat(5),
                        singleLine = id != "multi",
                    )
                }
                OreButton(onClick = {}, style = OreButtonStyle.InlineTonal, selected = true) {
                    assertEquals(OreTheme.colors[OreColors.text], OreTheme.contentColor)
                    OreText("Aa")
                }
            }
        }
            .use { f ->
                assertEquals(f.rect("short").height, f.rect("long").height)
                assertTrue(f.rect("multi").height > f.rect("short").height)
            }
    }

    @Test
    fun `slot keeps its content geometry independent from its frame`() {
        var defaultContent = Rect.Zero
        var customContent = Rect.Zero
        ColumnFixture { bound ->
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
    fun `checkbox and switch retain toggle behavior and disabled state`() {
        val checked = mutableStateOf(false)
        val switched = mutableStateOf(false)
        ColumnFixture { bound ->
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
    fun `radio and mixed checkbox activate once and honor disabled state`() {
        val choice = mutableIntStateOf(0)
        val check = mutableStateOf(ToggleableState.Indeterminate)
        BoxFixture { b ->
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
        BoxFixture { b ->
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
        BoxFixture { b ->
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
        BoxFixture { b ->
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
    fun `chip group supports independent multi-select toggles`() {
        val selected = mutableStateOf(setOf(0))
        BoxFixture { b ->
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
    fun `OreSection toggles collapsible groups and plays section sound`() {
        val sounds = mutableListOf<SoundSpec>()
        val bounds = mutableMapOf<String, Rect>()
        var expanded by mutableStateOf(true)

        UiSession(Viewport(360, 180)) {
                CompositionLocalProvider(LocalSoundPlayer provides UiSoundPlayer { sounds += it }) {
                    OreTheme {
                        Column(Modifier.fillMaxWidth()) {
                            OreSection(
                                title = "Collapsible",
                                expanded = expanded,
                                onExpandedChange = { expanded = it },
                                modifier = Modifier.onGloballyPositioned { bounds["collapsible"] = it.boundsInRoot() },
                                showDivider = true,
                            ) {
                                OreText(
                                    "Body",
                                    Modifier.onGloballyPositioned { bounds["body"] = it.boundsInRoot() },
                                )
                            }
                            OreSection(
                                title = "Leading chevron",
                                expanded = true,
                                onExpandedChange = {},
                                chevronAlign = OreSectionChevronAlign.Start,
                            ) {
                                OreText(
                                    "Indented body",
                                    Modifier.onGloballyPositioned { bounds["leading-body"] = it.boundsInRoot() },
                                )
                            }
                        }
                    }
                }
            }
            .use { session ->
                session.frame()
                assertTrue("body" in bounds)
                assertTrue(bounds.getValue("leading-body").left > bounds.getValue("body").left)
                val collapsibleRect = bounds.getValue("collapsible")
                clickAt(
                    session,
                    Rect(
                        collapsibleRect.left + 8f,
                        collapsibleRect.top + 4f,
                        collapsibleRect.left + 80f,
                        collapsibleRect.top + 16f,
                    ),
                )
                assertFalse(expanded)
                assertEquals(1, sounds.size)
            }
    }
}
