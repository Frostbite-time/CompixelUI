package dev.compixel.testing.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.*
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.platform.KeyInput
import dev.compixel.platform.Modifiers
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UiKey
import dev.compixel.platform.UriPort
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.display.OreDataTable
import dev.compixel.ui.ore.display.OreMultiSelectDataTable
import dev.compixel.ui.ore.display.OreSingleSelectDataTable
import dev.compixel.ui.ore.display.OreTableColumn
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.oreSortableColumn
import dev.compixel.ui.ore.navigation.OreBreadcrumb
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OrePagination
import dev.compixel.ui.ore.navigation.OreTreeNode
import dev.compixel.ui.ore.navigation.OreTreeView
import dev.compixel.ui.ore.overlay.ProvideConfirmUriHandler
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.UiSoundPlayer
import kotlin.test.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class OreNavigationAndDataTest {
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
        BoxFixture { b ->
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
        BoxFixture { b ->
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
    fun `read-only OreListItem ignores row clicks and sounds while keeping trailing actions interactive`() {
        val sounds = mutableListOf<SoundSpec>()
        val bounds = mutableMapOf<String, Rect>()
        var trailingClicks = 0

        UiSession(Viewport(360, 140)) {
                CompositionLocalProvider(LocalSoundPlayer provides UiSoundPlayer { sounds += it }) {
                    OreTheme {
                        OreListItem(
                            headline = "Throughput",
                            supportingText = "Overworld Core",
                            modifier =
                                Modifier.fillMaxWidth().onGloballyPositioned { bounds["row"] = it.boundsInRoot() },
                            trailing = {
                                OreButton(
                                    "Copy",
                                    { trailingClicks++ },
                                    Modifier.onGloballyPositioned { bounds["btn"] = it.boundsInRoot() },
                                )
                            },
                            striped = true,
                        )
                    }
                }
            }
            .use { session ->
                session.frame()
                // Click on left side of read-only row: must play no sound and not trigger trailing action.
                val row = bounds.getValue("row")
                val leftPoint = Rect(row.left + 8f, row.top, row.left + 24f, row.bottom)
                clickAt(session, leftPoint)
                assertEquals(0, trailingClicks)
                assertTrue(sounds.isEmpty())

                // Clicking trailing button inside the read-only row still works normally.
                clickAt(session, bounds.getValue("btn"))
                assertEquals(1, trailingClicks)
                assertEquals(1, sounds.size)
            }
    }

    @Test
    fun `OreLink inside ProvideConfirmUriHandler opens confirmation dialog before delegating to UriPort`() {
        val opened = mutableListOf<String>()
        val clipboard = MemoryClipboard()
        val bounds = mutableMapOf<String, Rect>()
        val targetUrl = "https://github.com/Frostbite-time/CompixelUI"

        UiSession(Viewport(440, 280), clipboard = clipboard, uri = UriPort { opened += it }) {
                OreTheme {
                    ProvideConfirmUriHandler {
                        Column(Modifier.fillMaxSize()) {
                            OreLink(
                                text = "GitHub",
                                url = targetUrl,
                                modifier = Modifier.onGloballyPositioned { bounds["link"] = it.boundsInRoot() },
                            )
                        }
                    }
                }
            }
            .use { session ->
                clickTarget(session, bounds, "link")
                // Upstream URI must NOT fire until user confirms in OreConfirmLinkDialog.
                assertTrue(opened.isEmpty())
                // Confirm dialog renders; pressing Escape dismisses without opening.
                session.key(KeyInput(UiKey.ESCAPE, true))
                session.key(KeyInput(UiKey.ESCAPE, false))
                session.frame()
                assertTrue(opened.isEmpty())
            }
    }

    @Test
    fun `OreBreadcrumb navigates directly and auto-collapses when exceeding available width`() {
        val bounds = mutableMapOf<String, Rect>()
        var path by mutableStateOf(listOf("Root", "Storage Vault", "Automation Lines", "Blast Smelting", "Steel"))
        var containerWidth by mutableStateOf(420.dp)

        UiSession(Viewport(440, 220)) {
                OreTheme {
                    OreBreadcrumb(
                        items = path,
                        onSelect = { idx -> path = path.take(idx + 1) },
                        modifier =
                            Modifier.width(containerWidth).onGloballyPositioned { bounds["bc"] = it.boundsInRoot() },
                    )
                }
            }
            .use { session ->
                session.frame()
                // Narrow container forces automatic width-based collapsing without overflowing containerWidth.
                containerWidth = 150.dp
                session.frame()
                val narrowBc = bounds.getValue("bc")
                assertTrue(narrowBc.width <= 151f)

                // Click the first segment ("Root") near the left edge of the breadcrumb trail.
                clickAt(session, Rect(narrowBc.left + 4f, narrowBc.top, narrowBc.left + 20f, narrowBc.bottom))
                assertEquals(listOf("Root"), path)
            }
    }

    @Test
    fun `OrePagination steps pages and OreDataTable family supports multi-select persistent bar and single-select`() {
        val bounds = mutableMapOf<String, Rect>()
        var page by mutableIntStateOf(1)
        var selected by mutableStateOf<Set<Any>>(emptySet())
        var singleSelected by mutableStateOf<Any?>("Alpha")
        var batchTriggered = 0
        val rows = listOf("Alpha" to 10, "Beta" to 50, "Gamma" to 25)

        UiSession(Viewport(440, 360)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        OrePagination(
                            page = page,
                            totalItems = 45,
                            pageSize = 20,
                            onPageChange = { page = it },
                            modifier = Modifier.onGloballyPositioned { bounds["pager"] = it.boundsInRoot() },
                        )
                        OreMultiSelectDataTable(
                            items = rows,
                            key = { it.first },
                            columns =
                                listOf(
                                    oreSortableColumn<Pair<String, Int>, String>("name", "Name", { it.first }) {
                                        OreText(
                                            it.first,
                                            Modifier.onGloballyPositioned { c ->
                                                bounds["multi-${it.first}"] = c.boundsInRoot()
                                            },
                                        )
                                    },
                                    oreSortableColumn<Pair<String, Int>, Int>("val", "Value", { it.second }) {
                                        OreText(it.second.toString())
                                    },
                                ),
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            selectedKeys = selected,
                            onSelectionChange = { selected = it },
                            toolbar = {
                                OreText(
                                    "Toolbar",
                                    Modifier.onGloballyPositioned { bounds["toolbar"] = it.boundsInRoot() },
                                )
                            },
                            batchActions = { count, clear ->
                                OreButton(
                                    "Batch",
                                    {
                                        batchTriggered++
                                        clear()
                                    },
                                    Modifier.onGloballyPositioned { bounds["batch"] = it.boundsInRoot() },
                                    enabled = count > 0,
                                )
                            },
                        )
                        OreSingleSelectDataTable(
                            items = rows.take(2),
                            key = { it.first },
                            selectedKey = singleSelected,
                            onSelectionChange = { singleSelected = it },
                            modifier = Modifier.onGloballyPositioned { bounds["single-table"] = it.boundsInRoot() },
                            columns =
                                listOf(
                                    OreTableColumn("k", "Key") {
                                        OreText(
                                            it.first,
                                            Modifier.onGloballyPositioned { c ->
                                                bounds["single-${it.first}"] = c.boundsInRoot()
                                            },
                                        )
                                    }
                                ),
                        )
                        // Base lightweight table without selection chrome composes cleanly too.
                        OreDataTable(
                            items = rows.take(2),
                            key = { it.first },
                            columns = listOf(OreTableColumn("k", "Key") { OreText(it.first) }),
                        )
                    }
                }
            }
            .use { session ->
                session.frame()
                // Click the rightmost Next button on OrePagination.
                val pager = bounds.getValue("pager")
                clickAt(session, Rect(pager.right - 22f, pager.top, pager.right - 6f, pager.bottom))
                assertEquals(2, page)

                // Persistent batch bar is already present at 0 selected, keeping toolbar visible and row Y fixed.
                val toolbarBefore = bounds.getValue("toolbar")
                val rowBefore = bounds.getValue("multi-Alpha")
                assertTrue("batch" in bounds)
                // Selecting a row enables the batch button without covering the toolbar or shifting rows vertically.
                selected = setOf("Alpha")
                session.frame()
                assertEquals(toolbarBefore, bounds.getValue("toolbar"))
                assertEquals(rowBefore.top, bounds.getValue("multi-Alpha").top)
                clickAt(session, bounds.getValue("batch"))
                assertEquals(1, batchTriggered)
                assertTrue(selected.isEmpty())

                // Single-select table leaves row body clicks inert when onRowClick == null (matching multi-select),
                // and switches selection when clicking the leading OreRadioButton.
                val betaText = bounds.getValue("single-Beta")
                val singleTable = bounds.getValue("single-table")
                clickAt(session, betaText)
                assertEquals("Alpha", singleSelected)
                clickAt(session, Rect(singleTable.left + 8f, betaText.top, singleTable.left + 22f, betaText.bottom))
                assertEquals("Beta", singleSelected)
            }
    }

    @Test
    fun `OrePagination supports direct numeric page jump, Escape revert, and ghost menu dropdown on large page counts`() {
        val bounds = mutableMapOf<String, Rect>()
        var page by mutableIntStateOf(1)

        UiSession(Viewport(440, 260)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        OrePagination(
                            page = page,
                            totalItems = 10_000,
                            pageSize = 20,
                            onPageChange = { page = it },
                            modifier = Modifier.onGloballyPositioned { bounds["pager"] = it.boundsInRoot() },
                        )
                    }
                }
            }
            .use { session ->
                fun press(key: UiKey, modifiers: Modifiers = Modifiers()) {
                    session.key(KeyInput(key, true, modifiers))
                    session.key(KeyInput(key, false, modifiers))
                    session.frame()
                }

                val isMac = System.getProperty("os.name", "").lowercase().contains("mac")
                val selectAllModifiers = if (isMac) Modifiers(meta = true) else Modifiers(control = true)
                session.frame()
                val pager = bounds.getValue("pager")
                val inputArea = Rect(pager.right - 122f, pager.top + 4f, pager.right - 92f, pager.bottom - 4f)
                val suffixArea = Rect(pager.right - 88f, pager.top + 4f, pager.right - 68f, pager.bottom - 4f)
                val menuTrigger = Rect(pager.right - 65f, pager.top + 4f, pager.right - 53f, pager.bottom - 4f)

                // Direct numeric page entry + Enter jumps straight to page 237.
                clickAt(session, suffixArea)
                assertTrue(session.hasTextInputFocus, "Clicking recessed page field must focus text input")
                assertTrue(session.commitText("237"))
                session.frame()
                press(UiKey.ENTER)
                assertEquals(237, page)

                // Out-of-range page input clamps safely to totalPages (500) on Enter.
                clickAt(session, inputArea)
                press(UiKey.A, selectAllModifiers)
                assertTrue(session.commitText("9999"))
                session.frame()
                press(UiKey.ENTER)
                assertEquals(500, page)

                // Escape discards draft without changing page.
                clickAt(session, inputArea)
                press(UiKey.A, selectAllModifiers)
                assertTrue(session.commitText("42"))
                session.frame()
                press(UiKey.ESCAPE)
                assertEquals(500, page)

                // Right-hand ghost menu button opens OreMenu even on 500 pages and selects first entry (page 1).
                clickAt(session, menuTrigger)
                press(UiKey.DOWN)
                press(UiKey.ENTER)
                assertEquals(1, page)
            }
    }
}
