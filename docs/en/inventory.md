# Container screens

[简体中文](../zh-CN/inventory.md) · [All guides](../README.md)

CompixelUI hosts server-driven `AbstractContainerMenu` screens so you can lay out item slots and surrounding controls with Compose while keeping vanilla clicks, drag-splitting, shift-clicks, hotbar swaps, carried items, vanilla tooltips, and recipe viewers (JEI / REI / EMI) working seamlessly.

![Storage container screen with capacity bar, lock switch, marked slots and an Enchanted Book tooltip](../assets/storage-en.png)

## 1. Standard container screens: `ComposeInventoryScreen`

Subclass `ComposeInventoryScreen<M>` and place slots inside `Content(slots)` with `slots.Slot(slotId)`. Hitboxes and tooltips automatically follow wherever Compose lays out each slot:

```kotlin
class StorageBoxScreen(menu: StorageBoxMenu, title: Component) :
    ComposeInventoryScreen<StorageBoxMenu>(menu, title) {

    @Composable
    override fun Content(slots: ComposeMenuSlots<StorageBoxMenu>) {
        val used by gameState { (0 until 27).count { !container.slots[it].item.isEmpty } }

        OreScreen(
            title = "Storage",
            maxWidth = 186.dp,
            maxHeight = 216.dp,
            actions = { OreBadge("$used / 27", tone = OreTone.Info) },
            // Syncs panel bounds for outside-click dropping and recipe-viewer exclusion
            panelModifier = slots.areaModifier(),
        ) {
            OreSlotGroup {
                Column {
                    for (r in 0 until 3) Row { for (c in 0 until 9) slots.Slot(r * 9 + c) }
                }
            }
            OreText("Inventory", style = OreTheme.typography.caption, color = OreTheme.colors[OreColors.mutedText])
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

> **Always attach `slots.areaModifier()` to your panel**: without it, vanilla cannot tell when a player clicks outside the container (to drop the carried stack) and recipe viewers cannot avoid overlapping your panel.

Register the screen the same way as vanilla containers:
- **NeoForge (1.21.1 / 26.1.2 / 26.2 / 26.3)**: inside `RegisterMenuScreensEvent`, call `event.register(ModMenus.STORAGE_BOX.get()) { menu, _, title -> StorageBoxScreen(menu, title) }`.
- **Forge 1.20.1**: inside `FMLClientSetupEvent` (`event.enqueueWork`), call `MenuScreens.register(...)`.

On **NeoForge 26.4**, register the screen during client initialization. Replace `examplemod` with the mod ID that owns the menu.

```kotlin
val screens = DependentDeferredRegister.createMenuScreens("examplemod")
screens.registerScreen(ModMenus.STORAGE_BOX) { menu, _, title -> StorageBoxScreen(menu, title) }
screens.register(modBus)
```

Pass the appropriate `Slot.Section` when constructing each native `Slot` for grouping and keyboard navigation. Keep placing slots by menu index in Compose. The adapter synchronizes the native widgets with their clipped layout.

## 2. Slot styling & custom rendering

### Default Ore slots

```kotlin
slots.Slot(
    slotId = index,
    modifier = Modifier, // Defaults to OreMetrics (18×18 dp)
    showAmount = true,   // Set false on filter/ghost slots to hide stack counts
    overlay = { state -> /* Optional overlay drawn above the item and count */ },
)
```

Slots inside `OreSlotGroup` merge into a cohesive grid, while standalone slots render as individual recessed wells; empty armor or template slots keep their vanilla empty-slot icons automatically.

`modifier` sizes the frame and hit area. `contentModifier` sizes the icon, which defaults to 16 dp in the standard theme even when you enlarge the slot. In a 26 dp slot, use `Modifier.size(20.dp)` for a 20 dp icon or fill the 24 dp well:

```kotlin
slots.Slot(slotId = outputIndex, modifier = Modifier.size(26.dp), contentModifier = Modifier.fillMaxSize())
```

### Stack counts

Use the default `Normal` for inventory stacks and choose `Compact` for a storage grid with longer labels.

```kotlin
slots.Slot(slotId = inventoryIndex)
slots.Slot(slotId = storageIndex, amountSize = OreSlotAmountSize.Compact)
```

In an 18 dp slot with a 16 dp well, `Normal` uses 9 sp and `Compact` uses 6 sp at the default font scale. Both scale with the well. Changing the count or icon size keeps the chosen font size. For adjacent slots with four-character labels such as `999K`, use `Compact` to avoid overlapping the previous slot, even in a 26 dp grid.

The default adapter hides single items and abbreviates counts from 1,000 with decimal suffixes `K M G T P E`. It truncates to one decimal below ten units and to whole units thereafter. For example, 1,299 displays as `1.2K`, 12,999 as `12K`, and 999,999 as `999K`. Drag previews use the same formatter and can show `1`.

Use `dev.compixel.slots.SlotAmountFormatter` to select full digits, provide a custom formatter, or format a `Long` for a virtual resource.

```kotlin
val plain = VanillaMenuSlotAdapter(menu, amountFormatter = SlotAmountFormatter.Plain)
val custom = VanillaMenuSlotAdapter(menu) { count -> if (count > 999) "999+" else count.toString() }
val label = SlotAmountFormatter.Default.format(1_299L) // "1.2K"
```

Pass the chosen adapter to `ComposeMenuSlots(menu, plain)` or `ComposeMenuSlots(menu, custom)`. Text supplied directly in `MenuSlotVisual.amount` or `OreSlot(amount = "1.2K")` is displayed verbatim at every width. Use an empty string to hide it.

`OreSlot(amount = "64")` draws the count above the clipped item. Its shadow can reach the bottom and right edges of the frame without changing the hit area. When supplying your own item snapshot, use a count of one to avoid drawing the count twice. For custom layouts, align `OreSlotAmount("1.2K", size = OreSlotAmountSize.Compact)` to the bottom end of the frame alongside the item, or draw your own label.

### Fully custom slot content

For non-standard sizes or custom frames (such as large output boxes or fluid slots), use the `content` overload — native clicks, drags and tooltips still work out of the box:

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

## 3. Modal overlays & screen lifecycle

- **Slot input under overlays** is automatic from 0.3.1. A dialog or a popup that consumes outside presses blocks the container, including clicks outside the window with a carried stack. Non-modal panels shield only the area they cover. Use `slots.Interaction(enabled = false)` for independent restrictions such as a locked menu. Closing a popup preserves that restriction.
- When the **mouse wheel** turns over an active slot, other container listeners receive the event if neither a native control nor Compose consumes it. If your custom slot handles scrolling, call `consume()` on the pointer changes.
- **Suspend while covered**: jumping to a recipe viewer or the color editor suspends the container screen instead of tearing it down, preserving text input, scroll position and active tabs when returning.
- **Lifecycle hooks**: `menuClosed()` runs once when the menu truly closes; `inventoryTick()` runs each tick before slot visuals refresh.

## 4. Slotless menu screens: `ComposeMenuScreen`

For server-backed menus with no item slots (such as machine configuration or permissions panels), subclass `ComposeMenuScreen<M>` to get inventory-key closing, server close handling and suspend-when-covered behavior automatically:

```kotlin
class TerminalConfigScreen(menu: TerminalConfigMenu, title: Component) :
    ComposeMenuScreen<TerminalConfigMenu>(menu, title) {

    @Composable
    override fun Content() {
        // Read synced state via gameState; send actions via menuSync().request(...) or gameThread.post
    }
}
```

## 5. Custom slot adapters & gestures

Pass a custom `ComposeMenuSlots(container, MySlotAdapter(container))` (typically extending `VanillaMenuSlotAdapter`) to `ComposeInventoryScreen` to customize per-slot visuals, tooltips and clicks:

| Method | Purpose |
| --- | --- |
| `visual(slot, previous)` | Returns `MenuSlotVisual(icon, amount, marked)`. Set `marked = true` for filter slots or supply a formatted count in `amount`. |
| `behavior(slot)` | Returns the `SlotBehavior` gesture policy for that slot |
| `canDragTo(slot)` | Controls whether drag-splitting can include that slot |
| `localAction(slot, action)` | Handles clicks intercepted as client-local intents by `SlotBehavior` |
| `execute(slotId, button, type)` | Defaults to vanilla container clicks; override only for custom virtual storage protocols |
| `tooltip(graphics, slot, x, y)` | Customizes the native tooltip rendered for that slot |

Use `SlotBehavior` to turn right-clicks or other gestures into local actions (without triggering drag-split):

```kotlin
private val filterSlotBehavior = SlotBehavior.standard()
    .replaceClick(1, SlotIntent.Local("edit_filter"))
```

Existing vanilla `AbstractContainerScreen` implementations can adopt `SlotBehavior` independently by extending `SlotBehaviorScreen<M>`.

## 6. Declarative shift-click routing: `SlotTransferRoutes`

Declare shift-click destinations by named slot groups instead of hand-writing error-prone index ranges:

```kotlin
class MachineMenu(containerId: Int, playerInv: Inventory) : AbstractContainerMenu(TYPE, containerId) {
    private val transferRoutes: SlotTransferRoutes

    init {
        // 0 = input, 1 = fuel, 2 = output, 3..29 = inventory, 30..38 = hotbar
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

`NativeSlotTransfers.quickMove` merges into matching stacks before filling empty slots and respects `mayPickup`, `mayPlace` and stack limits. Crafting and villager result slots (`ResultSlot` / `MerchantResultSlot`) require custom ingredient consumption and should be handled with standard vanilla logic.
