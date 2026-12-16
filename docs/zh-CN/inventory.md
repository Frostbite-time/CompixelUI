# 容器界面

[English](../en/inventory.md) · [全部指南](../README.md)

CompixelUI 为服务端驱动的 `AbstractContainerMenu` 提供容器宿主：你可以用 Compose 自由排布物品槽位与周边控件，同时完整保留原版的点击、拖拽分堆、Shift 快捷转移、热键交换、手持物与原版提示框，以及配方查看器（JEI / REI / EMI 等）的兼容。

![带容量条、锁定开关、标记槽位与附魔书悬浮提示的储物箱界面](../assets/storage-zh-CN.png)

## 1. 标准容器界面：`ComposeInventoryScreen`

继承 `ComposeInventoryScreen<M>`，在 `Content(slots)` 中通过 `slots.Slot(slotId)` 放置容器槽位；槽位布局在哪里，点击命中区与悬浮提示就自动跟随到哪里：

```kotlin
class StorageBoxScreen(menu: StorageBoxMenu, title: Component) :
    ComposeInventoryScreen<StorageBoxMenu>(menu, title) {

    @Composable
    override fun Content(slots: ComposeMenuSlots<StorageBoxMenu>) {
        val used by gameState { (0 until 27).count { !container.slots[it].item.isEmpty } }

        OreScreen(
            title = "储物箱",
            maxWidth = 186.dp,
            maxHeight = 216.dp,
            actions = { OreBadge("$used / 27", tone = OreTone.Info) },
            // 同步容器主面板边界，供原版判断“点击界面外丢弃物品”与配方查看器避让
            panelModifier = slots.areaModifier(),
        ) {
            OreSlotGroup {
                Column {
                    for (r in 0 until 3) Row { for (c in 0 until 9) slots.Slot(r * 9 + c) }
                }
            }
            OreText("物品栏", style = OreTheme.typography.caption, color = OreTheme.colors[OreColors.mutedText])
            OreSlotGroup {
                Column {
                    for (r in 0 until 3) Row { for (c in 0 until 9) slots.Slot(27 + r * 9 + c) }
                }
            }
            OreSlotGroup {
                Row { for (c in 0 until 9) slots.Slot(54 + c) }
            }
        }
    }
}
```

> **务必为面板挂上 `slots.areaModifier()`**：缺少它时，原版无法准确判断是否点击在界面外（丢弃手持物品），配方查看器也无法准确避让界面区域。

注册方式与原版容器界面相同：
- **NeoForge（1.21.1 / 26.1.2 / 26.2 / 26.3）**：在 `RegisterMenuScreensEvent` 中调用 `event.register(ModMenus.STORAGE_BOX.get()) { menu, _, title -> StorageBoxScreen(menu, title) }`。
- **Forge 1.20.1**：在 `FMLClientSetupEvent`（`event.enqueueWork` 内）调用 `MenuScreens.register(...)`。

**NeoForge 26.4** 在客户端初始化时注册界面。将 `examplemod` 替换为菜单所属的模组 ID。

```kotlin
val screens = DependentDeferredRegister.createMenuScreens("examplemod")
screens.registerScreen(ModMenus.STORAGE_BOX) { menu, _, title -> StorageBoxScreen(menu, title) }
screens.register(modBus)
```

创建原生 `Slot` 时传入对应的 `Slot.Section`，供原版分组和键盘导航使用。继续在 Compose 中按菜单 ID 放置槽位，适配器自动同步原生控件的位置和裁剪范围。

## 2. 槽位外观与自定义绘制

### 默认 Ore 槽位

```kotlin
slots.Slot(
    slotId = index,
    modifier = Modifier, // 默认跟随 OreMetrics（18×18 dp）
    showAmount = true,   // 过滤槽或展示槽可设为 false 隐藏数量
    overlay = { state -> /* 可选叠加层，绘制在物品与数量之上 */ },
)
```

放进 `OreSlotGroup` 时槽位自动拼成整片网格，单独放置时呈现独立凹槽；空的盔甲槽或模板槽会自动保留原版空槽图标。

`modifier` 控制槽框和点击区域，`contentModifier` 控制图标尺寸。标准主题下，即使放大槽位，图标也默认保持 16 dp。在 26 dp 槽位中，可以用 `Modifier.size(20.dp)` 指定 20 dp 图标，也可以让图标填满 24 dp 的内部区域。

```kotlin
slots.Slot(slotId = outputIndex, modifier = Modifier.size(26.dp), contentModifier = Modifier.fillMaxSize())
```

### 槽位数量

普通物品槽默认使用标准字号 `Normal`。存储网格的数量通常较长，可以统一选用紧凑字号 `Compact`。

```kotlin
slots.Slot(slotId = inventoryIndex)
slots.Slot(slotId = storageIndex, amountSize = OreSlotAmountSize.Compact)
```

在默认字体缩放下，18 dp 槽位的内部区域为 16 dp，`Normal` 对应 9 sp，`Compact` 对应 6 sp。两档都随内部区域缩放，改变数量或图标大小时字号保持不变。连续网格中出现 `999K` 等四字符标签时，即使槽位放大到 26 dp，也建议使用 `Compact`，避免文字覆盖左侧槽位。

默认适配器隐藏单件物品的数量，从 1,000 开始按每千一档使用 `K M G T P E` 缩写。换算后小于 10 时截取一位小数并省略末尾的零，达到 10 后只保留整数。例如 1,299 显示为 `1.2K`，12,999 显示为 `12K`，999,999 显示为 `999K`。拖拽分配预览使用相同的格式化器，且可以显示 `1`。

通过 `dev.compixel.slots.SlotAmountFormatter` 可以使用完整数字、自定义格式，或为虚拟资源的 `Long` 数量生成文本。

```kotlin
val plain = VanillaMenuSlotAdapter(menu, amountFormatter = SlotAmountFormatter.Plain)
val custom = VanillaMenuSlotAdapter(menu) { count -> if (count > 999) "999+" else count.toString() }
val label = SlotAmountFormatter.Default.format(1_299L) // "1.2K"
```

将所选适配器传给 `ComposeMenuSlots(menu, plain)` 或 `ComposeMenuSlots(menu, custom)`。直接传入 `MenuSlotVisual.amount` 或 `OreSlot(amount = "1.2K")` 的文本会在所有槽位宽度下原样显示，传空字符串即可隐藏数量。

`OreSlot(amount = "64")` 将数量绘制在裁剪后的物品之上，阴影可以压到槽框右下边缘，点击范围保持不变。自行提供物品快照时请将堆叠数设为 1，避免重复绘制数量。自定义布局可以将 `OreSlotAmount("1.2K", size = OreSlotAmountSize.Compact)` 与物品并列放置，对齐槽框右下角，也可以自行绘制标签。

### 完全自定义槽位内容

需要非标准尺寸或特殊外观（如大输出框、流体槽）时，使用带 `content` 参数的重载，原版交互与提示依然全部生效：

```kotlin
slots.Slot(slotId = outputIndex, modifier = Modifier.size(26.dp)) { state ->
    Box(
        Modifier.fillMaxSize().background(if (state.hovered) Color(0xFF3E4458) else Color(0xFF222531)),
        contentAlignment = Alignment.Center,
    ) {
        state.icon?.let { MinecraftItemIcon(it, Modifier.size(20.dp)) }
        if (state.amount.isNotEmpty()) {
            OreSlotAmount(state.amount, Modifier.align(Alignment.BottomEnd), contentSize = 20.dp)
        }
    }
}
```

## 3. 模态弹窗与界面生命周期

- **浮层下方的槽位**从 0.3.1 起自动受到保护。对话框和拦截外部按下事件的弹窗会阻止容器交互，包括手持物品时点击窗口外部。非模态面板只遮挡自身覆盖的区域。需要独立锁定菜单时，仍可使用 `slots.Interaction(enabled = false)`，关闭浮层不会解除这项限制。
- 在可交互槽位上**滚动鼠标滚轮**时，如果原生控件和 Compose 都未消费事件，其他容器监听器可以继续处理。自定义槽位如果已处理滚轮，请对相应的指针变化调用 `consume()`。
- **覆盖挂起**：从容器跳去配方查看器或颜色编辑器时，容器界面保持挂起而不销毁，返回后输入框文字、滚动位置和页签状态完好保留。
- **回调钩子**：仅当菜单真正关闭时调用一次 `menuClosed()`；每刻刷新槽位前调用 `inventoryTick()`。

## 4. 无槽位菜单界面：`ComposeMenuScreen`

如果服务端菜单没有任何物品槽位（如机器配置、权限管理面板），继承 `ComposeMenuScreen<M>` 即可，它会自动处理背包键关闭、服务端关闭同步与覆盖挂起：

```kotlin
class TerminalConfigScreen(menu: TerminalConfigMenu, title: Component) :
    ComposeMenuScreen<TerminalConfigMenu>(menu, title) {

    @Composable
    override fun Content() {
        // 用 gameState 读取 menu 数据，用 menuSync().request(...) 或 gameThread.post 发回服务端
    }
}
```

## 5. 自定义槽位适配与手势策略

向 `ComposeInventoryScreen` 传入自定义的 `ComposeMenuSlots(container, MySlotAdapter(container))`（通常继承 `VanillaMenuSlotAdapter`），可按槽位定制外观、提示与交互：

| 方法 | 用途 |
| --- | --- |
| `visual(slot, previous)` | 返回 `MenuSlotVisual(icon, amount, marked)`。可设置 `marked = true` 标记过滤槽，或通过 `amount` 提供格式化后的数量文本。 |
| `behavior(slot)` | 返回该槽位的 `SlotBehavior` 手势策略 |
| `canDragTo(slot)` | 控制拖拽分堆是否允许经过该槽位 |
| `localAction(slot, action)` | 处理被 `SlotBehavior` 拦截为本地意图的点击 |
| `execute(slotId, button, type)` | 默认走原版点击；仅自建虚拟存储协议时重写 |
| `tooltip(graphics, slot, x, y)` | 定制该槽位的原生悬浮提示 |

使用 `SlotBehavior` 可以把右键等手势替换为客户端本地动作（同时避免拖拽误触发）：

```kotlin
private val filterSlotBehavior = SlotBehavior.standard()
    .replaceClick(1, SlotIntent.Local("edit_filter"))
```

既有原生 `AbstractContainerScreen` 若想先单独引入 `SlotBehavior`，也可以继承 `SlotBehaviorScreen<M>`。

## 6. 声明式快捷转移路由：`SlotTransferRoutes`

用 `SlotTransferRoutes` 按分组声明 Shift+左键转移顺序，替代手写易错的槽位区间判断：

```kotlin
class MachineMenu(containerId: Int, playerInv: Inventory) : AbstractContainerMenu(TYPE, containerId) {
    private val transferRoutes: SlotTransferRoutes

    init {
        // 0 = 输入, 1 = 燃料, 2 = 输出, 3..29 = 背包, 30..38 = 快捷栏
        // ... addSlot(...) ...
        transferRoutes = SlotTransferRoutes.builder(slots.size)
            .group("input", 0, 1)
            .group("fuel", 1, 2)
            .group("output", 2, 3)
            .group("inventory", 3, 30)
            .group("hotbar", 30, 39)
            .route("output", "hotbar", "inventory")
            .route("input", "inventory", "hotbar")
            .route("fuel", "inventory", "hotbar")
            .route("inventory", "input", "fuel", "hotbar")
            .route("hotbar", "input", "fuel", "inventory")
            .build()
    }

    override fun quickMoveStack(player: Player, index: Int): ItemStack =
        NativeSlotTransfers.quickMove(this, player, index, transferRoutes)
}
```

`NativeSlotTransfers.quickMove` 会自动先合并同类堆叠再占空槽，并尊重 `mayPickup`、`mayPlace` 与堆叠上限；涉及特殊扣料结算的合成/交易结果槽（`ResultSlot` / `MerchantResultSlot`）请按原版逻辑单独处理。
