package dev.compixel.testing.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.ClipboardPort
import dev.compixel.platform.KeyInput
import dev.compixel.platform.Modifiers
import dev.compixel.platform.MouseButton
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UiKey
import dev.compixel.platform.UriPort
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreMenuButton
import dev.compixel.ui.ore.button.OreSplitButton
import dev.compixel.ui.ore.display.OreCodeSnippet
import dev.compixel.ui.ore.display.OreCodeSnippetStyle
import dev.compixel.ui.ore.display.OreDataTable
import dev.compixel.ui.ore.display.OreInlineLoading
import dev.compixel.ui.ore.display.OreLoading
import dev.compixel.ui.ore.display.OreLoadingStatus
import dev.compixel.ui.ore.display.OreMultiSelectDataTable
import dev.compixel.ui.ore.display.OreSingleSelectDataTable
import dev.compixel.ui.ore.display.OreTableColumn
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.oreSortableColumn
import dev.compixel.ui.ore.layout.OreSection
import dev.compixel.ui.ore.layout.OreSectionChevronAlign
import dev.compixel.ui.ore.navigation.OreBreadcrumb
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OrePagination
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.overlay.OrePopover
import dev.compixel.ui.ore.overlay.OreToggletip
import dev.compixel.ui.ore.overlay.ProvideConfirmUriHandler
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.UiSoundPlayer
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class OreNewComponentsTest {
    private class MemoryClipboard : ClipboardPort {
        var text = ""

        override fun readText(): String = text

        override fun writeText(text: String) {
            this.text = text
        }
    }

    private fun clickAt(session: UiSession, rect: Rect) {
        session.frame()
        val p = rect.center
        session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
        session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, MouseButton.LEFT))
        session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, MouseButton.LEFT))
        session.frame()
    }

    private fun clickTarget(session: UiSession, bounds: Map<String, Rect>, id: String) {
        session.frame()
        clickAt(session, bounds.getValue(id))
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
    fun `OreMenuButton and OreSplitButton separate primary action from attached menu actions`() {
        val bounds = mutableMapOf<String, Rect>()
        var primaryRuns = 0
        var menuRuns = 0

        UiSession(Viewport(420, 220)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        OreMenuButton(
                            text = "Actions",
                            items = listOf(OreMenuItem("a", "Run menu") { menuRuns++ }),
                            modifier = Modifier.onGloballyPositioned { bounds["menu-btn"] = it.boundsInRoot() },
                        )
                        OreSplitButton(
                            text = "Save",
                            onClick = { primaryRuns++ },
                            items = listOf(OreMenuItem("b", "Save As") { menuRuns += 10 }),
                            modifier = Modifier.onGloballyPositioned { bounds["split-btn"] = it.boundsInRoot() },
                        )
                    }
                }
            }
            .use { session ->
                session.frame()
                val split = bounds.getValue("split-btn")
                // Left side triggers primary action directly.
                clickAt(session, Rect(split.left + 8f, split.top, split.left + 28f, split.bottom))
                assertEquals(1, primaryRuns)
                assertEquals(0, menuRuns)

                // Right chevron opens menu; Down + Enter invokes the secondary menu action.
                clickAt(session, Rect(split.right - 14f, split.top, split.right - 2f, split.bottom))
                session.key(KeyInput(UiKey.DOWN, true))
                session.key(KeyInput(UiKey.DOWN, false))
                session.key(KeyInput(UiKey.ENTER, true))
                session.key(KeyInput(UiKey.ENTER, false))
                session.frame()
                assertEquals(10, menuRuns)

                // OreMenuButton opens menu and executes its item via keyboard.
                clickAt(session, bounds.getValue("menu-btn"))
                session.key(KeyInput(UiKey.DOWN, true))
                session.key(KeyInput(UiKey.DOWN, false))
                session.key(KeyInput(UiKey.ENTER, true))
                session.key(KeyInput(UiKey.ENTER, false))
                session.frame()
                assertEquals(11, menuRuns)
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
