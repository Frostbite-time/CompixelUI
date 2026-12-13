package dev.compixel.testing.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreCallout
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OrePixelArt
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.inventory.OreSlotAmount
import dev.compixel.ui.ore.inventory.OreSlotAmountSize
import dev.compixel.ui.ore.inventory.OreSlotGroup
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.scroll.OreHorizontalScrollTrack
import dev.compixel.ui.ore.scroll.OreHorizontalScrollbar
import dev.compixel.ui.ore.scroll.OreScrollTrack
import dev.compixel.ui.ore.scroll.OreScrollbarStyle
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreRadioButton
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreDesign
import dev.compixel.ui.ore.theme.OreTheme
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Surface
import org.junit.jupiter.api.Test

class OreVisualFeedbackTest {
    @Test
    fun `immediate tooltip renders the bottom frame where delayed tooltip renders lock progress`() {
        val colors = OreColors.values(OreColors.border to Color.Magenta, OreColors.indicator to Color.Cyan)
        for (mode in OreTooltipMode.entries) {
            var body = Rect.Zero
            UiSession(Viewport(200, 120)) {
                    OreTheme(colors = colors) {
                        OreTooltip(
                            tooltip = {
                                Box(Modifier.size(100.dp, 24.dp).onGloballyPositioned { body = it.boundsInWindow() })
                            },
                            mode = mode,
                            lockDelayMillis = 40,
                        ) {
                            Box(Modifier.size(100.dp, 24.dp))
                        }
                    }
                }
                .use { session ->
                    Surface.makeRasterN32Premul(200, 120).use { surface ->
                        repeat(42) { frame ->
                            if (frame == 2) session.pointer(PointerInput(PointerAction.MOVE, 50f, 12f))
                            session.frame(1_000_000_000L + frame * 20_000_000L)?.use {
                                surface.canvas.clear(0)
                                it.draw(surface.canvas)
                            }
                        }
                        val image =
                            surface.makeImageSnapshot().use {
                                it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                            }
                        val bounds = body
                        assertTrue(bounds.height > 0, "Tooltip did not open: $mode")
                        val bottomPixel = image.getRGB(bounds.center.x.toInt(), bounds.bottom.toInt() + 4)
                        if (mode == OreTooltipMode.Immediate) {
                            assertNotEquals(
                                colors[OreColors.indicator].toArgb(),
                                bottomPixel,
                                "Immediate tooltip must not render a lock progress bar",
                            )
                        } else {
                            assertEquals(
                                colors[OreColors.indicator].toArgb(),
                                bottomPixel,
                                "Delayed tooltip must render the indicator lock progress bar",
                            )
                        }
                    }
                }
        }
    }

    @Test
    fun `custom icon canvas renders with the themed foreground including disabled styles`() {
        val colors =
            OreColors.values(
                OreColors.text to Color.Magenta,
                OreColors.mutedText to Color.Green,
                OreColors.onPrimary to Color.Magenta,
                OreColors.onWarning to Color.Magenta,
                OreColors.onDanger to Color.Magenta,
                OreColors.onSecondary to Color.Cyan,
                OreColors.disabledText to Color.Yellow,
            )
        for (style in OreButtonStyle.entries) for (enabled in listOf(true, false)) {
            UiSession(Viewport(40, 40)) {
                    OreTheme(colors = colors) {
                        OreIconButton("Custom", {}, Modifier.size(28.dp), enabled, style) {
                            val contentColor = OreTheme.contentColor
                            Canvas(Modifier.size(8.dp)) { drawRect(contentColor) }
                        }
                    }
                }
                .use { session ->
                    Surface.makeRasterN32Premul(40, 40).use { surface ->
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
                        val expected =
                            when {
                                !enabled -> colors[OreColors.disabledText]
                                style == OreButtonStyle.Secondary -> colors[OreColors.onSecondary]
                                style == OreButtonStyle.Ghost -> colors[OreColors.mutedText]
                                else -> colors[OreColors.text]
                            }
                        assertEquals(
                            expected.toArgb(),
                            image.getRGB(14, 14),
                            "Custom visual missing or wrong foreground: $style enabled=$enabled",
                        )
                    }
                }
        }
    }

    @Test
    fun `recessed and raised surfaces reverse their bevel lighting even with the same fill`() {
        val density = 3f
        UiSession(Viewport(600, 150, density)) {
                OreTheme {
                    Row {
                        OreSurface(
                            Modifier.size(100.dp, 40.dp),
                            color = OreTheme.colors[OreColors.panel],
                            style = OreSurfaceStyle.Recessed,
                        ) {}
                        OreSurface(
                            Modifier.size(100.dp, 40.dp),
                            color = OreTheme.colors[OreColors.panel],
                            style = OreSurfaceStyle.Raised,
                        ) {}
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(600, 150).use { surface ->
                    repeat(3) {
                        session.frame(1_000_000_000L + it * 20_000_000)?.use { f ->
                            surface.canvas.clear(0)
                            f.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    fun brightness(x: Int, y: Int) = image.getRGB(x, y) and 255
                    assertTrue(
                        brightness(150, 1) < brightness(150, 119),
                        "Recessed top shadow must be darker than its lower catch-light",
                    )
                    assertTrue(
                        brightness(450, 4) > brightness(450, 114),
                        "Raised top highlight must be lighter than its bottom ledge",
                    )
                }
            }
    }

    @Test
    fun `diamond radio retains crisp edges and a light selected center`() {
        val expectedPrimary = OreColors.defaults[OreColors.primary].toArgb()
        val expectedHighlight = OreColors.defaults[OreColors.primaryHighlight].toArgb()
        val expectedOnPrimary = OreColors.defaults[OreColors.onPrimary].toArgb()
        val expectedEdge = OreColors.defaults[OreColors.frameEdge].toArgb()
        for (density in listOf(1f, 1.5f, 2f, 3f, 4f)) {
            val width = (30 * density).toInt()
            val height = (20 * density).toInt()
            UiSession(Viewport(width, height, density)) { OreTheme { OreRadioButton(true, {}) } }
                .use { session ->
                    Surface.makeRasterN32Premul(width, height).use { surface ->
                        repeat(3) {
                            session.frame(1_000_000_000L + it * 20_000_000)?.use { f ->
                                surface.canvas.clear(0)
                                f.draw(surface.canvas)
                            }
                        }
                        val image =
                            surface.makeImageSnapshot().use {
                                it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                            }
                        val colors = mutableSetOf<Int>()
                        for (y in 0 until height) for (x in 0 until width) {
                            val argb = image.getRGB(x, y)
                            val alpha = argb ushr 24
                            assertTrue(alpha == 0 || alpha == 255, "Smoothed radio edge at $density: alpha=$alpha")
                            if (alpha == 255) colors += argb
                        }
                        assertTrue(
                            expectedPrimary in colors &&
                                expectedHighlight in colors &&
                                expectedOnPrimary in colors &&
                                expectedEdge in colors,
                            "Missing expected selected radio rings at density=$density",
                        )
                        assertEquals(5, colors.size, "Expected 5 layered opaque rings (halo, edge, bevel, face, pip)")
                        assertEquals(0, image.getRGB(0, 0) ushr 24)
                    }
                }
        }
    }

    @Test
    fun `unselected diamond radio renders the outer frameEdge casing with a brighter inner bevel rim`() {
        for ((scheme, faceRole, rimRole) in
            listOf(
                Triple(OreColors.defaults, OreColors.switchTrack, OreColors.trackEmptyLight),
                Triple(OreColors.scheme("light"), OreColors.secondary, OreColors.secondaryHighlight),
            )) {
            val expectedEdge = scheme[OreColors.frameEdge].toArgb()
            val expectedFace = scheme[faceRole].toArgb()
            val expectedRim = scheme[rimRole].toArgb()
            UiSession(Viewport(90, 60, 3f)) { OreTheme(colors = scheme) { OreRadioButton(false, {}) } }
                .use { session ->
                    Surface.makeRasterN32Premul(90, 60).use { surface ->
                        repeat(3) {
                            session.frame(1_000_000_000L + it * 20_000_000L)?.use { f ->
                                surface.canvas.clear(0)
                                f.draw(surface.canvas)
                            }
                        }
                        val image =
                            surface.makeImageSnapshot().use {
                                it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                            }
                        val colors = mutableSetOf<Int>()
                        for (y in 0 until 60) for (x in 0 until 90) {
                            val argb = image.getRGB(x, y)
                            if ((argb ushr 24) == 255) colors += argb
                        }
                        assertTrue(expectedEdge in colors, "Unselected radio missing frameEdge outer diamond casing")
                        assertTrue(expectedRim in colors, "Unselected radio missing brighter inner bevel rim")
                        assertTrue(expectedFace in colors, "Unselected radio missing tactile center face")
                    }
                }
        }
    }

    @Test
    fun `raised button keeps a tactile lower ledge at rest and sinks into it when pressed`() {
        val expectedLedge = OreColors.defaults[OreColors.primaryEdge].toArgb()
        UiSession(Viewport(360, 120, 3f)) {
                OreTheme {
                    OreButton("Apply", {}, Modifier.size(100.dp, 24.dp), style = OreButtonStyle.Primary)
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(360, 120).use { surface ->
                    var time = 1_000_000_000L
                    fun image(): BufferedImage {
                        repeat(3) {
                            time += 20_000_000
                            session.frame(time)?.use { f ->
                                surface.canvas.clear(0)
                                f.draw(surface.canvas)
                            }
                        }
                        return surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    }
                    val rest = image()
                    // 24dp at 3x = 72px; outer edge = 3px (y=69..71), 2dp ledge = 6px (y=63..68).
                    assertEquals(expectedLedge, rest.getRGB(150, 65), "Button lost its lower ledge")
                    session.pointer(PointerInput(PointerAction.PRESS, 150f, 36f, MouseButton.LEFT))
                    val pressed = image()
                    assertEquals(0, pressed.getRGB(150, 2) ushr 24, "Pressed button casing must sink downward")
                    assertTrue(pressed.getRGB(150, 65) != rest.getRGB(150, 65), "Face did not sink into the ledge")
                }
            }
    }

    @Test
    fun `delayed tooltip shrink-wraps short content instead of stretching to maxWidth`() {
        var surfaceBounds = Rect.Zero
        UiSession(Viewport(320, 120)) {
                OreTheme {
                    OreTooltip(
                        tooltip = {
                            Box(
                                Modifier.size(64.dp, 16.dp).onGloballyPositioned {
                                    surfaceBounds =
                                        it.parentLayoutCoordinates?.parentLayoutCoordinates?.boundsInWindow()
                                            ?: it.boundsInWindow()
                                }
                            )
                        },
                        maxWidth = 220.dp,
                        mode = OreTooltipMode.Delayed,
                        lockDelayMillis = 40,
                    ) {
                        Box(Modifier.size(60.dp, 20.dp))
                    }
                }
            }
            .use { session ->
                repeat(10) { frame ->
                    if (frame == 2) session.pointer(PointerInput(PointerAction.MOVE, 30f, 10f))
                    session.frame(1_000_000_000L + frame * 20_000_000L)?.close()
                }
                assertTrue(surfaceBounds.width > 0f, "Delayed tooltip did not open")
                assertTrue(
                    surfaceBounds.width < 120f,
                    "Delayed tooltip stretched instead of shrink-wrapping: width=${surfaceBounds.width}",
                )
            }
    }

    @Test
    fun `mouse click on raised button does not leave a stuck keyboard focus ring`() {
        val expectedEdge = OreColors.defaults[OreColors.frameEdge].toArgb()
        UiSession(Viewport(240, 120, 3f)) {
                OreTheme {
                    OreButton("Warning", {}, Modifier.size(60.dp, 24.dp), style = OreButtonStyle.Warning)
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(240, 120).use { surface ->
                    var time = 1_000_000_000L
                    fun capture(): BufferedImage {
                        repeat(3) {
                            time += 16_666_667
                            session.frame(time)?.use { f ->
                                surface.canvas.clear(0)
                                f.draw(surface.canvas)
                            }
                        }
                        return surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    }
                    capture()
                    session.pointer(PointerInput(PointerAction.PRESS, 90f, 36f, MouseButton.LEFT))
                    session.pointer(PointerInput(PointerAction.RELEASE, 90f, 36f, MouseButton.LEFT))
                    val afterClick = capture()
                    assertEquals(
                        expectedEdge,
                        afterClick.getRGB(90, 1),
                        "Mouse click must not leave a keyboard focus ring on raised buttons",
                    )
                }
            }
    }

    @Test
    fun `inline OreButton and OreIconButton share exact height and content area height with square icon face`() {
        var textBtnHeight = 0
        var customBtnHeight = 0
        var customContentHeight = 0
        var iconBtnWidth = 0
        var iconBtnHeight = 0
        var iconContentWidth = 0
        var iconContentHeight = 0
        UiSession(Viewport(240, 120, 2f)) {
                OreTheme {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OreButton(
                            text = "Inspect",
                            onClick = {},
                            modifier = Modifier.onGloballyPositioned { textBtnHeight = it.size.height },
                            style = OreButtonStyle.InlinePrimary,
                        )
                        OreButton(
                            onClick = {},
                            modifier = Modifier.height(14.dp).onGloballyPositioned { customBtnHeight = it.size.height },
                            style = OreButtonStyle.InlinePrimary,
                        ) {
                            Box(
                                Modifier.fillMaxHeight().width(10.dp).onGloballyPositioned {
                                    customContentHeight = it.size.height
                                }
                            )
                        }
                        OreIconButton(
                            contentDescription = "Inline",
                            onClick = {},
                            modifier =
                                Modifier.onGloballyPositioned {
                                    iconBtnWidth = it.size.width
                                    iconBtnHeight = it.size.height
                                },
                            style = OreButtonStyle.InlinePrimary,
                        ) {
                            Box(
                                Modifier.fillMaxSize().onGloballyPositioned {
                                    iconContentWidth = it.size.width
                                    iconContentHeight = it.size.height
                                }
                            )
                        }
                    }
                }
            }
            .use { session -> session.frame(1_000_000_000L)?.close() }
        // At 2x scale: 14dp total height = 28px; 13dp icon button width = 26px (1dp = 2px ledge -> square front face);
        // 11dp content area = 22px tall on both buttons and 22x22px square on OreIconButton.
        assertEquals(28, textBtnHeight, "Inline text OreButton should measure 14dp (28px @ 2x)")
        assertEquals(28, customBtnHeight, "Inline custom OreButton should measure 14dp (28px @ 2x)")
        assertEquals(textBtnHeight, iconBtnHeight, "Inline OreButton and OreIconButton must share total height")
        assertEquals(
            26,
            iconBtnWidth,
            "Inline OreIconButton width should be totalHeight - 1dp ledge (13dp = 26px @ 2x)",
        )
        assertEquals(22, iconContentWidth, "Inline OreIconButton content area should be 11dp square")
        assertEquals(22, iconContentHeight, "Inline OreIconButton content area should be 11dp square")
        assertEquals(22, customContentHeight, "Inline OreButton content height must equal OreIconButton content height")
    }

    @Test
    fun `disabled checkbox draws a complete 4-side frame and disabled switch preserves distinct silhouette`() {
        val expectedBorder =
            lerp(OreColors.defaults[OreColors.frameEdge], OreColors.defaults[OreColors.panel], 0.42f).toArgb()
        val panelBg = OreColors.defaults[OreColors.panel].toArgb()
        UiSession(Viewport(240, 120, 3f)) {
                OreTheme {
                    OreSurface(Modifier.fillMaxSize(), style = OreSurfaceStyle.Shell) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OreCheckbox(false, {}, enabled = false)
                            OreSwitch(false, {}, enabled = false)
                            OreScrollTrack(
                                position = 2,
                                maximum = 10,
                                visibleFraction = 0.3f,
                                onPositionChange = {},
                                modifier = Modifier.height(24.dp),
                                style = OreScrollbarStyle.Classic,
                            )
                        }
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(240, 120).use { surface ->
                    repeat(4) {
                        session.frame(1_000_000_000L + it * 16_666_667L)?.use { f ->
                            surface.canvas.clear(0)
                            f.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    // Checkbox sits at x = (2 + 12)dp = 42px (10dp = 30px wide), centered vertically in 16dp row.
                    // Left border must be visibly drawn (not missing like a 2-line well).
                    var foundLeftBorder = false
                    for (y in 45 until 95) {
                        if (image.getRGB(43, y) == expectedBorder) {
                            foundLeftBorder = true
                            break
                        }
                    }
                    assertTrue(foundLeftBorder, "Disabled unchecked checkbox must draw complete 4-side frame")
                    // Disabled switch must not blend uniformly into the panel background.
                    val switchColors = mutableSetOf<Int>()
                    for (y in 45 until 95) for (x in 108 until 186) {
                        val rgb = image.getRGB(x, y)
                        if (rgb != panelBg) switchColors += rgb
                    }
                    assertTrue(
                        switchColors.size >= 4,
                        "Disabled switch must preserve distinct casing, track, glyph, and thumb tones: $switchColors",
                    )
                }
            }
    }

    @Test
    fun `mouse wheel scroll speed matches native desktop scroll lines`() {
        val scroll = androidx.compose.foundation.ScrollState(0)
        UiSession(Viewport(200, 200, 1f)) {
                OreTheme {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                        Box(Modifier.fillMaxWidth().height(1200.dp))
                    }
                }
            }
            .use { session ->
                var time = 1_000_000_000L
                repeat(3) {
                    time += 16_666_667L
                    session.frame(time)?.close()
                }
                session.pointer(PointerInput(PointerAction.SCROLL, 100f, 100f, scrollY = 1f))
                repeat(15) {
                    time += 16_666_667L
                    session.frame(time)?.close()
                }
                // On Windows/Linux, native Compose Desktop multiplies by 3 lines (3 * 200/20 = 30px per notch).
                val expectedMin = if (System.getProperty("os.name", "").lowercase().contains("mac")) 8 else 24
                assertTrue(
                    scroll.value >= expectedMin,
                    "Wheel scroll moved only ${scroll.value}px (expected >= ${expectedMin}px)",
                )
            }
    }

    @Test
    fun `focused light secondary button keeps a dark inner separator inside the white focus ring`() {
        val lightWithWhiteFocus =
            OreColors.values(OreColors.secondary to Color(0xFFD8D8D8), OreColors.focus to Color.White)
        val expectedFocus = Color.White.toArgb()
        val expectedSeparator = lightWithWhiteFocus[OreColors.frameEdge].toArgb()
        UiSession(Viewport(240, 120, 3f)) {
                OreTheme(colors = lightWithWhiteFocus) {
                    val requester = remember { FocusRequester() }
                    LaunchedEffect(Unit) { requester.requestFocus() }
                    OreButton(
                        "Light",
                        {},
                        Modifier.size(60.dp, 24.dp).focusRequester(requester),
                        style = OreButtonStyle.Secondary,
                    )
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(240, 120).use { surface ->
                    repeat(4) {
                        session.frame(1_000_000_000L + it * 16_666_667L)?.use { f ->
                            surface.canvas.clear(0)
                            f.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    // At 3x density: y=0..2 outer 1dp focus ring, y=3..5 inner 1dp dark separator.
                    assertEquals(expectedFocus, image.getRGB(90, 1), "Outer focus ring missing")
                    assertEquals(
                        expectedSeparator,
                        image.getRGB(90, 4),
                        "Dark contrast separator missing on light button",
                    )
                }
            }
    }

    @Test
    fun `number stepper keeps unified recessed well with zero outer focus ring when pressed`() {
        val expectedShadow = OreColors.defaults[OreColors.shadow].toArgb()
        val expectedFocus = OreColors.defaults[OreColors.focus].toArgb()
        UiSession(Viewport(360, 120, 3f)) {
                OreTheme { OreIntField(20, {}, Modifier.width(100.dp), range = 0..100) }
            }
            .use { session ->
                Surface.makeRasterN32Premul(360, 120).use { surface ->
                    var time = 1_000_000_000L
                    fun image(): BufferedImage {
                        repeat(3) {
                            time += 16_666_667
                            session.frame(time)?.use { f ->
                                surface.canvas.clear(0)
                                f.draw(surface.canvas)
                            }
                        }
                        return surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    }
                    val rest = image()
                    // Top 1dp (y=0..2 at 3x) is the unified recessed well top shadow.
                    assertEquals(expectedShadow, rest.getRGB(20, 1), "Stepper well top shadow missing at rest")
                    session.pointer(PointerInput(PointerAction.PRESS, 20f, 20f, MouseButton.LEFT))
                    val pressed = image()
                    // Unified well top shadow stays flush (zero seam detachment, zero focus ring).
                    assertEquals(expectedShadow, pressed.getRGB(20, 1), "Pressed stepper must not detach from well")
                    assertTrue(pressed.getRGB(150, 1) != expectedFocus, "Stepper must not draw a focus ring")
                    assertTrue(
                        pressed.getRGB(20, 20) != rest.getRGB(20, 20),
                        "Pressed stepper button must show feedback",
                    )
                }
            }
    }

    @Test
    fun `focused text field renders a completely closed 4-side focus ring including top edge`() {
        val expectedFocus = OreColors.defaults[OreColors.focus].toArgb()
        UiSession(Viewport(360, 120, 3f)) {
                OreTheme {
                    val requester = remember { FocusRequester() }
                    LaunchedEffect(Unit) { requester.requestFocus() }
                    OreTextField("hello", {}, Modifier.width(100.dp).focusRequester(requester))
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(360, 120).use { surface ->
                    repeat(4) {
                        session.frame(1_000_000_000L + it * 16_666_667L)?.use { f ->
                            surface.canvas.clear(0)
                            f.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    // Top edge (y=1), left edge (x=1), right edge (x=298) must all render the closed focus ring.
                    assertEquals(expectedFocus, image.getRGB(150, 1), "Top focus ring edge was clipped")
                    assertEquals(expectedFocus, image.getRGB(1, 20), "Left focus ring edge missing")
                    assertEquals(expectedFocus, image.getRGB(298, 20), "Right focus ring edge missing")
                }
            }
    }

    @Test
    fun `empty field cursor stays vertically aligned after first character with a CJK placeholder`() {
        for (density in listOf(1.5f, 3f, 4f)) {
            val value = mutableStateOf("")
            val width = (250 * density).toInt()
            val height = (45 * density).toInt()
            UiSession(Viewport(width, height, density)) {
                    OreTheme {
                        OreTextField(
                            value.value,
                            { value.value = it },
                            Modifier.width(240.dp),
                            placeholder = "错误状态",
                            isError = true,
                        )
                    }
                }
                .use { session ->
                    Surface.makeRasterN32Premul(width, height).use { surface ->
                        var time = 1_000_000_000L
                        fun render(): BufferedImage {
                            repeat(3) {
                                time += 16_666_667
                                session.frame(time)?.use { frame ->
                                    surface.canvas.clear(0)
                                    frame.draw(surface.canvas)
                                }
                            }
                            return surface.makeImageSnapshot().use { image ->
                                image.encodeToData()!!.use { ImageIO.read(ByteArrayInputStream(it.bytes)) }
                            }
                        }
                        render()
                        val x = 40 * density
                        val y = 10 * density
                        session.pointer(PointerInput(PointerAction.PRESS, x, y, MouseButton.LEFT))
                        session.pointer(PointerInput(PointerAction.RELEASE, x, y, MouseButton.LEFT))
                        val empty = render()
                        session.commitText("1")
                        val typed = render()
                        val directory = File("build/feedback-visuals").apply { mkdirs() }
                        ImageIO.write(empty, "png", File(directory, "cursor-empty-$density.png"))
                        ImageIO.write(typed, "png", File(directory, "cursor-typed-$density.png"))
                        val a = cursorSpan(empty, density)
                        val b = cursorSpan(typed, density)
                        assertTrue(
                            kotlin.math.abs((a.first + a.last) - (b.first + b.last)) <= 2,
                            "Cursor shifted vertically at $density: empty=$a typed=$b",
                        )
                    }
                }
        }
    }

    private fun cursorSpan(image: BufferedImage, density: Float): IntRange {
        var best = IntRange.EMPTY
        for (x in (4 * density).toInt() until (35 * density).toInt()) {
            var start = -1
            for (y in 0 until image.height) {
                val argb = image.getRGB(x, y)
                val white =
                    (argb ushr 24) > 240 &&
                        (argb shr 16 and 255) > 230 &&
                        (argb shr 8 and 255) > 230 &&
                        (argb and 255) > 230
                if (white && start < 0) start = y
                if ((!white || y == image.height - 1) && start >= 0) {
                    val end = if (white) y else y - 1
                    if (end - start > best.last - best.first) best = start..end
                    start = -1
                }
            }
        }
        check(best.count() >= 5 * density) { "No cursor detected: $best" }
        return best
    }

    @Test
    fun `flat menu uses uniform tooltip surface without zebra striping and fills destructive rows on hover`() {
        val colors = OreColors.defaults
        val expectedFill = lerp(colors[OreColors.canvas], colors[OreColors.shadow], 0.35f).toArgb()
        val expectedDanger = colors[OreColors.danger].toArgb()
        var menuBounds = Rect.Zero
        UiSession(Viewport(240, 180)) {
                OreTheme(colors = colors) {
                    Box(Modifier.offset(16.dp, 8.dp).size(80.dp, 16.dp)) {
                        OreMenu(
                            expanded = true,
                            onDismissRequest = {},
                            items =
                                listOf(
                                    OreMenuItem("a", "Copy") {},
                                    OreMenuItem("b", "Rename") {},
                                    OreMenuItem("c", "Remove", danger = true, dividerBefore = true) {},
                                ),
                            modifier = Modifier.onGloballyPositioned { menuBounds = it.boundsInWindow() },
                        )
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(240, 180).use { surface ->
                    var time = 1_000_000_000L
                    fun capture(): BufferedImage {
                        repeat(4) {
                            time += 16_666_667L
                            session.frame(time)?.use { frame ->
                                surface.canvas.clear(0)
                                frame.draw(surface.canvas)
                            }
                        }
                        return surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    }

                    val rest = capture()
                    assertTrue(menuBounds.height > 40f, "Menu did not render: $menuBounds")
                    // Sample the trailing empty background of row 0 and row 1: both must match the flat tooltip fill
                    // (no zebra striping).
                    val sampleX = (menuBounds.right - 6f).toInt()
                    val row0Y = (menuBounds.top + 9f).toInt()
                    val row1Y = (menuBounds.top + 24f).toInt()
                    val row2Y = (menuBounds.bottom - 9f).toInt()
                    assertEquals(expectedFill, rest.getRGB(sampleX, row0Y), "Row 0 must use flat floating fill")
                    assertEquals(expectedFill, rest.getRGB(sampleX, row1Y), "Row 1 must not apply zebra striping")
                    assertEquals(expectedFill, rest.getRGB(sampleX, row2Y), "Destructive row at rest must stay flat")

                    // Hover the destructive row: solid danger fill must light up across the row.
                    session.pointer(PointerInput(PointerAction.MOVE, sampleX.toFloat(), row2Y.toFloat()))
                    val hovered = capture()
                    assertEquals(
                        expectedDanger,
                        hovered.getRGB(sampleX, row2Y),
                        "Hovered destructive menu row must fill with OreColors.danger",
                    )
                    // Leaving the menu clears the hover fill cleanly.
                    session.pointer(PointerInput(PointerAction.MOVE, 230f, 170f))
                    val exited = capture()
                    assertEquals(
                        expectedFill,
                        exited.getRGB(sampleX, row2Y),
                        "Pointer exit must clear menu hover highlight",
                    )
                }
            }
    }

    @Test
    fun `dark theme ghost icon button casts dark drop shadow instead of bright white`() {
        val colors = OreColors.defaults
        val panel = colors[OreColors.panel]
        val muted = colors[OreColors.mutedText]
        val maxInkChannel = maxOf((muted.red * 255).toInt(), (muted.green * 255).toInt(), (muted.blue * 255).toInt())
        val panelMaxChannel = maxOf((panel.red * 255).toInt(), (panel.green * 255).toInt(), (panel.blue * 255).toInt())

        UiSession(Viewport(72, 72, 3f)) {
                OreTheme(colors = colors) {
                    Box(Modifier.fillMaxSize().background(panel), contentAlignment = Alignment.Center) {
                        OreIconButton("Gear", {}, style = OreButtonStyle.Ghost) { OreIcon(OreGlyph.Gear) }
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(72, 72).use { surface ->
                    repeat(3) { frame ->
                        session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                            surface.canvas.clear(0)
                            it.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    var darkerShadowPixels = 0
                    var mutedInkPixels = 0
                    for (y in 0 until image.height) {
                        for (x in 0 until image.width) {
                            val argb = image.getRGB(x, y)
                            val r = (argb ushr 16) and 0xFF
                            val g = (argb ushr 8) and 0xFF
                            val b = argb and 0xFF
                            val chMax = maxOf(r, g, b)
                            assertTrue(
                                chMax <= maxInkChannel + 4,
                                "Ghost icon on dark panel must not cast a bright white shadow at ($x,$y): rgb=($r,$g,$b)",
                            )
                            if (chMax >= maxInkChannel - 6) mutedInkPixels++
                            if (chMax < panelMaxChannel - 6) darkerShadowPixels++
                        }
                    }
                    assertTrue(mutedInkPixels > 40, "Expected mutedText foreground pixels for Gear icon")
                    assertTrue(darkerShadowPixels > 20, "Expected dark drop-shadow pixels under dark-mode Ghost icon")
                }
            }
    }

    @Test
    fun `OreButton slot overload propagates text shadow and icon slot size identically to text overload`() {
        val colors = OreColors.defaults
        val expectedShadowArgb = colors[OreColors.primaryEdge].toArgb()
        var slotIconWidthPx = 0
        UiSession(Viewport(160, 60, 2f)) {
                OreTheme(colors = colors) {
                    OreButton(onClick = {}, style = OreButtonStyle.Primary) {
                        OreIcon(OreGlyph.Checkmark, Modifier.onGloballyPositioned { slotIconWidthPx = it.size.width })
                        OreText("Save")
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(160, 60).use { surface ->
                    repeat(3) { frame ->
                        session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                            surface.canvas.clear(0)
                            it.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    // Standard OreButton propagates LocalOreIconSize = 10dp (20px @ 2x)
                    assertEquals(20, slotIconWidthPx, "Standard OreButton slot should size OreIcon to 10dp")
                    // Text area (right side of button) should contain primaryEdge drop-shadow pixels on the button face
                    var textShadowPixels = 0
                    for (y in 8..30) {
                        for (x in 38..100) {
                            if (image.getRGB(x, y) == expectedShadowArgb) textShadowPixels++
                        }
                    }
                    assertTrue(
                        textShadowPixels > 10,
                        "Slot OreButton must propagate LocalOreTextStyle with primaryEdge text shadow",
                    )
                }
            }
    }

    @Test
    fun `OreIcon supports full-color Painter, monochrome tinted Painter with shadow, and shadowed OrePixelArt`() {
        val colors = OreColors.defaults
        val primaryEdgeArgb = colors[OreColors.primaryEdge].toArgb()
        val onPrimaryArgb = colors[OreColors.onPrimary].toArgb()

        val bitmap = ImageBitmap(16, 16)
        val bmpCanvas = androidx.compose.ui.graphics.Canvas(bitmap)
        bmpCanvas.drawRect(
            4f,
            4f,
            12f,
            12f,
            Paint().apply { color = Color(0xFF00E676) },
        )
        val painter = BitmapPainter(bitmap, filterQuality = FilterQuality.None)
        val dotArt =
            OrePixelArt(
                "................",
                "................",
                "....########....",
                "....########....",
                "....########....",
                "....########....",
                "....########....",
                "....########....",
                "....########....",
                "....########....",
                "....########....",
                "....########....",
                "................",
                "................",
                "................",
                "................",
            )

        fun renderButton(icon: @androidx.compose.runtime.Composable () -> Unit): BufferedImage {
            UiSession(Viewport(48, 48, 2f)) {
                    OreTheme(colors = colors) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            OreIconButton("Test", {}, style = OreButtonStyle.Primary, icon = icon)
                        }
                    }
                }
                .use { session ->
                    Surface.makeRasterN32Premul(48, 48).use { surface ->
                        repeat(3) { frame ->
                            session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                                surface.canvas.clear(0)
                                it.draw(surface.canvas)
                            }
                        }
                        return surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    }
                }
        }

        // 1. Full-color Painter: preserves original green, no primaryEdge shadow on button face
        val fullColorImg = renderButton { OreIcon(painter) }
        var greenPixels = 0
        var fullColorFaceShadows = 0
        for (y in 12..32) {
            for (x in 12..36) {
                val px = fullColorImg.getRGB(x, y)
                if (px == 0xFF00E676.toInt()) greenPixels++
                if (px == primaryEdgeArgb) fullColorFaceShadows++
            }
        }
        assertTrue(greenPixels > 50, "Full-color OreIcon(painter) must preserve original bitmap color")
        assertEquals(
            0,
            fullColorFaceShadows,
            "Full-color OreIcon(painter) should not cast silhouette shadow by default",
        )

        // 2. Monochrome tinted Painter: follows onPrimary ink + casts primaryEdge vertical drop shadow
        val monoImg = renderButton { OreIcon(painter, tint = OreTheme.contentColor) }
        var monoInkPixels = 0
        var monoShadowPixels = 0
        for (y in 12..32) {
            for (x in 12..36) {
                val px = monoImg.getRGB(x, y)
                if (px == onPrimaryArgb) monoInkPixels++
                if (px == primaryEdgeArgb) monoShadowPixels++
            }
        }
        assertTrue(monoInkPixels > 50, "Tinted OreIcon(painter) must follow OreTheme.contentColor")
        assertTrue(monoShadowPixels > 10, "Tinted OreIcon(painter) must inherit primaryEdge vertical drop shadow")

        // 3. OrePixelArt: follows onPrimary ink + casts primaryEdge vertical drop shadow
        val pixelArtImg = renderButton { OreIcon(dotArt) }
        var artInkPixels = 0
        var artShadowPixels = 0
        for (y in 10..33) {
            for (x in 12..36) {
                val px = pixelArtImg.getRGB(x, y)
                if (px == onPrimaryArgb) artInkPixels++
                if (px == primaryEdgeArgb) artShadowPixels++
            }
        }
        assertTrue(artInkPixels > 80, "OreIcon(OrePixelArt) must follow OreTheme.contentColor")
        assertTrue(artShadowPixels > 10, "OreIcon(OrePixelArt) must inherit primaryEdge vertical drop shadow")
    }

    @Test
    fun `horizontal Minimal scrollbar centers thumb vertically with symmetric insets`() {
        val colors = OreColors.defaults
        val trackArgb = colors[OreColors.scrollTrack].toArgb()
        val thumbArgb = colors[OreColors.scrollThumb].toArgb()
        val scroll = ScrollState(0)

        UiSession(Viewport(200, 40, 1f)) {
                OreTheme(colors = colors) {
                    Column(Modifier.fillMaxSize()) {
                        OreHorizontalScrollbar(scroll, Modifier.fillMaxWidth(), style = OreScrollbarStyle.Minimal)
                        Row(Modifier.fillMaxWidth().height(20.dp).horizontalScroll(scroll)) {
                            Box(Modifier.width(400.dp).height(20.dp))
                        }
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(200, 40).use { surface ->
                    repeat(4) { frame ->
                        session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                            surface.canvas.clear(0)
                            it.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    // 6dp bar at density 1f: y=0 is top track margin, y=1..4 is centered 4dp thumb, y=5 is bottom track
                    assertEquals(trackArgb, image.getRGB(20, 0), "Top 1dp inset should be scrollTrack")
                    for (y in 1..4) {
                        assertEquals(thumbArgb, image.getRGB(20, y), "Row y=$y should be centered scrollThumb")
                    }
                    assertEquals(trackArgb, image.getRGB(20, 5), "Bottom 1dp inset should be scrollTrack")
                }
            }
    }

    @Test
    fun `scrollbar thumb press preserves position and drags immediately while track click jumps`() {
        val scroll = ScrollState(0)
        var trackPos = 0

        UiSession(Viewport(200, 40, 1f)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        OreHorizontalScrollbar(scroll, Modifier.fillMaxWidth(), style = OreScrollbarStyle.Minimal)
                        Row(Modifier.fillMaxWidth().height(16.dp).horizontalScroll(scroll)) {
                            Box(Modifier.width(400.dp).height(16.dp))
                        }
                        OreHorizontalScrollTrack(
                            position = trackPos,
                            maximum = 10,
                            visibleFraction = 0.5f,
                            onPositionChange = { trackPos = it },
                            modifier = Modifier.fillMaxWidth(),
                            style = OreScrollbarStyle.Classic,
                        )
                    }
                }
            }
            .use { session ->
                var time = 1_000_000_000L
                fun pump(frames: Int = 3) =
                    repeat(frames) {
                        time += 16_666_667L
                        session.frame(time)?.close()
                    }
                pump(4)
                assertEquals(200, scroll.maxValue)

                // Thumb covers ~[1, 100]. Pressing on its right half (x=80) must NOT jump.
                session.pointer(PointerInput(PointerAction.MOVE, 80f, 3f))
                session.pointer(PointerInput(PointerAction.PRESS, 80f, 3f, MouseButton.LEFT))
                pump()
                assertEquals(0, scroll.value, "Clicking inside the thumb must not jump")
                session.pointer(PointerInput(PointerAction.RELEASE, 80f, 3f, MouseButton.LEFT))
                pump()
                assertEquals(0, scroll.value)

                // Pressing on the left side of the thumb (x=20) and dragging 10px right must move immediately (no
                // dead-zone).
                session.pointer(PointerInput(PointerAction.MOVE, 20f, 3f))
                session.pointer(PointerInput(PointerAction.PRESS, 20f, 3f, MouseButton.LEFT))
                pump()
                assertEquals(0, scroll.value)
                session.pointer(PointerInput(PointerAction.MOVE, 30f, 3f))
                pump()
                assertTrue(
                    scroll.value >= 15,
                    "Dragging 10px right from thumb left edge must scroll immediately, got ${scroll.value}",
                )
                session.pointer(PointerInput(PointerAction.RELEASE, 30f, 3f, MouseButton.LEFT))
                pump()

                // Clicking on the empty track (x=180) must jump toward the end.
                session.pointer(PointerInput(PointerAction.MOVE, 180f, 3f))
                session.pointer(PointerInput(PointerAction.PRESS, 180f, 3f, MouseButton.LEFT))
                session.pointer(PointerInput(PointerAction.RELEASE, 180f, 3f, MouseButton.LEFT))
                pump()
                assertTrue(scroll.value >= 150, "Clicking empty track should jump near end, got ${scroll.value}")

                // Verify OreHorizontalScrollTrack classic track click jumps too.
                session.pointer(PointerInput(PointerAction.MOVE, 180f, 25f))
                session.pointer(PointerInput(PointerAction.PRESS, 180f, 25f, MouseButton.LEFT))
                session.pointer(PointerInput(PointerAction.RELEASE, 180f, 25f, MouseButton.LEFT))
                pump()
                assertTrue(trackPos >= 8, "Clicking empty OreHorizontalScrollTrack should jump near max, got $trackPos")
            }
    }

    @Test
    fun `Shift plus mouse wheel scrolls horizontal containers and still steps OreIntField`() {
        val outerVertical = ScrollState(0)
        val innerHorizontal = ScrollState(0)
        val lazyRowState = LazyListState()
        val intValue = mutableStateOf(20)
        var intBounds = Rect.Zero

        UiSession(Viewport(220, 200, 1f)) {
                OreTheme {
                    Column(Modifier.fillMaxSize().verticalScroll(outerVertical)) {
                        Row(Modifier.fillMaxWidth().height(50.dp).horizontalScroll(innerHorizontal)) {
                            Box(Modifier.width(800.dp).height(50.dp))
                        }
                        LazyRow(state = lazyRowState, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                            items(20) { Box(Modifier.width(40.dp).height(40.dp)) }
                        }
                        OreHorizontalScrollbar(lazyRowState, Modifier.fillMaxWidth())
                        OreIntField(
                            value = intValue.value,
                            onValueChange = { intValue.value = it },
                            modifier = Modifier.width(120.dp).onGloballyPositioned { intBounds = it.boundsInWindow() },
                        )
                        Box(Modifier.fillMaxWidth().height(400.dp))
                    }
                }
            }
            .use { session ->
                var time = 1_000_000_000L
                fun pump(frames: Int = 10) =
                    repeat(frames) {
                        time += 16_666_667L
                        session.frame(time)?.close()
                    }
                pump(4)

                // Shift + vertical wheel over horizontalScroll container scrolls horizontally without moving outer
                // vertical scroll
                session.pointer(
                    PointerInput(PointerAction.SCROLL, 100f, 25f, scrollY = 1f, modifiers = Modifiers(shift = true))
                )
                pump()
                assertTrue(innerHorizontal.value > 0, "Shift+wheel should scroll horizontalScroll container")
                assertEquals(0, outerVertical.value, "Shift+wheel should not scroll outer vertical container")

                // Shift + vertical wheel over LazyRow scrolls LazyRow horizontally
                session.pointer(
                    PointerInput(PointerAction.SCROLL, 100f, 70f, scrollY = 1f, modifiers = Modifiers(shift = true))
                )
                pump()
                assertTrue(
                    lazyRowState.firstVisibleItemIndex > 0 || lazyRowState.firstVisibleItemScrollOffset > 0,
                    "Shift+wheel should scroll LazyRow horizontally",
                )

                // Shift + vertical wheel over OreIntField still performs coarse (+10) step
                val center = intBounds.center
                session.pointer(
                    PointerInput(
                        PointerAction.SCROLL,
                        center.x,
                        center.y,
                        scrollY = -1f,
                        modifiers = Modifiers(shift = true),
                    )
                )
                pump(4)
                assertEquals(30, intValue.value, "Shift+wheel over OreIntField should still step by +10")
            }
    }

    @Test
    fun `slot amount matches the unclipped label including its shadow at the group corner`() {
        checkSlotAmount(rtl = false)
        checkSlotAmount(rtl = true)
    }

    private fun checkSlotAmount(rtl: Boolean) {
        val colors = OreColors.defaults
        val ink = colors[OreColors.slotAmount].toArgb()
        val shadow = colors[OreColors.slotAmountShadow].toArgb()
        val pitch = 18 * 3
        val width = pitch * 4
        UiSession(Viewport(width, pitch, 3f)) {
                OreTheme(colors = colors) {
                    Row {
                        OreSlotGroup { OreSlot(amount = "64") {} }
                        Box(Modifier.size(18.dp), contentAlignment = Alignment.BottomEnd) {
                            OreSlotAmount("64", size = OreSlotAmountSize.Normal)
                        }
                        OreSlotGroup {
                            OreSlot(amount = "64", amountSize = OreSlotAmountSize.Compact) {}
                        }
                        Box(Modifier.size(18.dp), contentAlignment = Alignment.BottomEnd) {
                            OreSlotAmount("64", size = OreSlotAmountSize.Compact)
                        }
                    }
                }
            }
            .use { session ->
                session.configure(rtl = rtl)
                Surface.makeRasterN32Premul(width, pitch).use { surface ->
                    repeat(3) { frame ->
                        session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                            surface.canvas.clear(0)
                            it.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    fun pixels(cell: Int, color: Int) =
                        (0 until pitch * pitch).filter {
                            val column = if (rtl) 3 - cell else cell
                            image.getRGB(column * pitch + it % pitch, it / pitch) == color
                        }
                    for (color in listOf(ink, shadow)) {
                        val normal = pixels(0, color)
                        val compact = pixels(2, color)
                        assertTrue(compact.isNotEmpty() && normal.size > compact.size)
                        assertEquals(pixels(1, color), normal)
                        assertEquals(pixels(3, color), compact)
                        if (color == shadow) {
                            for (mask in listOf(normal, compact)) {
                                if (!rtl)
                                    assertTrue(
                                        mask.any { it % pitch >= pitch - 3 },
                                        "Shadow should overlap the right rim",
                                    )
                                assertTrue(mask.any { it / pitch >= pitch - 3 }, "Shadow should overlap the bottom rim")
                            }
                        }
                    }
                }
            }
    }

    @Test
    fun `OreSlotGroup draws 1dp bright perimeter on all four sides, 2dp interior lattice, and 1dp top slot shadow`() {
        val colors = OreColors.defaults
        val rimArgb = colors[OreColors.slotRim].toArgb()
        val gridArgb = colors[OreColors.slotGrid].toArgb()
        val shadowArgb = colors[OreColors.slotEdge].toArgb()
        val slotArgb = colors[OreColors.slot].toArgb()

        UiSession(Viewport(36, 36, 1f)) {
                OreTheme(colors = colors) {
                    OreSlotGroup {
                        Column {
                            repeat(2) {
                                Row {
                                    repeat(2) { OreSlot(Modifier.size(18.dp)) {} }
                                }
                            }
                        }
                    }
                }
            }
            .use { session ->
                Surface.makeRasterN32Premul(36, 36).use { surface ->
                    repeat(3) { frame ->
                        session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                            surface.canvas.clear(0)
                            it.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    // All 4 outer edges are 1dp bright rim (slotRim), with 1dp top cast shadow inside top of pocket
                    assertEquals(rimArgb, image.getRGB(8, 0), "Top outer edge must be 1dp slotRim")
                    assertEquals(shadowArgb, image.getRGB(8, 1), "Top 1dp inside pocket must be cast shadow (slotEdge)")
                    assertEquals(slotArgb, image.getRGB(8, 2), "Pocket body below top shadow must be slot fill")
                    assertEquals(rimArgb, image.getRGB(8, 35), "Bottom outer edge must be 1dp slotRim")
                    assertEquals(slotArgb, image.getRGB(8, 34), "Row above bottom outer rim must be slot fill")
                    assertEquals(rimArgb, image.getRGB(0, 8), "Left outer edge must be 1dp slotRim")
                    assertEquals(slotArgb, image.getRGB(1, 8), "Column right of left outer rim must be slot fill")
                    assertEquals(rimArgb, image.getRGB(35, 8), "Right outer edge must be 1dp slotRim")
                    assertEquals(slotArgb, image.getRGB(34, 8), "Column left of right outer rim must be slot fill")

                    // Interior vertical seam between col 0 and col 1: exact 2dp lattice (x=17 and x=18)
                    assertEquals(slotArgb, image.getRGB(16, 8))
                    assertEquals(gridArgb, image.getRGB(17, 8), "Interior vertical seam x=17 must be slotGrid")
                    assertEquals(gridArgb, image.getRGB(18, 8), "Interior vertical seam x=18 must be slotGrid")
                    assertEquals(slotArgb, image.getRGB(19, 8))

                    // Interior horizontal seam between row 0 and row 1: exact 2dp lattice (y=17..18) + 1dp shadow
                    // (y=19)
                    assertEquals(slotArgb, image.getRGB(8, 16))
                    assertEquals(gridArgb, image.getRGB(8, 17), "Interior horizontal seam y=17 must be slotGrid")
                    assertEquals(gridArgb, image.getRGB(8, 18), "Interior horizontal seam y=18 must be slotGrid")
                    assertEquals(shadowArgb, image.getRGB(8, 19), "Row 1 top 1dp inside pocket must be cast shadow")
                    assertEquals(slotArgb, image.getRGB(8, 20))
                }
            }
    }

    @Test
    fun `marked OreSlot preserves recessed well depth and full 1dp top shadow`() {
        val colors = OreColors.defaults
        val well = colors[OreColors.markedSlot]
        val wellArgb = well.toArgb()
        val shadowArgb = lerp(well, Color.Black, .38f).toArgb()

        UiSession(Viewport(18, 18, 1f)) {
                OreTheme(colors = colors) { OreSlotGroup { OreSlot(Modifier.size(18.dp), marked = true) {} } }
            }
            .use { session ->
                Surface.makeRasterN32Premul(18, 18).use { surface ->
                    repeat(3) { frame ->
                        session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                            surface.canvas.clear(0)
                            it.draw(surface.canvas)
                        }
                    }
                    val image =
                        surface.makeImageSnapshot().use {
                            it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                        }
                    assertTrue(
                        well.luminance() < colors[OreColors.slotGrid].luminance(),
                        "Marked slot well must remain darker than interior slotGrid lattice",
                    )
                    assertEquals(shadowArgb, image.getRGB(8, 1), "Marked slot must keep crisp 1dp top shadow")
                    assertEquals(shadowArgb, image.getRGB(16, 1), "Top-right pixel inside pocket stays topShadow")
                    assertEquals(wellArgb, image.getRGB(8, 8), "Marked slot body must use markedSlot well")
                    assertEquals(wellArgb, image.getRGB(16, 2), "Top-right body pixel stays clean markedSlot well")
                }
            }
    }

    @Test
    fun `OreTone Neutral callout and badge stay visually distinct from OreColors panel in dark and light schemes`() {
        for (scheme in listOf("default", "light")) {
            val colors = OreColors.scheme(scheme)
            val panelArgb = colors[OreColors.panel].toArgb()
            UiSession(Viewport(120, 48, 1f)) {
                    OreTheme(colors = colors) {
                        Column(
                            Modifier.fillMaxSize().background(colors[OreColors.panel]).padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            OreCallout(Modifier.height(16.dp), tone = OreTone.Neutral, icon = null) {}
                            OreBadge("MIT", Modifier.height(14.dp), tone = OreTone.Neutral)
                        }
                    }
                }
                .use { session ->
                    Surface.makeRasterN32Premul(120, 48).use { surface ->
                        repeat(3) { frame ->
                            session.frame(1_000_000_000L + frame * 16_000_000L)?.use {
                                surface.canvas.clear(0)
                                it.draw(surface.canvas)
                            }
                        }
                        val image =
                            surface.makeImageSnapshot().use {
                                it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                            }
                        assertNotEquals(
                            panelArgb,
                            image.getRGB(60, 12),
                            "$scheme: Neutral OreCallout background must separate from OreColors.panel",
                        )
                        assertNotEquals(
                            panelArgb,
                            image.getRGB(6, 26),
                            "$scheme: Neutral OreBadge background must separate from OreColors.panel",
                        )
                    }
                }
        }
    }

    @Test
    fun `OreDesign preview carousel switches across all 4 cards cleanly`() {
        val dumpDir = System.getenv("COMPIXEL_DUMP_PREVIEW_DIR")?.let(::File)?.also { it.mkdirs() }
        val design = OreDesign()
        for (scheme in listOf("default", "light")) {
            val colors = OreColors.scheme(scheme)
            val preview = design.preview()
            UiSession(Viewport(520, 520, 2f)) {
                    OreTheme(colors = colors) {
                        Box(
                            Modifier.fillMaxSize().background(colors[OreColors.panel]),
                            contentAlignment = Alignment.Center,
                        ) {
                            preview()
                        }
                    }
                }
                .use { session ->
                    Surface.makeRasterN32Premul(520, 520).use { surface ->
                        var time = 1_000_000_000L
                        fun settle(frames: Int = 30): BufferedImage {
                            repeat(frames) {
                                time += 16_000_000L
                                session.frame(time)?.use {
                                    surface.canvas.clear(0)
                                    it.draw(surface.canvas)
                                }
                            }
                            return surface.makeImageSnapshot().use {
                                it.encodeToData()!!.use { data -> ImageIO.read(ByteArrayInputStream(data.bytes)) }
                            }
                        }

                        val pageHashes = mutableSetOf<Int>()
                        for (page in 1..4) {
                            val image = settle(35)
                            dumpDir?.let { ImageIO.write(image, "png", File(it, "preview_${scheme}_p$page.png")) }
                            var hash = 1
                            for (y in 90 until 420 step 8) {
                                for (x in 50 until 470 step 8) {
                                    hash = 31 * hash + image.getRGB(x, y)
                                }
                            }
                            pageHashes += hash
                            if (page < 4) {
                                // Click the trailing '>' button in the OrePreview footer (bottom-right of centered
                                // 236×234dp panel at 2× density: panel right ≈ 496, footer center y ≈ 466).
                                val clickX = 474f
                                val clickY = 466f
                                session.pointer(PointerInput(PointerAction.MOVE, clickX, clickY))
                                session.pointer(PointerInput(PointerAction.PRESS, clickX, clickY, MouseButton.LEFT))
                                session.pointer(PointerInput(PointerAction.RELEASE, clickX, clickY, MouseButton.LEFT))
                                session.pointer(PointerInput(PointerAction.MOVE, 10f, 10f))
                            }
                        }
                        assertEquals(
                            4,
                            pageHashes.size,
                            "$scheme: all 4 OrePreview carousel cards must render distinct content",
                        )
                    }
                }
        }
    }
}
