# 物品与原生绘制

[English](../en/items.md) · [全部指南](../README.md)

CompixelUI 可以把 Minecraft 原生渲染的物品图标、富文本物品提示，以及任意自定义原生画面（如 3D 实体、方块模型）直接放进 Compose 布局中，正常参与裁切、缩放、透明度与叠放次序。

![包含 48 件物品与附魔钻石剑原版悬浮提示的物品目录](../assets/items-zh-CN.png)

## 物品图标：`ItemIcon` 与 `MinecraftItemIcon`

使用物品图标分两步：在游戏线程创建不可变的 `ItemIcon` 快照句柄，再在 `@Composable` 中用 `MinecraftItemIcon` 渲染：

```kotlin
class ItemCatalogScreen : ComposeScreen(Component.literal("物品目录")) {
    // 在构造函数或 gameState 读取闭包中（游戏线程）创建快照句柄
    private val icons = listOf(
        ItemStack(Items.DIAMOND_SWORD),
        ItemStack(Items.ENCHANTED_GOLDEN_APPLE),
        ItemStack(Items.COMPASS),
    ).map { ItemIcon.snapshot(it) }

    @Composable
    override fun Content() {
        OreScreen(title = "物品目录", onClose = ::requestClose) {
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

- `ItemIcon.snapshot(stack)` 必须在游戏线程调用且 `stack` 不能为空；物品未变时请尽量复用同一个 `ItemIcon` 实例，不要每帧重建。
- `MinecraftItemIcon` 默认最小尺寸为 `16 × 16 dp`，可用 `Modifier.size(...)` 放大或缩小。
- 若需要展示容器菜单里的实时槽位，请直接使用[容器界面](inventory.md)的 `ComposeMenuSlots`。

### 自定义 16×16 图标：`ItemIcon.drawn`

想在槽位或图标位置绘制非 `ItemStack` 内容（如流体贴图、精灵图集）时，使用 `ItemIcon.drawn` 在 `16 × 16` 局部原生坐标系中绘制：

```kotlin
val fluidIcon = ItemIcon.drawn(
    description = "液态红石",
    refresh = NativeRefresh.GAME_TICK,
    drawing = { graphics ->
        graphics.blit(0, 0, 0, 16, 16, sprite)
    },
)
```

> 在 Minecraft `26.1.2+` 中，绘制上下文类型相应为 `GuiGraphicsExtractor`。

## 原生悬浮提示：`MinecraftItemTooltip`

用 `MinecraftItemTooltip(icon)` 包裹任意组件，鼠标悬停后即可显示原版富文本物品提示（保留附魔、属性、颜色与模组自定义提示行）：

```kotlin
MinecraftItemTooltip(
    icon = swordIcon,
    delayMillis = 500, // 悬停延迟（毫秒），默认 500；传 0 立即显示
    enabled = true,
) {
    OreSlot { MinecraftItemIcon(swordIcon) }
}
```

点击、按键、滚动、窗口失焦或弹出模态对话框时，提示会自动收起。

## 任意矩形原生绘制：`NativeDrawing` 与 `MinecraftNativeDrawing`

![通过 NativeDrawing 在 Compose 布局中实时渲染 3D 玩家角色与装备栏](../assets/native-drawing-zh-CN.png)

需要在 Compose 中嵌入任意尺寸的原版绘制区域（如 3D 实体预览、方块预览或既有渲染代码）时，在游戏线程创建 `NativeDrawing` 并交给 `MinecraftNativeDrawing`：

```kotlin
val entityPreview = NativeDrawing.create(
    description = "玩家预览",
    refresh = NativeRefresh.FRAME,
    drawing = { ctx ->
        // ctx.graphics: 原生绘图上下文（1.20.1/1.21.1 为 GuiGraphics，26.1.2+ 为 GuiGraphicsExtractor）
        // ctx.width / ctx.height: 本地逻辑宽高（从 0,0 开始）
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

在 26.4 中，将示例中的实体绘制调用替换为

```kotlin
EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
    ctx.graphics, 0, 0, ctx.width, ctx.height, 44f, 0.0625f, player,
)
```

- `NativeDrawing.create` 必须在游戏线程调用；绘制回调也运行在游戏线程，请勿在回调内读写 Compose 状态。
- 画面配置未变化时请复用同一个 `NativeDrawing` 实例；需要强制重绘静态画面时，用新实例替换即可。

## 刷新策略：`NativeRefresh`

`ItemIcon` 与 `NativeDrawing` 均通过 `NativeRefresh` 控制重绘频率（只对当前视口内可见的条目生效）：

| 策略 | 适用场景 | 行为 |
| --- | --- | --- |
| `NativeRefresh.AUTO` | `ItemIcon.snapshot` 默认 | 动态物品（附魔光效、动态纹理、自定义渲染器）按游戏刻刷新；静态物品仅在变化时重绘 |
| `NativeRefresh.STATIC` | 确定不变的静态内容 | 只绘制一次，除非尺寸变化或资源包重载 |
| `NativeRefresh.GAME_TICK` | `ItemIcon.drawn` / `NativeDrawing` 默认 | 跟随游戏纹理刻刷新（暂停或 tick 冻结时停止） |
| `NativeRefresh.FRAME` | 高帧率动态预览（如 3D 旋转实体） | 每渲染帧重绘，慎用于大批量条目 |
| `NativeRefresh.every(millis)` | 定时更新画面（`16..60_000 ms`） | 按指定毫秒间隔重绘 |

## 缓存与每帧预算调优

对于动辄展示数百件物品的目录界面，可在 `ComposeScreen`、`ComposeInventoryScreen`、`ComposeMenuScreen` 或 `ComposeHudLayer` 构造函数中调整预算参数：

```kotlin
class HugeCatalogScreen : ComposeScreen(
    title = Component.literal("配方大全"),
    nativeItemOptions = NativeItemOptions(
        imageSize = null,          // null = 按实际像素精确绘制；填 16..256 可固定统一尺寸（适合连续缩放动画）
        cacheCapacity = 256,       // 滚出视口后额外保留的图标数（普通界面默认 128，容器默认 256）
        preparationsPerFrame = 64, // 单帧最多准备的图标数（默认 64）
    ),
    nativeDrawingOptions = NativeDrawingOptions(
        cacheCapacity = 0,         // 非可见大区域绘制的保留数（默认 0）
        preparationsPerFrame = 4,  // 单帧最多准备的原生绘制数（默认 4）
    ),
) {
    @Composable
    override fun Content() {}
}
```

开发剖析时，可通过宿主的 `nativeItemStatistics`、`nativeTooltipStatistics` 与 `nativeDrawingStatistics` 查看实时命中与绘制统计。
