package dev.compixel.desktop

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.DemoPage
import dev.compixel.demo.preview.Fixture
import dev.compixel.demo.preview.OreDemoScreen as DemoScreen
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.ui.ore.theme.OreFontStyle
import java.awt.*
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.*
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import javax.swing.*
import org.jetbrains.skia.Surface

fun main(args: Array<String>) {
    if (args.firstOrNull() == "--smoke") {
        smoke(File(args.getOrElse(1) { "build/screenshots" }))
        return
    }
    EventQueue.invokeLater { openPreview() }
}

private fun smoke(directory: File) {
    directory.mkdirs()
    val model = DemoModel()
    UiSession(
            Viewport(960, 640),
            content = {
                DemoScreen(model) { modifier ->
                    dev.compixel.demo.preview.ItemBrowserDemo(model.itemBrowser, List(256) { "Item $it" }, modifier) {
                        index,
                        imageModifier ->
                        dev.compixel.ui.ore.display.OreIcon(
                            dev.compixel.ui.ore.display.OreGlyph.entries[
                                    index % dev.compixel.ui.ore.display.OreGlyph.entries.size],
                            imageModifier,
                        )
                    }
                }
            },
        )
        .use { session ->
            val cases =
                listOf(
                    Triple("settings-en", Viewport(960, 640), { model.page = DemoPage.Settings }),
                    Triple("settings-zh", Viewport(960, 640), { model.locale = "zh_cn" }),
                    Triple(
                        "catalog-100k",
                        Viewport(960, 640),
                        {
                            model.page = DemoPage.Catalog
                            model.count = 100000
                        },
                    ),
                    Triple(
                        "compact",
                        Viewport(360, 640),
                        {
                            model.locale = "en_us"
                            model.page = DemoPage.Settings
                        },
                    ),
                    Triple("scale-2", Viewport(1280, 960, 2f), { model.page = DemoPage.Settings }),
                    Triple("dialog", Viewport(960, 640), { model.dialog = true }),
                    Triple(
                        "empty",
                        Viewport(960, 640),
                        {
                            model.dialog = false
                            model.page = DemoPage.Catalog
                            model.fixture = Fixture.EMPTY
                        },
                    ),
                ) +
                    (listOf(
                            DemoPage.Overview,
                            DemoPage.Buttons,
                            DemoPage.Icons,
                            DemoPage.Sliders,
                            DemoPage.Lists,
                            DemoPage.UiShell,
                            DemoPage.Notifications,
                            DemoPage.Progress,
                            DemoPage.Accordion,
                            DemoPage.Tabs,
                            DemoPage.Modal,
                            DemoPage.Breadcrumb,
                            DemoPage.CodeSnippet,
                            DemoPage.DataTable,
                            DemoPage.Link,
                            DemoPage.Loading,
                            DemoPage.Pagination,
                            DemoPage.Popover,
                        ) + dev.compixel.testing.ui.oreComponentPages)
                        .distinct()
                        .flatMap { page ->
                            listOf(
                                Triple(
                                    "ore-${page.name.lowercase()}-en",
                                    Viewport(1280, 920, 2f),
                                    {
                                        model.page = page
                                        model.locale = "en_us"
                                        model.dialog = false
                                    },
                                ),
                                Triple(
                                    "ore-${page.name.lowercase()}-zh-compact",
                                    Viewport(360, 640),
                                    {
                                        model.page = page
                                        model.locale = "zh_cn"
                                        model.dialog = false
                                    },
                                ),
                                Triple(
                                    "ore-${page.name.lowercase()}-zh-150",
                                    Viewport(960, 690, 1.5f),
                                    {
                                        model.page = page
                                        model.locale = "zh_cn"
                                        model.dialog = false
                                        if (page == DemoPage.Windows) {
                                            model.windowState.position = DpOffset(180.dp, 128.dp)
                                            model.windowState.size = DpSize(248.dp, 168.dp)
                                        }
                                    },
                                ),
                            )
                        } +
                    listOf("light").flatMap { name ->
                        (listOf(
                                DemoPage.Overview,
                                DemoPage.Settings,
                                DemoPage.Buttons,
                                DemoPage.Icons,
                                DemoPage.Sliders,
                                DemoPage.Lists,
                                DemoPage.UiShell,
                                DemoPage.Notifications,
                                DemoPage.Accordion,
                                DemoPage.Breadcrumb,
                                DemoPage.CodeSnippet,
                                DemoPage.DataTable,
                                DemoPage.Link,
                                DemoPage.Loading,
                                DemoPage.Pagination,
                                DemoPage.Popover,
                            ) + dev.compixel.testing.ui.oreComponentPages)
                            .distinct()
                            .map { page ->
                                Triple(
                                    "ore-$name-${page.name.lowercase()}",
                                    Viewport(1280, 920, 2f),
                                    {
                                        model.scheme = name
                                        model.fontStyle = OreFontStyle.Pixel
                                        model.page = page
                                        model.locale = "en_us"
                                        model.dialog = false
                                    },
                                )
                            }
                    } +
                    listOf(
                        Triple(
                            "ore-overview-widescreen-en",
                            Viewport(1280, 684, 2f),
                            {
                                model.scheme = "default"
                                model.fontStyle = OreFontStyle.Pixel
                                model.page = DemoPage.Overview
                                model.locale = "en_us"
                                model.dialog = false
                            },
                        ),
                        Triple(
                            "ore-modern-buttons-zh",
                            Viewport(1100, 840, 2f),
                            {
                                model.scheme = "default"
                                model.fontStyle = OreFontStyle.Modern
                                model.page = DemoPage.Buttons
                                model.locale = "zh_cn"
                                model.dialog = false
                            },
                        ),
                        Triple(
                            "ore-modern-selection-zh",
                            Viewport(1100, 840, 2f),
                            {
                                model.scheme = "default"
                                model.fontStyle = OreFontStyle.Modern
                                model.page = DemoPage.Selection
                                model.locale = "zh_cn"
                                model.dialog = false
                            },
                        ),
                    )
            var time = 1_000_000_000L
            cases.forEach { (name, viewport, configure) ->
                session.post(Runnable { configure() })
                session.resize(viewport)
                Surface.makeRasterN32Premul(viewport.width, viewport.height).use { surface ->
                    repeat(8) {
                        time += 16_666_667
                        session.frame(time)?.use { frame ->
                            surface.canvas.clear(0)
                            frame.draw(surface.canvas)
                        }
                    }
                    if (model.page == DemoPage.Menus) {
                        session.key(KeyInput(UiKey.ESCAPE, true))
                        session.key(KeyInput(UiKey.ESCAPE, false))
                        val point = model.bounds.getValue("menu-button").center
                        session.pointer(PointerInput(PointerAction.MOVE, point.x, point.y))
                        session.pointer(PointerInput(PointerAction.PRESS, point.x, point.y, MouseButton.LEFT))
                        session.pointer(PointerInput(PointerAction.RELEASE, point.x, point.y, MouseButton.LEFT))
                        repeat(8) {
                            time += 20_000_000
                            session.frame(time)?.use { frame ->
                                surface.canvas.clear(0)
                                frame.draw(surface.canvas)
                            }
                        }
                    }
                    if (model.page == DemoPage.Tooltips) {
                        for (id in listOf("tooltip-anchor", "tooltip-term", "tooltip-item")) {
                            val point = model.bounds.getValue(id).center
                            session.pointer(PointerInput(PointerAction.MOVE, point.x, point.y))
                            repeat(45) {
                                time += 20_000_000
                                session.frame(time)?.use { frame ->
                                    surface.canvas.clear(0)
                                    frame.draw(surface.canvas)
                                }
                            }
                        }
                        check("tooltip-level-3" in model.bounds) {
                            "Nested tooltip preview did not reach level 3"
                        }
                        for (id in listOf("tooltip-level-1", "tooltip-level-2", "tooltip-level-3")) {
                            val bounds = model.bounds.getValue(id)
                            check(
                                bounds.left >= 0 &&
                                    bounds.top >= 0 &&
                                    bounds.right <= viewport.width &&
                                    bounds.bottom <= viewport.height
                            ) {
                                "Tooltip outside viewport: $id $bounds"
                            }
                        }
                    }
                    surface.makeImageSnapshot().use { image ->
                        image.encodeToData()!!.use { data ->
                            val bytes = data.bytes
                            val bitmap = ImageIO.read(ByteArrayInputStream(bytes))
                            val colors = mutableSetOf<Int>()
                            for (y in 0 until viewport.height step 8) for (x in 0 until viewport.width step 8) colors
                                .add(bitmap.getRGB(x, y))
                            check(colors.size > 12) { "Blank/degenerate fixture: $name (${colors.size} colors)" }
                            File(directory, "$name.png").writeBytes(bytes)
                            println("PASS $name: ${viewport.width}x${viewport.height}, ${colors.size} sampled colors")
                        }
                    }
                    if (model.page == DemoPage.Selection && name.endsWith("-en")) {
                        fun captureState(suffix: String) {
                            repeat(3) {
                                time += 20_000_000
                                session.frame(time)?.use { frame ->
                                    surface.canvas.clear(0)
                                    frame.draw(surface.canvas)
                                }
                            }
                            surface.makeImageSnapshot().use { image ->
                                image.encodeToData()!!.use { data ->
                                    File(directory, "ore-selection-$suffix.png").writeBytes(data.bytes)
                                }
                            }
                        }
                        val tabs = model.bounds.getValue("choices-tabs")
                        val x = tabs.left + tabs.width * .375f
                        session.pointer(PointerInput(PointerAction.MOVE, x, tabs.center.y))
                        session.pointer(PointerInput(PointerAction.PRESS, x, tabs.center.y, MouseButton.LEFT))
                        captureState("pressed")
                        session.pointer(PointerInput(PointerAction.RELEASE, x, tabs.center.y, MouseButton.LEFT))
                        captureState("focused")
                        val radio = model.bounds.getValue("radio-2").center
                        session.pointer(PointerInput(PointerAction.MOVE, radio.x, radio.y))
                        captureState("radio-hovered")
                        session.pointer(PointerInput(PointerAction.PRESS, radio.x, radio.y, MouseButton.LEFT))
                        captureState("radio-pressed")
                        session.pointer(PointerInput(PointerAction.RELEASE, radio.x, radio.y, MouseButton.LEFT))
                        captureState("radio-focused")
                        session.pointer(PointerInput(PointerAction.PRESS, radio.x, radio.y, MouseButton.LEFT))
                        captureState("radio-selected-pressed")
                        session.pointer(PointerInput(PointerAction.RELEASE, radio.x, radio.y, MouseButton.LEFT))
                    }
                }
            }
        }
    println("Smoke render complete: ${directory.absolutePath}")
}

private fun openPreview() {
    val window = JFrame("CompixelUI | Host Preview")
    val model = DemoModel()
    val clipboard =
        object : ClipboardPort {
            override fun readText(): String = runCatching {
                Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as String
            }
                .getOrDefault("")

            override fun writeText(text: String) =
                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        }
    val uri = UriPort { raw ->
        runCatching {
            val parsed = java.net.URI(raw.trim())
            val scheme = parsed.scheme?.lowercase()
            if ((scheme == "http" || scheme == "https") && !parsed.authority.isNullOrBlank()) {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(parsed)
                }
            }
        }
    }
    fun desktopViewport(w: Int, h: Int): Viewport {
        val density = dev.compixel.demo.preview.adaptiveGalleryGuiUnitsPerDp(w, h, 2) * 2f
        return Viewport(w, h, density)
    }
    val initialSize = Dimension(1280, 920)
    val session =
        UiSession(
            desktopViewport(initialSize.width, initialSize.height),
            clipboard,
            uri = uri,
            content = { DemoScreen(model) },
        )
    var surface = Surface.makeRasterN32Premul(initialSize.width, initialSize.height)
    var size = initialSize
    var bitmap: java.awt.image.BufferedImage? = null
    val panel =
        object : JPanel() {
                override fun paintComponent(g: Graphics) {
                    super.paintComponent(g)
                    bitmap?.let { g.drawImage(it, 0, 0, width, height, null) }
                }
            }
            .apply {
                preferredSize = size
                minimumSize = Dimension(320, 240)
                isFocusable = true
                background = Color(0x171B1D)
            }
    fun pointer(e: MouseEvent, action: PointerAction, scroll: Float = 0f) {
        if (action == PointerAction.PRESS) panel.requestFocusInWindow()
        session.pointer(
            PointerInput(
                action,
                e.x.toFloat(),
                e.y.toFloat(),
                when (e.button) {
                    MouseEvent.BUTTON1 -> MouseButton.LEFT
                    MouseEvent.BUTTON2 -> MouseButton.MIDDLE
                    MouseEvent.BUTTON3 -> MouseButton.RIGHT
                    else -> null
                },
                scrollY = scroll,
                modifiers = e.modifiers(),
            )
        )
    }
    panel.addMouseListener(
        object : MouseAdapter() {
            override fun mousePressed(e: MouseEvent) = pointer(e, PointerAction.PRESS)

            override fun mouseReleased(e: MouseEvent) = pointer(e, PointerAction.RELEASE)

            override fun mouseExited(e: MouseEvent) = pointer(e, PointerAction.EXIT)
        }
    )
    panel.addMouseMotionListener(
        object : MouseMotionAdapter() {
            override fun mouseMoved(e: MouseEvent) = pointer(e, PointerAction.MOVE)

            override fun mouseDragged(e: MouseEvent) = pointer(e, PointerAction.MOVE)
        }
    )
    panel.addMouseWheelListener { pointer(it, PointerAction.SCROLL, it.preciseWheelRotation.toFloat()) }
    panel.focusTraversalKeysEnabled = false
    panel.addKeyListener(
        object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                session.key(KeyInput(e.uiKey(), true, e.modifiers()))
            }

            override fun keyReleased(e: KeyEvent) {
                session.key(KeyInput(e.uiKey(), false, e.modifiers()))
            }

            override fun keyTyped(e: KeyEvent) {
                if (!e.isControlDown && !e.isMetaDown && !Character.isISOControl(e.keyChar))
                    session.commitText(e.keyChar.toString())
            }
        }
    )
    val timer =
        Timer(16) {
            if (panel.width <= 0 || panel.height <= 0) return@Timer
            if (size != panel.size) {
                size = panel.size
                session.resize(desktopViewport(size.width, size.height))
                surface.close()
                surface = Surface.makeRasterN32Premul(size.width, size.height)
            }
            session.frame()?.use { frame ->
                surface.canvas.clear(0)
                frame.draw(surface.canvas)
                surface.makeImageSnapshot().use { image ->
                    image.encodeToData()!!.use { data -> bitmap = ImageIO.read(ByteArrayInputStream(data.bytes)) }
                }
                panel.repaint()
            }
        }
    window.addWindowFocusListener(
        object : WindowAdapter() {
            override fun windowGainedFocus(e: WindowEvent) {
                session.setFocused(true)
            }

            override fun windowLostFocus(e: WindowEvent) {
                session.setFocused(false)
            }
        }
    )
    window.addWindowListener(
        object : WindowAdapter() {
            override fun windowClosing(e: WindowEvent) {
                timer.stop()
                session.close()
                surface.close()
                window.dispose()
            }
        }
    )
    window.defaultCloseOperation = WindowConstants.DO_NOTHING_ON_CLOSE
    window.contentPane.add(panel)
    window.pack()
    window.setLocationRelativeTo(null)
    window.isVisible = true
    timer.start()
    panel.requestFocusInWindow()
}

private fun InputEvent.modifiers() = Modifiers(isShiftDown, isControlDown, isAltDown, isMetaDown)

/** AWT virtual keys already follow the active layout for letters and punctuation, as UiKey expects. */
private fun KeyEvent.uiKey(): UiKey {
    val numpad = keyLocation == KeyEvent.KEY_LOCATION_NUMPAD
    val right = keyLocation == KeyEvent.KEY_LOCATION_RIGHT
    return when (keyCode) {
        in KeyEvent.VK_A..KeyEvent.VK_Z -> UiKey.entries[UiKey.A.ordinal + keyCode - KeyEvent.VK_A]
        in KeyEvent.VK_0..KeyEvent.VK_9 -> UiKey.entries[UiKey.DIGIT_0.ordinal + keyCode - KeyEvent.VK_0]
        in KeyEvent.VK_F1..KeyEvent.VK_F12 -> UiKey.entries[UiKey.F1.ordinal + keyCode - KeyEvent.VK_F1]
        in KeyEvent.VK_NUMPAD0..KeyEvent.VK_NUMPAD9 ->
            UiKey.entries[UiKey.NUMPAD_0.ordinal + keyCode - KeyEvent.VK_NUMPAD0]
        KeyEvent.VK_MINUS -> UiKey.MINUS
        KeyEvent.VK_EQUALS -> if (numpad) UiKey.NUMPAD_EQUALS else UiKey.EQUALS
        KeyEvent.VK_OPEN_BRACKET -> UiKey.LEFT_BRACKET
        KeyEvent.VK_CLOSE_BRACKET -> UiKey.RIGHT_BRACKET
        KeyEvent.VK_BACK_SLASH -> UiKey.BACKSLASH
        KeyEvent.VK_SEMICOLON -> UiKey.SEMICOLON
        KeyEvent.VK_QUOTE -> UiKey.APOSTROPHE
        KeyEvent.VK_BACK_QUOTE -> UiKey.GRAVE
        KeyEvent.VK_COMMA -> UiKey.COMMA
        KeyEvent.VK_PERIOD -> UiKey.PERIOD
        KeyEvent.VK_SLASH -> UiKey.SLASH
        KeyEvent.VK_ENTER -> if (numpad) UiKey.NUMPAD_ENTER else UiKey.ENTER
        KeyEvent.VK_ESCAPE -> UiKey.ESCAPE
        KeyEvent.VK_TAB -> UiKey.TAB
        KeyEvent.VK_SPACE -> UiKey.SPACE
        KeyEvent.VK_BACK_SPACE -> UiKey.BACKSPACE
        KeyEvent.VK_DELETE -> UiKey.DELETE
        KeyEvent.VK_INSERT -> UiKey.INSERT
        KeyEvent.VK_LEFT,
        KeyEvent.VK_KP_LEFT -> UiKey.LEFT
        KeyEvent.VK_RIGHT,
        KeyEvent.VK_KP_RIGHT -> UiKey.RIGHT
        KeyEvent.VK_UP,
        KeyEvent.VK_KP_UP -> UiKey.UP
        KeyEvent.VK_DOWN,
        KeyEvent.VK_KP_DOWN -> UiKey.DOWN
        KeyEvent.VK_HOME -> UiKey.HOME
        KeyEvent.VK_END -> UiKey.END
        KeyEvent.VK_PAGE_UP -> UiKey.PAGE_UP
        KeyEvent.VK_PAGE_DOWN -> UiKey.PAGE_DOWN
        KeyEvent.VK_DECIMAL -> UiKey.NUMPAD_DECIMAL
        KeyEvent.VK_DIVIDE -> UiKey.NUMPAD_DIVIDE
        KeyEvent.VK_MULTIPLY -> UiKey.NUMPAD_MULTIPLY
        KeyEvent.VK_SUBTRACT -> UiKey.NUMPAD_SUBTRACT
        KeyEvent.VK_ADD -> UiKey.NUMPAD_ADD
        KeyEvent.VK_SHIFT -> if (right) UiKey.SHIFT_RIGHT else UiKey.SHIFT_LEFT
        KeyEvent.VK_CONTROL -> if (right) UiKey.CTRL_RIGHT else UiKey.CTRL_LEFT
        KeyEvent.VK_ALT -> if (right) UiKey.ALT_RIGHT else UiKey.ALT_LEFT
        KeyEvent.VK_ALT_GRAPH -> UiKey.ALT_RIGHT
        KeyEvent.VK_META,
        KeyEvent.VK_WINDOWS -> if (right) UiKey.META_RIGHT else UiKey.META_LEFT
        KeyEvent.VK_CAPS_LOCK -> UiKey.CAPS_LOCK
        KeyEvent.VK_NUM_LOCK -> UiKey.NUM_LOCK
        KeyEvent.VK_SCROLL_LOCK -> UiKey.SCROLL_LOCK
        KeyEvent.VK_PRINTSCREEN -> UiKey.PRINT_SCREEN
        KeyEvent.VK_PAUSE -> UiKey.PAUSE
        KeyEvent.VK_CONTEXT_MENU -> UiKey.MENU
        else -> UiKey.UNKNOWN
    }
}
