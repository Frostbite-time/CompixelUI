package dev.compixel.forge.slots;

import dev.compixel.slots.SlotBehavior;
import dev.compixel.slots.SlotGesture;
import dev.compixel.slots.SlotIntent;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.world.inventory.ContainerInput;
import org.jetbrains.annotations.Nullable;

/** Public translation between platform-neutral gestures and the native menu input protocol. */
public final class NativeSlotClicks {
    private NativeSlotClicks() {}

    @FunctionalInterface
    public interface InventoryExecutor {
        void execute(int slotId, int button, ContainerInput type);
    }

    public record Click(int button, ContainerInput type) {}

    /**
     * Translates a native menu click into its semantic gesture, or null when the protocol pair has
     * no valid gesture (such as extra mouse buttons released while carrying an item, which vanilla
     * ignores).
     */
    @Nullable
    public static SlotGesture gesture(int button, @Nullable ContainerInput type) {
        if (type == null) return null;
        return switch (type) {
            case PICKUP -> SlotGesture.tryOf(SlotGesture.Kind.CLICK, button);
            case QUICK_MOVE -> SlotGesture.tryOf(SlotGesture.Kind.QUICK_MOVE, button);
            case SWAP -> SlotGesture.tryOf(SlotGesture.Kind.SWAP, button);
            // Key-bound clone may arrive with button 0; the semantic gesture is always clone.
            case CLONE -> new SlotGesture(SlotGesture.Kind.CLONE, SlotGesture.CLONE_BUTTON);
            case THROW -> SlotGesture.tryOf(SlotGesture.Kind.DROP, button);
            case PICKUP_ALL -> SlotGesture.tryOf(SlotGesture.Kind.COLLECT, button);
            case QUICK_CRAFT -> {
                var phase = switch (button & 3) {
                    case 0 -> SlotGesture.Kind.DRAG_START;
                    case 1 -> SlotGesture.Kind.DRAG_ADD;
                    case 2 -> SlotGesture.Kind.DRAG_END;
                    default -> null;
                };
                yield SlotGesture.tryOf(phase, button >> 2);
            }
        };
    }

    public static Click click(SlotGesture gesture) {
        Objects.requireNonNull(gesture);
        return switch (gesture.kind()) {
            case CLICK -> new Click(gesture.button(), ContainerInput.PICKUP);
            case QUICK_MOVE -> new Click(gesture.button(), ContainerInput.QUICK_MOVE);
            case SWAP -> new Click(gesture.button(), ContainerInput.SWAP);
            case CLONE -> new Click(SlotGesture.CLONE_BUTTON, ContainerInput.CLONE);
            case DROP -> new Click(gesture.button(), ContainerInput.THROW);
            case COLLECT -> new Click(gesture.button(), ContainerInput.PICKUP_ALL);
            case DRAG_START -> new Click(gesture.button() << 2, ContainerInput.QUICK_CRAFT);
            case DRAG_ADD -> new Click((gesture.button() << 2) | 1, ContainerInput.QUICK_CRAFT);
            case DRAG_END -> new Click((gesture.button() << 2) | 2, ContainerInput.QUICK_CRAFT);
        };
    }

    /**
     * Call on the game thread. InventoryExecutor owns prediction/networking; Local is never sent.
     * Pass the stable menu slot ID (including the outside sentinel), not a sorted/display index.
     * Native clicks that do not map to a valid gesture are silently ignored, matching vanilla.
     */
    public static void dispatch(
            int slotId,
            int button,
            @Nullable ContainerInput type,
            SlotBehavior behavior,
            InventoryExecutor inventory,
            Consumer<SlotIntent.Local> local) {
        SlotGesture gesture = gesture(button, type);
        if (gesture == null) return;
        SlotIntent intent = behavior.resolve(gesture);
        if (intent instanceof SlotIntent.Inventory operation) {
            var click = click(operation.gesture());
            inventory.execute(slotId, click.button(), click.type());
        } else if (intent instanceof SlotIntent.Local action) {
            local.accept(action);
        }
    }
}
