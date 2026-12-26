package com.grittycraft.station;

import com.grittycraft.registry.GrittyMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Dynamic 27-slot (small chest) or 54-slot (large chest) storage menu for tables.
 * <ul>
 *   <li>Wooden table (top clear): 27 tabletop slots</li>
 *   <li>Work table (top blocked): 27 bottom drawer slots</li>
 *   <li>Work table (top clear): 54 slots (27 drawer + 27 tabletop)</li>
 * </ul>
 */
public class TableStorageMenu extends AbstractContainerMenu {
    private final TableStorageBlockEntity blockEntity;
    private final int storageSlotCount;
    private final int rows;

    public TableStorageMenu(int containerId, Inventory playerInv, BlockPos pos) {
        this(containerId, playerInv, findBE(playerInv, pos));
    }

    public TableStorageMenu(int containerId, Inventory playerInv, TableStorageBlockEntity be) {
        super(GrittyMenus.TABLE_STORAGE.get(), containerId);
        this.blockEntity = be;
        int active = be.getActiveSlotCount();
        this.storageSlotCount = active >= TableStorageBlockEntity.MAX_SLOTS
                ? TableStorageBlockEntity.MAX_SLOTS
                : TableStorageBlockEntity.DRAWER_SLOTS;
        this.rows = this.storageSlotCount / 9;

        // Storage grid (3x9 or 6x9) at (8, 18)
        for (int row = 0; row < this.rows; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new SlotItemHandler(be.getItems(), col + row * 9, 8 + col * 18, 18 + row * 18));
            }
        }
        int invY = 18 + this.rows * 18 + 12;
        // Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
            }
        }
        // Hotbar (1x9)
        int hotbarY = invY + 58;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, hotbarY));
        }
    }

    public int getRows() {
        return this.rows;
    }

    public int getStorageSlotCount() {
        return this.storageSlotCount;
    }

    private static TableStorageBlockEntity findBE(Inventory playerInv, BlockPos pos) {
        if (playerInv.player.level().getBlockEntity(pos) instanceof TableStorageBlockEntity be) {
            return be;
        }
        return new TableStorageBlockEntity(pos, playerInv.player.level().getBlockState(pos));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < this.storageSlotCount) {
            if (!this.moveItemStackTo(stack, this.storageSlotCount, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, this.storageSlotCount, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.blockEntity.getLevel() == null || !this.blockEntity.canOpenGui()) {
            return false;
        }
        BlockPos pos = this.blockEntity.getBlockPos();
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0D;
    }
}
