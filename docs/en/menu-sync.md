# Menu synchronization

[简体中文](../zh-CN/menu-sync.md) · [All guides](../README.md)

Menu synchronization keeps server-side menu state mirrored on the client and delivers typed client action requests back to the server. Batching, chunking and acknowledgments are handled by CompixelUI; your server menu remains the authority on who can change what.

```mermaid
sequenceDiagram
    participant S as Server menu
    participant C as Client menu
    S->>C: Full snapshot when the menu opens
    loop While open
        S->>C: Changed values, batched
    end
    C->>S: Request, e.g. set.enabled = false
    S-->>C: Result: APPLIED / REJECTED ...
```

Both server and client must have CompixelUI installed, with `side = "BOTH"` in your mod dependency metadata. Menu synchronization contains zero UI code and runs safely on dedicated servers.

## Declare state & actions

Implement `SyncedMenu` on your menu, describe synced fields with `SyncSchema`, and register typed client requests with `MenuAction`:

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

- **Server**: call `captureMachine` whenever machine state changes; new values sync to every client viewing the menu.
- **Client**: call `requestEnabled` on the game thread (for example inside `gameThread.post { ... }` from a button callback); returning `true` means the request was queued.
- **Authorization**: action handlers run on the server — validate player permissions before mutating machine state.

Related types live in `dev.compixel.sync.state` (schemas and codecs), `dev.compixel.sync.action` (requests and results), `dev.compixel.sync.session` (status) and `dev.compixel.forge.sync` (menu binding).

## Values & codecs

Getters must return non-null, immutable values; replace fields rather than mutating objects in place.

| Codec | Use |
| --- | --- |
| `SyncCodecs.INT`, `LONG`, `BOOLEAN`, `UUID` | Primitives & UUID |
| `SyncCodecs.STRING` | Strings |
| `SyncCodecs.enumeration(MyEnum.class)` | Enums with up to 256 constants |
| `SyncCodec.of(id, writer, reader)` | Custom types |
| `MinecraftSyncCodecs.registry(id, streamCodec)` | Minecraft types such as `ItemStack` |

```java
private static final SyncCodec<ItemStack> ITEM =
    MinecraftSyncCodecs.registry("example:item/1", ItemStack.OPTIONAL_STREAM_CODEC);
```

On Forge 1.20.1, use `MinecraftSyncCodecs.buffer(id, codec)` with a `FriendlyByteBuf`-based codec instead. Bump the codec ID or schema version whenever the wire format changes.

## Collections & incremental maps

Use `keyedCollection` for small lists with unique keys. For large collections where only a few entries change at a time, pair `SyncMap` with `keyedMap` so only deltas are sent:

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

`SyncMap` does not guarantee iteration order — sort entries when displaying them. Use `current.forEachChange(previous, handler)` to inspect changes between snapshots. On the client, `sync.onUpdate(menu -> ...)` fires whenever a complete update is applied.

## Action results & rate limits

`request(action, value)` returns an `ActionSubmission`. When queueing fails, `failure()` reports why (`actual()` and `limit()` provide the sizes; requests are not retried automatically):

| Failure reason | Meaning |
| --- | --- |
| `BODY_BYTES`, `CODEC` | Payload exceeds the limit or failed encoding |
| `NOT_READY`, `CLOSED`, `TRANSPORT_UNAVAILABLE`, `UNKNOWN_ACTION` | Menu or connection cannot accept the request right now |

Action payloads default to an 8 KiB limit; for larger payloads, pass an explicit limit to `MenuAction.of(id, codec, maxBytes, handler)` and CompixelUI will split large payloads across packets automatically.

Register `onActionResult(listener)` before opening the menu to receive server `ActionStatus` replies: `APPLIED`, `REJECTED`, `INVALID`, or `THROTTLED` (more than 16 requests per tick from the same player). Updated state still arrives through the normal sync stream.

## Sync timing & progress

The server sends a full snapshot when the menu opens, followed by incremental updates. Large states (such as storage networks holding tens of thousands of item types) stream smoothly across ticks without starving other game traffic, and every update applies atomically so the UI never sees half-updated state.

Once the initial snapshot lands, `hasSnapshot()` becomes `true` (and stays `true` during subsequent updates); inspect `status()` and `statistics()` for live state and progress.
