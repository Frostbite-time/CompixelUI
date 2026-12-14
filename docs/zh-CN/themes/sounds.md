# 音效方案

[English](../../en/themes/sounds.md) · [全部指南](../../README.md) · [配色](colors.md)

CompixelUI 的 UI 音效系统与配色系统结构对称：内置控件通过语义音效角色发声，支持资源包零代码替换、直链 `.ogg` / `.wav` 音频文件、局部子树覆写以及单控件自定义或静音。

## `OreSounds` 音效角色与内置方案

`OreSounds` 定义了 1 个基础角色和 7 个派生角色，默认全部继承原版按钮点击声（`minecraft:ui.button.click`，`volume = 0.25`，`pitch = 1.0`）：

| 角色键 | 所属分组 | 类型 | 对应控件 |
| --- | --- | --- | --- |
| `click` | `general` | 基础角色 | 通用基准点击声；修改它会自动级联到所有未单独覆写的派生角色 |
| `button` | `actions` | 派生自 `click` | `OreButton`、`OreIconButton`、`OreMenuButton` / `OreSplitButton` 按钮主体、`OreLink`、`OreToggletip`、`OreCodeSnippet` 复制按钮 |
| `toggle` | `selection` | 派生自 `click` | `OreCheckbox`、`OreSwitch`、`OreRadioButton`、`OreSegmentedButton`、`OreChip` |
| `tab` | `navigation` | 派生自 `click` | `OreTab`、`OreNavigationRailItem`、`OreBreadcrumb`、表格表头排序、分页切换 |
| `item` | `navigation` | 派生自 `click` | `OreListItem`、`OreTreeView`、`OreCard`、数据表格行点击 |
| `menu` | `overlay` | 派生自 `click` | `OreMenu`、`OreMenuItem`、`OreSelect`、`OreMenuButton` |
| `section` | `layout` | 派生自 `click` | `OreSection` 折叠面板 |
| `step` | `input` | 派生自 `click` | 离散 `OreSlider`、`OreIntField` / `OreLongField` / `OreDoubleField` 步进按钮 |

`OreSounds` 内置两套方案：

- **`default`**：全部角色使用原版 `minecraft:ui.button.click`。
- **`silent`**：将 `click` 设为 `SoundSpec.None`，从而使所有派生角色静音。

## 资源包定制音效

资源包或整合包可以在不写代码的情况下替换界面音效，按 `F3+T` 重载资源包即刻生效。

### 目录结构

```text
assets/<namespace>/compixel/
├── sounds.json                 # 可选：指定默认音效方案与顺序
└── sounds/
    ├── default.json            # 覆盖默认方案
    └── mechanical.json         # 新增自定义音效方案
```

默认 `OreDesign()` 读取 `compixel` 命名空间；若模组使用 `OreDesign("examplemod")`，则读取 `assets/examplemod/compixel/sounds/`。

### 音效方案文件（`sounds/<方案名>.json`）

```json
{
  "format": 1,
  "name": "机械键盘",
  "extends": "default",
  "sounds": {
    "click": "minecraft:block.lever.click",
    "button": {
      "id": "examplemod:sounds/ui/keycap.ogg",
      "volume": 0.4,
      "pitch": 1.05
    },
    "toggle": {
      "id": "examplemod:audio/switch.wav",
      "volume": 0.35,
      "pitch": 1.0
    },
    "item": null
  }
}
```

每个角色的取值支持三种写法：

1. **字符串**：声音事件 ID 或音频资源路径（`volume` 默认 `0.25`，`pitch` 默认 `1.0`）。
2. **对象**：`{ "id": "...", "volume": 0.25, "pitch": 1.0 }`（音量范围 `0.0..1.0`，音高范围 `0.5..2.0`）。
3. **静音**：写 `null`、`""` 或 `"none"`。

索引文件 `assets/<namespace>/compixel/sounds.json` 用于切换默认方案：

```json
{
  "format": 1,
  "default": "mechanical",
  "order": ["mechanical", "default", "silent"]
}
```

### 支持的三类音源

所有 UI 音效均遵循玩家的游戏主音量设置，支持三种写法：

| 写法示例 | 类型 | 说明 |
| --- | --- | --- |
| `"minecraft:ui.button.click"` 或 `"examplemod:ui.confirm"` | 原版声音事件 ID | 完整继承原版 `sounds.json` 的随机变体与音高设置 |
| `"examplemod:sounds/ui/click.ogg"` | 资源包直链 `.ogg`（位于 `sounds/` 下） | 低延迟静态缓存，适合高频点击 |
| `"examplemod:audio/click.ogg"` 或 `"examplemod:audio/click.wav"` | 资源包直链 `.ogg` / `.wav` | 无需额外写 `sounds.json`，直接放音频文件即可使用 |

若目标音频缺失或无法解码，会在日志中警告一次并静默跳过，不会影响交互；重载资源包后会重新检测。

## 代码中覆写与主动播放

### 1. 局部子树覆写

使用 `OreTheme.sounds.with(...)` 可在继承当前资源包方案的基础上覆写部分角色（覆写基础角色 `OreSounds.click` 会自动级联到未单独覆写的派生角色）：

```kotlin
val customSounds = OreTheme.sounds.with(
    OreSounds.button to SoundSpec("minecraft:ui.button.click", volume = 0.3f, pitch = 1.2f),
    OreSounds.toggle to SoundSpec("minecraft:block.note_block.hat", volume = 0.2f, pitch = 1.4f),
)

OreTheme(sounds = customSounds) {
    // 子树内的控件自动使用新音效
}
```

也可以直接套用内置静音方案：`OreTheme(sounds = OreSounds.scheme("silent")) { ... }`。

### 2. 单个控件覆写或静音

所有可交互的 `ui-ore` 控件及 `OreMenuItem` 均提供 `sound: SoundSpec` 参数：

```kotlin
OreButton("铸造完成", onClick = {}, sound = SoundSpec("minecraft:block.anvil.use", volume = 0.25f, pitch = 1.1f))
OreButton("静默操作", onClick = {}, sound = SoundSpec.None)
```

### 3. 在自定义组件中主动播放

通过 `LocalSoundPlayer.current` 播放主题角色或指定音效：

```kotlin
val soundPlayer = LocalSoundPlayer.current
val sounds = OreTheme.sounds

Box(Modifier.clickable { soundPlayer.play(sounds, OreSounds.item) })
```

同一次点击中重复触发的相同音效会自动去重，避免嵌套可点击区域叠加出刺耳重音。

### 4. 自定义 `SoundSchema`

构建自定义 `UiDesign` 时，可仿照 `ColorSchema` 声明独立的 `SoundSchema` 与 `SoundSchemeOwner`，并在 `UiDesign.soundOwner` 中返回：

```kotlin
object TerminalSounds : SoundSchema("terminal") {
    val click = sound("click", "general", SoundSpec.DefaultClick)
    val confirm = derived("confirm", "actions", click) { it[click].copy(pitch = 1.15f) }
    val alert = sound("alert", "status", SoundSpec("minecraft:block.note_block.pling", volume = 0.3f, pitch = 0.8f))
}
```

随后在 `UiDesign.Decorate` 中调用 `soundOwner.sounds()` 读取解析结果，即可自动获得资源包覆写与 `F3+T` 热重载能力。
