# 菜单同步

[English](../en/menu-sync.md) · [全部指南](../README.md)

菜单同步将服务端菜单的状态保持同步到客户端，并把客户端的类型化操作请求发回服务端。分批、分片和结果回执由 CompixelUI 自动处理；谁能修改什么，始终由你的服务端菜单决定。

```mermaid
sequenceDiagram
    participant S as 服务端菜单
    participant C as 客户端菜单
    S->>C: 菜单打开时发送完整快照
    loop 菜单打开期间
        S->>C: 变化的值，分批发送
    end
    C->>S: 请求，例如 set.enabled = false
    S-->>C: 结果：APPLIED / REJECTED ...
```

服务端和客户端都需要安装 CompixelUI，模组依赖请声明 `side = "BOTH"`。菜单同步不含任何界面代码，可在专用服务器上安全运行。

## 声明状态与操作

让菜单实现 `SyncedMenu`，用 `SyncSchema` 声明需要同步的字段，并用 `MenuAction` 声明客户端请求：

```java
abstract class PowerMenu extends AbstractContainerMenu implements SyncedMenu {
    private long energy;
    private boolean enabled;

    private static final SyncSchema<PowerMenu> SCHEMA =
        SyncSchema.<PowerMenu>builder("example:power", 1)
            .field("energy", SyncCodecs.LONG, m -> m.energy, (m, v) -> m.energy = v)
            .field("enabled", SyncCodecs.BOOLEAN, m -> m.enabled, (m, v) -> m.enabled = v)
            .build();

    private static final MenuAction<PowerMenu, Boolean> SET_ENABLED = MenuAction.of(
        "set.enabled", SyncCodecs.BOOLEAN,
        (menu, player, value) -> menu.mayConfigure(player) && menu.applyEnabled(value));

    private final MenuSync<PowerMenu> sync = MenuSync.bind(this, SCHEMA).action(SET_ENABLED);

    protected PowerMenu(MenuType<?> type, int id) { super(type, id); }
    @Override public MenuSync<?> menuSync() { return sync; }

    public void captureMachine(long energy, boolean enabled) {
        this.energy = energy;
        this.enabled = enabled;
    }

    public boolean requestEnabled(boolean value) { return sync.request(SET_ENABLED, value).queued(); }

    protected abstract boolean mayConfigure(ServerPlayer player);
    protected abstract boolean applyEnabled(boolean value);
}
```

- **服务端**：机器状态变化时调用 `captureMachine`，新值会自动同步到正在查看该菜单的客户端。
- **客户端**：在游戏线程调用 `requestEnabled`（例如界面按钮回调的 `gameThread.post { ... }` 中）；返回 `true` 仅表示请求已排队。
- **权限校验**：动作处理器运行在服务端，请先校验玩家权限再修改机器状态。

相关类型位于 `dev.compixel.sync.state`（结构与编解码器）、`dev.compixel.sync.action`（请求与结果）、`dev.compixel.sync.session`（状态）与 `dev.compixel.forge.sync`（菜单绑定）。

## 取值与编解码器

getter 必须返回不可变且非空的值；修改字段时请整体替换，不要原地修改对象。

| 编解码器 | 用途 |
| --- | --- |
| `SyncCodecs.INT`、`LONG`、`BOOLEAN`、`UUID` | 基本类型 |
| `SyncCodecs.STRING` | 字符串 |
| `SyncCodecs.enumeration(MyEnum.class)` | 最多 256 个常量的枚举 |
| `SyncCodec.of(id, writer, reader)` | 自定义类型 |
| `MinecraftSyncCodecs.registry(id, streamCodec)` | `ItemStack` 等 Minecraft 原生类型 |

```java
private static final SyncCodec<ItemStack> ITEM =
    MinecraftSyncCodecs.registry("example:item/1", ItemStack.OPTIONAL_STREAM_CODEC);
```

Forge 1.20.1 改用 `MinecraftSyncCodecs.buffer(id, codec)`（基于 `FriendlyByteBuf`）。调整编码格式时，请同步更新编解码器 ID 或结构版本号。

## 集合与增量映射

`keyedCollection` 适用于带唯一键的普通列表；条目多、变动少的集合请用 `SyncMap` 配合 `keyedMap`，仅同步发生变化的条目：

```java
final class CatalogState {
    record Entry(int id, String name) {}
    private SyncMap<Integer, Entry> entries = SyncMap.empty();

    private static final SyncCodec<Entry> ENTRY = SyncCodec.of("example:entry/1",
        (out, entry) -> { out.writeInt(entry.id()); SyncCodecs.STRING.write(out, entry.name()); },
        in -> new Entry(in.readInt(), SyncCodecs.STRING.read(in)));

    static final SyncSchema<CatalogState> SCHEMA = SyncSchema.<CatalogState>builder("example:catalog", 1)
        .keyedMap("entries", SyncCodecs.INT, ENTRY, Entry::id, m -> m.entries, (m, v) -> m.entries = v)
        .build();

    void upsert(int id, String name) { entries = entries.with(id, new Entry(id, name)); }
    void remove(int id) { entries = entries.without(id); }
}
```

`SyncMap` 不保证遍历顺序，请在界面展示时按需排序；`current.forEachChange(previous, handler)` 可遍历两次快照间的差异。客户端每次完整更新落盘后会触发 `sync.onUpdate(menu -> ...)`。

## 请求结果与限流

`request(action, value)` 返回 `ActionSubmission`，未成功排队时 `failure()` 会给出原因（`actual()` 与 `limit()` 提供对应大小，请求不会自动重试）：

| 失败原因 | 含义 |
| --- | --- |
| `BODY_BYTES`、`CODEC` | 载荷超过上限或编码无效 |
| `NOT_READY`、`CLOSED`、`TRANSPORT_UNAVAILABLE`、`UNKNOWN_ACTION` | 菜单或连接当前不可接收请求 |

动作载荷默认上限为 8 KiB；如需更大载荷，通过 `MenuAction.of(id, codec, maxBytes, handler)` 显式声明，较大载荷会自动分片发送。

在菜单打开前注册 `onActionResult(listener)` 可接收服务端回执 `ActionStatus`：`APPLIED`、`REJECTED`、`INVALID` 或 `THROTTLED`（同一玩家每刻超过 16 次请求会触发限流）。状态更新仍通过正常同步流送达。

## 同步时机与进度

菜单打开时服务端会先发送完整快照，随后持续发送变更值。大体积状态（例如含数万种物品的仓储）会在若干刻内平滑分批传输，不阻塞游戏正常流量，且每次更新整体生效，客户端绝不会看到只更新一半的中间态。

首份完整快照到达后 `hasSnapshot()` 变为 `true`（并在后续增量同步期间保持为 `true`）；可通过 `status()` 与 `statistics()` 查询当前同步状态与进度。
