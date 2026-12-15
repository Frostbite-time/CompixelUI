# Items and native drawing

[简体中文](../zh-CN/items.md) · [All guides](../README.md)

CompixelUI brings Minecraft's native item icons, rich item tooltips, and arbitrary custom native rendering (such as 3D entities or block models) straight into Compose layouts, participating normally in clipping, scaling, opacity and z-order.

![Item catalog with 48 items and a vanilla enchanted Diamond Sword tooltip](../assets/items-en.png)

## Item icons: `ItemIcon` & `MinecraftItemIcon`

Displaying item icons takes two steps: capture an immutable `ItemIcon` snapshot on the game thread, then render it inside `@Composable` with `MinecraftItemIcon`:

```kotlin
class ItemCatalogScreen : ComposeScreen(Component.literal("Item Catalog")) {
    // Capture immutable snapshots on the game thread (constructor or gameState block)
    private val icons = listOf(
        ItemStack(Items.DIAMOND_SWORD),
        ItemStack(Items.ENCHANTED_GOLDEN_APPLE),
        ItemStack(Items.COMPASS),
    ).map { ItemIcon.snapshot(it) }

    @Composable
    override fun Content() {
        OreScreen(title = "Item Catalog", onClose = ::requestClose) {
            OreSlotGroup {
                Row {
                    icons.forEach { icon ->
                        MinecraftItemTooltip(icon) {
                            OreSlot {
                                MinecraftItemIcon(icon, Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
```

- `ItemIcon.snapshot(stack)` must run on the game thread and `stack` cannot be empty; reuse the same `ItemIcon` instance while the item hasn't changed rather than recreating it every frame.
- `MinecraftItemIcon` defaults to a minimum size of `16 × 16 dp` and can be resized with `Modifier.size(...)`.
- For live container slots backed by a menu, use `ComposeMenuSlots` in [Container screens](inventory.md).

### Custom 16×16 icons: `ItemIcon.drawn`

To draw non-`ItemStack` content inside a slot or icon box (such as fluid sprites or custom atlases), use `ItemIcon.drawn` in a local `16 × 16` native coordinate space:

```kotlin
val fluidIcon = ItemIcon.drawn(
    description = "Molten Redstone",
    refresh = NativeRefresh.GAME_TICK,
    drawing = { graphics ->
        graphics.blit(0, 0, 0, 16, 16, sprite)
    },
)
```

> On Minecraft `26.1.2+`, the graphics context parameter is `GuiGraphicsExtractor`.

## Native tooltips: `MinecraftItemTooltip`

Wrap any composable with `MinecraftItemTooltip(icon)` to show Minecraft's native rich tooltip on hover (preserving enchantments, attributes, formatting and modded tooltip components):

```kotlin
MinecraftItemTooltip(
    icon = swordIcon,
    delayMillis = 500, // Hover delay in ms (default 500; pass 0 for immediate display)
    enabled = true,
) {
    OreSlot { MinecraftItemIcon(swordIcon) }
}
```

Tooltips dismiss automatically on click, key press, scroll, window focus loss or when a modal dialog opens.

## Arbitrary native rectangles: `NativeDrawing` & `MinecraftNativeDrawing`

![Live 3D armored player entity rendered via NativeDrawing beside gear slots and stat bars](../assets/native-drawing-en.png)

To embed an arbitrary-sized native Minecraft render region (such as a 3D entity preview, block render or legacy rendering code) in Compose, create a `NativeDrawing` on the game thread and pass it to `MinecraftNativeDrawing`:

```kotlin
val entityPreview = NativeDrawing.create(
    description = "Player preview",
    refresh = NativeRefresh.FRAME,
    drawing = { ctx ->
        // ctx.graphics: native graphics context (GuiGraphics on 1.20.1/1.21.1, GuiGraphicsExtractor on 26.1.2+)
        // ctx.width / ctx.height: local logical dimensions starting at (0, 0)
        val player = Minecraft.getInstance().player ?: return@create
        InventoryScreen.renderEntityInInventoryFollowsAngle(
            ctx.graphics, 0, 0, ctx.width, ctx.height, 44, 0.0625f, -0.35f, -0.1f, player,
        )
    },
)

@Composable
override fun Content() {
    OreSurface(Modifier.size(92.dp, 132.dp), style = OreSurfaceStyle.Recessed) {
        MinecraftNativeDrawing(entityPreview, Modifier.fillMaxSize())
    }
}
```

On 26.4, replace the entity drawing call in the example with

```kotlin
EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
    ctx.graphics, 0, 0, ctx.width, ctx.height, 44f, 0.0625f, player,
)
```

- `NativeDrawing.create` must run on the game thread; the draw callback also runs on the game thread and must not read or write Compose state.
- Reuse the same `NativeDrawing` instance while its configuration hasn't changed; replace it with a new instance to force a static redraw.

## Refresh policy: `NativeRefresh`

Both `ItemIcon` and `NativeDrawing` use `NativeRefresh` to decide when to redraw (only visible entries on screen are refreshed):

| Policy | Typical use | Behavior |
| --- | --- | --- |
| `NativeRefresh.AUTO` | Default for `ItemIcon.snapshot` | Dynamic items (enchantment glint, animated sprites, custom renderers) refresh per game tick; static items redraw only when changed |
| `NativeRefresh.STATIC` | Known static content | Drawn once, unless resized or resource packs reload |
| `NativeRefresh.GAME_TICK` | Default for `ItemIcon.drawn` / `NativeDrawing` | Refreshes on Minecraft texture ticks (pauses when world/ticks freeze) |
| `NativeRefresh.FRAME` | High-FPS live previews (e.g. rotating 3D entity) | Redraws every render frame; use sparingly for large batches |
| `NativeRefresh.every(millis)` | Timed updates (`16..60_000 ms`) | Redraws on a fixed millisecond interval |

## Cache & frame-budget tuning

For large catalogs displaying hundreds of items, tune budgets via constructor parameters on `ComposeScreen`, `ComposeInventoryScreen`, `ComposeMenuScreen` or `ComposeHudLayer`:

```kotlin
class HugeCatalogScreen : ComposeScreen(
    title = Component.literal("Recipe Index"),
    nativeItemOptions = NativeItemOptions(
        imageSize = null,          // null = pixel-exact layout size; 16..256 fixes a uniform raster size
        cacheCapacity = 256,       // Off-screen retained icons (default 128 on screens, 256 on inventories)
        preparationsPerFrame = 64, // Max icons prepared per frame (default 64)
    ),
    nativeDrawingOptions = NativeDrawingOptions(
        cacheCapacity = 0,         // Off-screen retained native drawings (default 0)
        preparationsPerFrame = 4,  // Max native drawings prepared per frame (default 4)
    ),
) {
    @Composable
    override fun Content() {}
}
```

During profiling, inspect `nativeItemStatistics`, `nativeTooltipStatistics` and `nativeDrawingStatistics` on the host.
