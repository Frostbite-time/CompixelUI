package dev.compixel.demo.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.display.OreText as Text
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

class ItemBrowserModel {
    var count by mutableIntStateOf(1000)
    var selected by mutableIntStateOf(-1)
    var scrollTarget by mutableIntStateOf(0)
    var firstVisible by mutableIntStateOf(0)
    var hitX by mutableFloatStateOf(0f)
    var hitY by mutableFloatStateOf(0f)
    var previewBounds by mutableStateOf<Rect?>(null)
    val visibleCells = mutableMapOf<Int, Rect>()
    var edgeTooltipBounds: Rect? = null
}

/** The native item slot is injected by the version adapter; this demo has no Minecraft imports. */
@Composable
fun ItemBrowserDemo(
    model: ItemBrowserModel,
    labels: List<String>,
    modifier: Modifier = Modifier,
    previewItem: (@Composable (Int, Modifier) -> Unit)? = null,
    item: @Composable (Int, Modifier) -> Unit,
) {
    require(labels.size >= 4)
    val colors = OreTheme.colors
    val grid = rememberLazyGridState()
    val sample = previewItem ?: item
    LaunchedEffect(model.scrollTarget) { grid.scrollToItem(model.scrollTarget.coerceIn(0, model.count - 1)) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Native items", style = OreTheme.typography.headline, modifier = Modifier.weight(1f))
            OreTabRow(Modifier.width(110.dp)) {
                OreTab("1k", model.count == 1000, { model.count = 1000 }, Modifier.weight(1f))
                OreTab("10k", model.count == 10000, { model.count = 10000 }, Modifier.weight(1f))
            }
        }
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
            Row(
                Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                sample(0, Modifier.size(24.dp))
                sample(1, Modifier.size(32.dp))
                // Preserve exact preview region geometry for GPU acceptance checks.
                Box(
                    Modifier.size(36.dp)
                        .onGloballyPositioned { model.previewBounds = it.boundsInRoot() }
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF344A39))
                ) {
                    sample(
                        3,
                        Modifier.requiredSize(48.dp).graphicsLayer {
                            rotationZ = 25f
                            alpha = 0.75f
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        },
                    )
                }
                Text(
                    "Scale · clip · rotate · glint",
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
            }
        }
        OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
            LazyVerticalGrid(
                GridCells.Adaptive(64.dp),
                Modifier.fillMaxSize().padding(4.dp),
                state = grid,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(model.count, key = { it }) { index ->
                    val source = index % labels.size
                    val isSelected = model.selected == index
                    DisposableEffect(index) { onDispose { model.visibleCells.remove(index) } }
                    Column(
                        Modifier.fillMaxWidth()
                            .height(52.dp)
                            .background(if (isSelected) colors[OreColors.rowSelected] else colors[OreColors.panel])
                            .border(
                                1.dp,
                                if (isSelected) colors[OreColors.indicator] else colors[OreColors.border],
                            )
                            .clickable { model.selected = index }
                            .onGloballyPositioned { coordinates ->
                                model.visibleCells[index] = coordinates.boundsInRoot()
                                if (index == grid.firstVisibleItemIndex) {
                                    val center = coordinates.boundsInRoot().center
                                    model.firstVisible = index
                                    model.hitX = center.x
                                    model.hitY = center.y
                                }
                            }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        item(source, Modifier.size(28.dp))
                        Text(labels[source], maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "Selected: " + model.selected + " · " + model.count + " items",
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
                modifier = Modifier.weight(1f),
            )
            Text(
                "Hover for item details",
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
            sample(
                if (labels.size > 8) 8 else 3,
                Modifier.size(18.dp).onGloballyPositioned { model.edgeTooltipBounds = it.boundsInRoot() },
            )
        }
    }
}
