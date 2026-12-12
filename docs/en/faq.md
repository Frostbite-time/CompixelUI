# Frequently asked questions

[简体中文](../zh-CN/faq.md) · [All guides](../README.md) · [Compatibility](compatibility.md)

The examples show only the relevant fields. Exit the game before editing, keep the other settings intact, then save and restart the game.

## How do I stop the exit animation from flickering when I close a screen?

If you use **Gnetum**, open `config/gnetum.json`. In version 3.3.7, find `compixel:screen_exits` under `mapVanillaElements` and set `value` inside `enabled` to `"OFF"`. Keep the existing `pass` value. If the entry is missing, add it as shown below.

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

## What if I can type English in a search box but can't switch to Chinese?

If you use **IMBlocker**, add the screen to its whitelist. This example uses IMBlocker 5.6.3 on Minecraft 1.20.1 with Forge and requires Cloth Config.

To whitelist all CompixelUI screens, open `config/imblocker.json` and append the following two class names to the `screenWhitelist` array under `basicSettings`. Keep any existing entries.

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
