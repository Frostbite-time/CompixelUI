# 进出场动画

[English](../en/transitions.md) · [全部指南](../README.md)

`ScreenTransition` 在界面打开时播放入场动画，关闭时播放退场动画。它在 `ComposeScreen`、`ComposeMenuScreen` 和 `ComposeInventoryScreen` 中的用法完全一致。

## 为界面添加动画

将内容包在 `ScreenTransition` 中，传入 Compose 的入场和退场过渡：

```kotlin
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import dev.compixel.host.ScreenTransition

@Composable
override fun Content() {
    ScreenTransition(
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + slideOutVertically { it / 8 },
    ) {
        OreScreen("计数器", maxWidth = 176.dp, maxHeight = 88.dp) {
            OreText("已点击 $clicks 次")
            OreButton("点我", onClick = { gameThread.post { count++ } })
        }
    }
}
```

过渡可以用 `+` 组合，入场和退场可以不同，默认都是淡入淡出。入场播放期间界面从第一帧起就响应输入。

## 为局部内容单独设置动画

在 `ScreenTransition` 内，用 `Modifier.animateEnterExit` 为子元素叠加独立过渡，也可用作用域内的 `transition` 驱动自定义效果。例如背景淡入淡出、主面板从下方滑入滑出：

```kotlin
ScreenTransition(enter = fadeIn(), exit = fadeOut()) {
    Box(Modifier.fillMaxSize().background(Color(0x80000000)), contentAlignment = Alignment.Center) {
        OreSurface(
            Modifier.animateEnterExit(
                enter = slideInVertically { it / 2 },
                exit = slideOutVertically { it / 2 },
            )
        ) {
            OreText("你好")
        }
    }
}
```

## 关闭与覆盖时的行为

无论是按下 Esc、调用 `requestClose()`，还是服务端关闭菜单，玩家都会立刻重新获得控制权（下一个界面立即打开，或游戏立即恢复操作），同时旧界面在背景中播完退场动画：

- 退场动画绘制在游戏画面之上、随后打开的新界面之下，且不再接收输入。
- 退场动画位于 HUD 层 `CompixelGuiLayers.SCREEN_EXITS`；如需让自定义 HUD 位于退场界面下方，注册在该层之下即可。
- 退场期间界面保持关闭前最后显示的状态和物品，`gameThread.post` 返回 `false`。
- 打开中的 `OreDialog` 会连同遮罩一起淡出；`OreMenu` 与 `OreTooltip` 会立即收起。
- 未使用 `ScreenTransition` 的界面，或未进入世界时（如标题界面）会立即关闭。
- 在 [HUD 层](hud.md)中，`ScreenTransition` 仅播放入场动画，停止时立即消失。
- 当配方查看器等界面在菜单保持打开时覆盖容器界面，容器会保留状态并在返回时直接恢复，不重新播放入场动画；若覆盖期间菜单关闭，则不播放退场动画并直接调用 `menuClosed()`。

## 同步自定义弹出层

`Popup` 与 `Dialog` 位于独立[浮层层](overlays.md)，过渡修饰符不会直接作用于它们。在 `ScreenTransition` 内读取 `LocalOverlayVisibility`，即可让弹出层随界面一起淡入淡出：

```kotlin
import androidx.compose.ui.graphics.graphicsLayer
import dev.compixel.ui.LocalOverlayVisibility

Popup(onDismissRequest = { menuOpen = false }) {
    val visibility = LocalOverlayVisibility.current?.animate()
    MyMenu(Modifier.graphicsLayer { alpha = visibility?.value ?: 1f })
}
```

使用自定义 `Dialog` 时，同时将遮罩透明度乘以该值即可。

## 在较长入场期间忽略点击

若希望等待较长的入场动画结束后再响应按钮，可检查作用域内的 `transition` 状态：

```kotlin
ScreenTransition(enter = fadeIn(tween(800))) {
    val entered = transition.currentState == EnterExitState.Visible
    OreButton("开始", onClick = { if (entered) gameThread.post { start() } })
}
```
