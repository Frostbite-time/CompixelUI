# 自定义浮层

[English](../en/overlays.md) · [全部指南](../README.md)

CompixelUI 不额外定义浮层接口，而是直接接管 Compose 标准的 **`Popup`** 与 **`Dialog`**。无论是否使用 `ui-ore`，只要把任意组件放进 `Popup` 或 `Dialog` 中，它就会自动渲染在屏幕的独立浮层层——绘制在主界面以及 JEI 等第三方界面上方。

普通主界面中的 `Box` 与 `Modifier.zIndex` 只影响主界面内部的叠放顺序，不会进入浮层层。

从 0.3.1 起，界面自动将指针事件交给命中的最上层，包括浮层内的空白区域。按下关闭拦截外部点击的弹窗后，即使在下层对话框的遮罩上松开，也不会再次关闭。被遮挡的槽位操作和原生提示会自动停用，配方查看器的物品排列保持不变。无需注册弹窗或手动切换槽位状态。可聚焦浮层也会在物品栏快捷键之前收到键盘输入。Escape 的回退规则见下文。

## `Popup` 与 `Dialog` 的选择

在面向开发者的公开 API 中，`Popup` 与 `Dialog` 是平级的两个入口，内部走同一套独立浮层管线：

| 接口 | 定位方式 | 模态与遮罩 | 适用场景 |
| --- | --- | --- | --- |
| `Popup` | 相对父组件 `alignment` + `offset`，或自定义 `PopupPositionProvider` | 无遮罩；可自由配置是否抢焦点、点击外部是否关闭 | 任意自定义浮层：悬停提示、下拉/右键菜单、气泡、非模态工具面板 |
| `Dialog` | 窗口居中 | 强制模态、自带压暗遮罩，阻断向下的点击与键盘输入 | 确认框、输入弹窗等需要阻断底层操作的对话框 |

## 通用浮层：`Popup`

把任意组件包进 `Popup` 即可将其渲染到浮层层。下面演示一个**非模态悬浮面板**：面板内的按钮可正常点击，点击外部时事件仍交给底层界面，面板不会关闭，也不抢占键盘焦点：

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

@Composable
fun FloatingPanel(onRefresh: () -> Unit) {
    Popup(
        alignment = Alignment.TopEnd,
        properties = PopupProperties(
            focusable = false,
            dismissOnClickOutside = false,
        ),
    ) {
        BasicText(
            "刷新",
            modifier = Modifier
                .background(Color(0xFF1E242E))
                .clickable(onClick = onRefresh)
                .padding(6.dp),
            style = TextStyle(color = Color.White),
        )
    }
}
```

在界面中直接用状态控制显隐即可：`if (showPanel) FloatingPanel(onRefresh)`。

常见变体只需调整 `Popup` 的参数：

- **菜单、气泡或带输入框的浮层**：传入 `onDismissRequest = { open = false }`，并设置 `focusable = true`、`dismissOnClickOutside = true`。点击外部会关闭，浮层内可接收键盘输入；Escape 则在浮层内部按下文绑定。
- **自定义位置**：需要跟随光标、锚定组件边缘或做防越界贴边时，改用接收 `PopupPositionProvider` 的 `Popup` 重载。
- **简短悬停提示**：只需鼠标悬停弹出提示时，也可直接使用 Compose 的 `TooltipArea`（它内部同样基于 `Popup`，同样渲染在浮层层）。

## 模态对话框：`Dialog`

需要居中显示、压暗下层界面并拦截底层输入时，使用 `Dialog`：

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

if (confirmOpen) {
    Dialog(
        onDismissRequest = { confirmOpen = false },
        properties = DialogProperties(
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        BasicText(
            "确认执行操作？",
            modifier = Modifier.background(Color(0xFF1E242E)).padding(12.dp),
            style = TextStyle(color = Color.White),
        )
    }
}
```

`Dialog` 关闭后，焦点会自动交还给下方界面。

## Escape 与键盘浮层

从 CompixelUI 0.3.0 起，Escape 只交给最上方键盘浮层自身的按键或 Back 处理器。普通提示不接管键盘。浮层没有消费时，按键交还宿主按原规则处理，在 Minecraft 中可能关闭整个界面。只有不存在键盘浮层时，主 Compose 内容的 Back 处理器才会收到 Escape。

Compose 1.13 把 `Popup` 和 `Dialog` 的默认 Back 动作注册在父层，因此在 CompixelUI 中，即使只开了一层也不能仅靠 `dismissOnBackPress` 关闭浮层或拦住 Escape。Ore 的菜单、气泡框、对话框已经绑定了各自的关闭动作。自定义 `Popup` 或 `Dialog` 时，请在其**内容内部**绑定，或使用 `Popup` 自身的 `onKeyEvent`：

```kotlin
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

// 写在 Popup 或 Dialog 的内容里：
NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) {
    if (allowEscapeDismiss) open = false
}
```

`allowEscapeDismiss = false` 时，此处理器仍会消费 Escape，所以不会关闭模态浮层或整个界面。如果需要让宿主照常处理 Escape，就不注册这个处理器。

## 注意事项

- **与进出场动画同步**：`ScreenTransition` 的过渡修饰符不会直接作用于独立浮层，需要随界面同步淡入淡出时读取 `LocalOverlayVisibility`，见[进出场动画](transitions.md#同步自定义弹出层)。
- **内置 Ore 组件**：使用 `ui-ore` 时，`OreTooltip`、`OreMenu`、`OrePopover`、`OreToggletip` 与 `OreDialog` 均已构建在这套浮层之上，见[Ore UI](ore-ui.md)。
- **HUD 层**：在 [HUD 层](hud.md)中，浮层内容会与 HUD 主体合并输出，且不接收输入。
