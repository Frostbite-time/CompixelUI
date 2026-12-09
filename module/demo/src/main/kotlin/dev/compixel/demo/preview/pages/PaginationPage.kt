package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OrePagination
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun PaginationPage(model: DemoModel) {
    val total = 128
    val startIndex = ((model.paginationPage - 1) * model.paginationPageSize).coerceIn(0, total)
    val endIndex = (startIndex + model.paginationPageSize).coerceAtMost(total)
    val pageItemCount = (endIndex - startIndex).coerceAtLeast(0)
    val listState = rememberLazyListState()
    val showScrollbar by remember { derivedStateOf { listState.canScrollForward || listState.canScrollBackward } }
    LaunchedEffect(model.paginationPage, model.paginationPageSize) { listState.scrollToItem(0) }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Pagination", "分页器"),
            subtitle =
                model.tr(
                    "Unified pagination bar with per-page selector, item range readout, editable page jump field with dropdown picker, and previous/next controls.",
                    "包含每页条数切换、条目区间统计、支持直接输入与下拉选择的页码跳转框，以及上下翻页按钮的统一分页条。",
                ),
            apiTag = "OrePagination",
        )
        ShowcaseGroup(
            title = model.tr("Interactive paged slice", "分页列表联动演示"),
            description =
                model.tr(
                    "Type a page number and press Enter, pick from the chevron menu, or step pages; all items in the current page scroll inside the bounded list.",
                    "支持直接输入页码回车跳转、点击右侧箭头展开选择或上下翻页；当前页全部条目在限高列表内可滚动查看。",
                ),
        ) {
            OrePagination(
                page = model.paginationPage,
                totalItems = total,
                pageSize = model.paginationPageSize,
                onPageChange = { model.paginationPage = it },
                pageSizeOptions = listOf(10, 20, 50),
                onPageSizeChange = { nextSize ->
                    model.paginationPageSize = nextSize
                    model.paginationPage = 1
                },
                itemsRangeLabel = { s, e, t -> model.tr("$s-$e of $t", "第 $s–$e 项，共 $t 项") },
                pageSizeLabel = model.tr("Per page", "每页"),
                previousDescription = model.tr("Previous page", "上一页"),
                nextDescription = model.tr("Next page", "下一页"),
                pageMenuDescription = model.tr("Select page", "选择页码"),
            )
            OreSurface(Modifier.fillMaxWidth().height(168.dp), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        Modifier.fillMaxSize()
                            .padding(end = if (showScrollbar) OreTheme.metrics.scrollbarWidth else 0.dp),
                        state = listState,
                    ) {
                        items(pageItemCount, key = { offset -> startIndex + offset }) { offset ->
                            val number = startIndex + offset + 1
                            OreListItem(
                                headline = model.tr("Document #$number", "文档记录 #$number"),
                                supportingText =
                                    model.tr(
                                        "Page ${model.paginationPage} · Row ${offset + 1}",
                                        "第 ${model.paginationPage} 页 · 第 ${offset + 1} 条",
                                    ),
                                striped = offset % 2 == 1,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (showScrollbar) {
                        OreScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Empty dataset state", "空数据边界态"),
            description =
                model.tr("Gracefully disables step controls when totalItems == 0.", "当总数为 0 时安全禁用翻页控件并显示空提示。"),
        ) {
            OrePagination(
                page = 1,
                totalItems = 0,
                pageSize = 20,
                onPageChange = {},
                emptyLabel = model.tr("0 items", "暂无条目"),
            )
        }
    }
}
