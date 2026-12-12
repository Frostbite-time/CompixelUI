# 常见问题

[English](../en/faq.md) · [全部指南](../README.md) · [兼容性](compatibility.md)

以下示例只展示相关字段。修改前请退出游戏，保留原有的其他配置，保存后重新启动游戏。

## 关闭界面时，退场动画闪烁怎么办？

如果安装了 **Gnetum**，以 3.3.7 为例，打开 `config/gnetum.json`，在 `mapVanillaElements` 中找到 `compixel:screen_exits`，将 `enabled` 下的 `value` 改为 `"OFF"`。已有的 `pass` 值保持不变。如果没有 `compixel:screen_exits`，按下例添加。

```json
{
  "mapVanillaElements": {
    "compixel:screen_exits": {
      "pass": 3,
      "enabled": { "value": "OFF" }
    }
  }
}
```

## 搜索框能输入英文，但切换到中文没有反应怎么办？

如果安装了 **IMBlocker**，可以将界面加入屏幕白名单。以下以 Minecraft 1.20.1 Forge 上的 IMBlocker 5.6.3 为例，需要安装 Cloth Config。

将所有 CompixelUI 界面加入白名单，打开 `config/imblocker.json`，将以下两个类名追加到 `basicSettings` 下的 `screenWhitelist` 数组中，保留原有条目。

```json
{
  "basicSettings": {
    "screenWhitelist": [
      "dev.compixel.forge.ComposeScreen",
      "dev.compixel.forge.ComposeInventoryScreen"
    ]
  }
}
```
