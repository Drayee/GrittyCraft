package com.grittycraft.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Timed crafting manager for the 1x1 player inventory crafting grid.
 * <p>
 * When the player places a craftable item in slot 1 (with a valid output in slot 0),
 * crafting progresses over {@value #DEFAULT_CRAFT_TICKS} ticks (2.0s).
 * Taking the result early is blocked; removing the item or closing/exiting the inventory
 * automatically cancels the craft and ensures the original input item is returned.
 */
public final class GrittyInventoryCraftingManager {
    public static final int DEFAULT_CRAFT_TICKS = 40; // 2.0s

    private static final Map<UUID, Job> ACTIVE_JOBS = new HashMap<>();

    private GrittyInventoryCraftingManager() {
    }

    public static void startOrUpdate(ServerPlayer player, ItemStack input, ItemStack result, int totalTicks) {
        if (input.isEmpty() || result.isEmpty()) {
            cancel(player, false);
            return;
        }
        UUID id = player.getUUID();
        Job cur = ACTIVE_JOBS.get(id);
        if (cur != null && ItemStack.isSameItemSameComponents(cur.input, input)
                && ItemStack.isSameItemSameComponents(cur.result, result)) {
            return;
        }
        ACTIVE_JOBS.put(id, new Job(input.copyWithCount(1), result.copy(), 0, Math.max(10, totalTicks)));
    }

    public static boolean isFinished(UUID playerId) {
        Job job = ACTIVE_JOBS.get(playerId);
        return job != null && job.progress >= job.totalTicks;
    }

    public static void tick(ServerPlayer player) {
        UUID id = player.getUUID();
        InventoryMenu menu = player.inventoryMenu;
        if (player.containerMenu != menu) {
            cancel(player, true);
            return;
        }
        ItemStack input = menu.slots.get(1).getItem();
        ItemStack output = menu.slots.get(0).getItem();

        Job job = ACTIVE_JOBS.get(id);
        if (input.isEmpty() || output.isEmpty()) {
            if (job != null) {
                cancel(player, false);
            }
            return;
        }

        if (job == null) {
            return;
        }
        if (!ItemStack.isSameItemSameComponents(job.input, input)
                || !ItemStack.isSameItemSameComponents(job.result, output)) {
            cancel(player, false);
            return;
        }

        if (job.progress < job.totalTicks) {
            job.progress++;
            if (job.progress >= job.totalTicks) {
                // Consume 1 input and give crafted result cleanly
                ItemStack res = job.result.copy();
                input.shrink(1);
                menu.slots.get(1).set(input);
                if (!player.getInventory().add(res)) {
                    player.drop(res, false);
                }
                player.level().playSound(null, player.blockPosition(),
                        SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.5F, 1.2F);
                ACTIVE_JOBS.remove(id);
                menu.broadcastChanges();
            }
        }
    }

    /** Cancels any active 1x1 inventory craft; if {@code refundFromMissing} is true and slot 1 is empty, refunds input. */
    public static void cancel(ServerPlayer player, boolean refundFromMissing) {
        Job removed = ACTIVE_JOBS.remove(player.getUUID());
        if (removed != null && refundFromMissing) {
            ItemStack curSlot = player.inventoryMenu.slots.get(1).getItem();
            if (curSlot.isEmpty()) {
                ItemStack refund = removed.input.copy();
                if (!player.getInventory().add(refund)) {
                    player.drop(refund, false);
                }
            }
        }
    }

    public static void onLogout(ServerPlayer player) {
        cancel(player, false);
    }

    private static final class Job {
        final ItemStack input;
        final ItemStack result;
        int progress;
        final int totalTicks;

        Job(ItemStack input, ItemStack result, int progress, int totalTicks) {
            this.input = input;
            this.result = result;
            this.progress = progress;
            this.totalTicks = totalTicks;
        }
    }
}
