package com.grittycraft.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Turns the vanilla 2x2 player inventory crafting grid into a 1x1 grid: only the first craft
 * slot stays usable (moved to the centre of the old 2x2 area), the other three slots are
 * replaced with invisible disabled slots.
 */
public final class GrittyInventoryPatcher {
    /** 1x1 craft slot position inside the inventory GUI (item area top-left). */
    public static final int CRAFT_SLOT_X = 107;
    public static final int CRAFT_SLOT_Y = 27;
    /** Area of the vanilla 2x2 grid background that the custom screen paints over. */
    public static final int GRID_LEFT = 96;
    public static final int GRID_TOP = 16;
    public static final int GRID_RIGHT = 134;
    public static final int GRID_BOTTOM = 55;

    private GrittyInventoryPatcher() {
    }

    public static void patch(InventoryMenu menu) {
        if (menu == null || menu.slots.size() < 5) {
            return;
        }
        Slot keep = menu.slots.get(1);
        Slot removed2 = menu.slots.get(2);
        Slot removed3 = menu.slots.get(3);
        Slot removed4 = menu.slots.get(4);
        if (keep.x == CRAFT_SLOT_X && keep.y == CRAFT_SLOT_Y
                && removed2 instanceof DisabledSlot && removed3 instanceof DisabledSlot
                && removed4 instanceof DisabledSlot) {
            return;
        }
        menu.slots.set(1, new Slot(keep.container, keep.index, CRAFT_SLOT_X, CRAFT_SLOT_Y));
        menu.slots.set(2, new DisabledSlot(removed2));
        menu.slots.set(3, new DisabledSlot(removed3));
        menu.slots.set(4, new DisabledSlot(removed4));
    }

    private static final class DisabledSlot extends Slot {
        DisabledSlot(Slot original) {
            super(original.container, original.index, original.x, original.y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean isActive() {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return 0;
        }
    }
}
