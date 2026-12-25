package dev.compixel.forge.slots;

import static org.junit.jupiter.api.Assertions.*;

import dev.compixel.slots.SlotBehavior;
import dev.compixel.slots.SlotGesture;
import dev.compixel.slots.SlotIntent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.inventory.ContainerInput;
import org.junit.jupiter.api.Test;

class NativeSlotClicksTest {
    @Test
    void gestureAndDispatchSilentlyIgnoreUnrecognizedNativeButtonCombinations() {
        var executed = new ArrayList<String>();
        var locals = new ArrayList<String>();
        NativeSlotClicks.InventoryExecutor inventory = (slot, btn, type) -> executed.add(slot + ":" + btn + ":" + type);

        for (int button : new int[] {-1, 2, 3, 4, 5, 40}) {
            assertNull(NativeSlotClicks.gesture(button, ContainerInput.PICKUP));
            assertNull(NativeSlotClicks.gesture(button, ContainerInput.QUICK_MOVE));
            assertNull(NativeSlotClicks.gesture(button, ContainerInput.THROW));
            assertNull(NativeSlotClicks.gesture(button, ContainerInput.PICKUP_ALL));
            NativeSlotClicks.dispatch(
                    0, button, ContainerInput.PICKUP, SlotBehavior.standard(), inventory, a -> locals.add(a.action()));
            NativeSlotClicks.dispatch(
                    0,
                    button,
                    ContainerInput.QUICK_MOVE,
                    SlotBehavior.standard(),
                    inventory,
                    a -> locals.add(a.action()));
            NativeSlotClicks.dispatch(
                    0, button, ContainerInput.THROW, SlotBehavior.standard(), inventory, a -> locals.add(a.action()));
            NativeSlotClicks.dispatch(
                    0,
                    button,
                    ContainerInput.PICKUP_ALL,
                    SlotBehavior.standard(),
                    inventory,
                    a -> locals.add(a.action()));
        }
        for (int button : new int[] {-1, 9, 39, 41}) {
            assertNull(NativeSlotClicks.gesture(button, ContainerInput.SWAP));
            NativeSlotClicks.dispatch(
                    0, button, ContainerInput.SWAP, SlotBehavior.standard(), inventory, a -> locals.add(a.action()));
        }
        for (int mask : new int[] {Integer.MIN_VALUE, -4, -1, 3, 7, 11, 12, Integer.MAX_VALUE}) {
            assertNull(NativeSlotClicks.gesture(mask, ContainerInput.QUICK_CRAFT));
            NativeSlotClicks.dispatch(
                    0,
                    mask,
                    ContainerInput.QUICK_CRAFT,
                    SlotBehavior.standard(),
                    inventory,
                    a -> locals.add(a.action()));
        }
        assertNull(NativeSlotClicks.gesture(0, null));
        NativeSlotClicks.dispatch(0, 0, null, SlotBehavior.standard(), inventory, a -> locals.add(a.action()));

        assertTrue(executed.isEmpty());
        assertTrue(locals.isEmpty());
    }

    @Test
    void dispatchTranslatesValidGesturesAndHonorsBehaviorOverrides() {
        var executed = new ArrayList<String>();
        var locals = new ArrayList<String>();
        var behavior = SlotBehavior.standard().replaceClick(1, new SlotIntent.Local("menu"));
        NativeSlotClicks.InventoryExecutor inventory = (slot, btn, type) -> executed.add(slot + ":" + btn + ":" + type);

        NativeSlotClicks.dispatch(3, 0, ContainerInput.PICKUP, behavior, inventory, a -> locals.add(a.action()));
        NativeSlotClicks.dispatch(3, 1, ContainerInput.PICKUP, behavior, inventory, a -> locals.add(a.action()));
        NativeSlotClicks.dispatch(3, 0, ContainerInput.CLONE, behavior, inventory, a -> locals.add(a.action()));
        NativeSlotClicks.dispatch(3, 40, ContainerInput.SWAP, behavior, inventory, a -> locals.add(a.action()));
        NativeSlotClicks.dispatch(3, 5, ContainerInput.QUICK_CRAFT, behavior, inventory, a -> locals.add(a.action()));
        NativeSlotClicks.dispatch(3, 1, ContainerInput.QUICK_CRAFT, behavior, inventory, a -> locals.add(a.action()));

        assertEquals(List.of("3:0:PICKUP", "3:2:CLONE", "3:40:SWAP", "3:1:QUICK_CRAFT"), executed);
        assertEquals(List.of("menu"), locals);
        assertEquals(
                new SlotGesture(SlotGesture.Kind.DRAG_ADD, 1), NativeSlotClicks.gesture(5, ContainerInput.QUICK_CRAFT));
    }
}
