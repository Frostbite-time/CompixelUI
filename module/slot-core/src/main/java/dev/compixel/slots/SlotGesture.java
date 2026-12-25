package dev.compixel.slots;

import java.util.Objects;

/** A recognized gesture. Drag phases carry the pointer button, never platform wire bit masks. */
public record SlotGesture(Kind kind, int button) {
    public static final int PRIMARY = 0;
    public static final int SECONDARY = 1;
    public static final int CLONE_BUTTON = 2;
    public static final int HOTBAR_SLOTS = 9;
    public static final int OFFHAND_SLOT = 40;

    public enum Kind {
        CLICK,
        QUICK_MOVE,
        SWAP,
        CLONE,
        DROP,
        DRAG_START,
        DRAG_ADD,
        DRAG_END,
        COLLECT
    }

    public SlotGesture {
        Objects.requireNonNull(kind, "kind");
        if (!isValid(kind, button)) throw new IllegalArgumentException("Invalid button for " + kind + ": " + button);
    }

    /**
     * Whether {@code button} is a valid semantic button or slot index for {@code kind}.
     *
     * @param kind the gesture kind, or {@code null} (returns {@code false})
     */
    public static boolean isValid(Kind kind, int button) {
        if (kind == null) return false;
        return switch (kind) {
            case CLICK, QUICK_MOVE, DROP, COLLECT -> button == PRIMARY || button == SECONDARY;
            case SWAP -> button >= 0 && button < HOTBAR_SLOTS || button == OFFHAND_SLOT;
            case CLONE -> button == CLONE_BUTTON;
            case DRAG_START, DRAG_ADD, DRAG_END -> button >= PRIMARY && button <= CLONE_BUTTON;
        };
    }

    /**
     * Returns a semantic gesture when {@code (kind, button)} is valid, or {@code null} otherwise.
     *
     * @param kind the gesture kind, or {@code null}
     * @return the validated gesture, or {@code null} when {@code kind} is {@code null} or {@code button} is invalid
     */
    public static SlotGesture tryOf(Kind kind, int button) {
        return isValid(kind, button) ? new SlotGesture(kind, button) : null;
    }
}
