# HUD 层

[English](../en/hud.md) · [全部指南](../README.md)

`ComposeHudLayer` 在游戏画面上绘制 Compose 内容。它和原版 HUD 层一样通过加载器注册，与生命条、快捷栏等原版 HUD 自然叠放。

![游戏画面上的探索目标面板与坐标状态 HUD 层](../assets/hud-zh-CN.png)

## 注册 HUD 层

下面的示例统计玩家物品栏中的钻石并绘制任务进度条，通过 `gameState` 在游戏线程读取数据：

```kotlin
import androidx.compose.runtime.getValue
import dev.compixel.host.gameState

class QuestHud(private val diamond: ItemIcon) : ComposeHudLayer() {
    @Composable
    override fun Content() {
        val found by gameState { Minecraft.getInstance().player?.inventory?.countItem(Items.DIAMOND) ?: 0 }
        QuestPanel(diamond, found)
    }
}

fun registerQuestHud(modBus: IEventBus) {
    modBus.addListener { event: RegisterGuiLayersEvent ->
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            ResourceLocation.fromNamespaceAndPath("examplemod", "quest"),
            QuestHud(ItemIcon.snapshot(ItemStack(Items.DIAMOND))),
        )
    }
}

@Composable
fun QuestPanel(diamond: ItemIcon, found: Int) {
    OreSurface(Modifier.padding(8.dp).width(148.dp), style = OreSurfaceStyle.Shell) {
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MinecraftItemIcon(diamond, Modifier.size(14.dp))
                OreText("钻石", Modifier.weight(1f))
                OreText("$found / 16", style = OreTheme.typography.mono)
            }
            OreProgressBar(found / 16f, Modifier.fillMaxWidth())
        }
    }
}
```

在客户端模组构造函数中调用 `registerQuestHud(modBus)` 即可。

## 表现与生命周期

- HUD 层绘制在注册时指定的锚点位置，位于所有打开的界面之下。
- 玩家按 **F1** 隐藏 HUD 时，它会自动一同隐藏。
- HUD 层不接收输入：点击、按键和文字仍交给游戏，悬浮提示也不会弹出。需要交互的内容请放在 `ComposeScreen` 中。
- 进入世界后自动启动，离开世界时自动停止；调用 `close()` 可提前停止，下次启动时 `remember` 状态会重新初始化。
- `gameState` 会在首次组合时立即采样，之后按指定刻间隔更新（即使界面打开时也不中断），仅在值变化时重绘。

## 其他版本

| Minecraft | 注册事件 | 层类型 |
| --- | --- | --- |
| 1.20.1（Forge） | `RegisterGuiOverlaysEvent` | `IGuiOverlay`，使用字符串 ID 与 `VanillaGuiOverlay` 锚点 |
| 1.21.1 | `RegisterGuiLayersEvent` | `LayeredDraw.Layer`，使用 `ResourceLocation` |
| 26.1.2 / 26.2 / 26.3 | `RegisterGuiLayersEvent` | `GuiLayer`，使用 `Identifier` |
| 26.4 | `RegisterHudLayersEvent` | `HudLayer`，使用 `Identifier` / `VanillaHudLayers.HOTBAR` |

各版本的 `ComposeHudLayer` 构造与使用方式完全一致。

## 保持轻量

建议把同一个模组的全部 HUD 元素放在同一个 `ComposeHudLayer` 中，并避免无意义的常驻循环动画，以减少每帧合成开销。
