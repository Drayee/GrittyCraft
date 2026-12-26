package com.grittycraft.station;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Storage block entity for wooden tables (27 tabletop slots) and work tables
 * (54 slots total: 27 bottom drawer slots {@code 0..26} + 27 tabletop slots {@code 27..53}).
 *
 * <p>When a solid/non-replaceable block sits directly on top:
 * <ul>
 *   <li>Wooden tables become blocked (0 slots, cannot open GUI).</li>
 *   <li>Work tables close their tabletop (dropping slots {@code 27..53}) while keeping
 *       the 27-slot bottom drawer accessible (like a small chest).</li>
 * </ul>
 */
public class TableStorageBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DRAWER_SLOTS = 27;
    public static final int TABLETOP_SLOTS = 27;
    public static final int MAX_SLOTS = DRAWER_SLOTS + TABLETOP_SLOTS;

    private final ItemStackHandler items = new ItemStackHandler(MAX_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            TableStorageBlockEntity.this.setChanged();
            TableStorageBlockEntity.this.syncVisualState();
        }
    };

    public TableStorageBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.TABLE_STORAGE.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return this.items;
    }

    public boolean isWorkTable() {
        return this.getBlockState().getBlock() instanceof FurnitureCatalog.WorkTableBlock;
    }

    public static boolean isTopBlockedState(BlockState above) {
        return !above.isAir() && !above.canBeReplaced();
    }

    public boolean isTopBlocked() {
        return this.level != null && isTopBlockedState(this.level.getBlockState(this.worldPosition.above()));
    }

    public boolean canOpenGui() {
        return this.getActiveSlotCount() > 0;
    }

    /**
     * Number of currently accessible slots:
     * <ul>
     *   <li>Work table (top clear): 54 (drawer 0..26 + tabletop 27..53)</li>
     *   <li>Work table (top blocked): 27 (drawer 0..26 only)</li>
     *   <li>Wooden table (top clear): 27 (tabletop 0..26)</li>
     *   <li>Wooden table (top blocked): 0</li>
     * </ul>
     */
    public int getActiveSlotCount() {
        if (this.isWorkTable()) {
            return this.isTopBlocked() ? DRAWER_SLOTS : MAX_SLOTS;
        }
        return this.isTopBlocked() ? 0 : TABLETOP_SLOTS;
    }

    public void onTopStateChanged() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (this.isTopBlocked()) {
            if (this.isWorkTable()) {
                dropRange(DRAWER_SLOTS, MAX_SLOTS);
            } else {
                dropRange(0, TABLETOP_SLOTS);
            }
        }
        syncVisualState();
    }

    public int countOccupied(int from, int toExclusive) {
        int used = 0;
        for (int i = from; i < toExclusive; i++) {
            if (!this.items.getStackInSlot(i).isEmpty()) {
                used++;
            }
        }
        return used;
    }

    public void syncVisualState() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        boolean blocked = this.isTopBlocked();
        BlockState current = this.level.getBlockState(this.worldPosition);
        BlockState next = current;

        if (this.isWorkTable()) {
            int drawerUsed = countOccupied(0, DRAWER_SLOTS);
            int topUsed = blocked ? 0 : countOccupied(DRAWER_SLOTS, MAX_SLOTS);
            int clutter = topUsed == 0 ? 0 : (topUsed <= 9 ? 1 : (topUsed <= 18 ? 2 : 3));
            int drawer = drawerUsed == 0 ? 0 : (drawerUsed <= 13 ? 1 : 2);
            if (next.hasProperty(FurnitureCatalog.WorkTableBlock.CLUTTER)) {
                next = next.setValue(FurnitureCatalog.WorkTableBlock.CLUTTER, clutter);
            }
            if (next.hasProperty(FurnitureCatalog.WorkTableBlock.DRAWER)) {
                next = next.setValue(FurnitureCatalog.WorkTableBlock.DRAWER, drawer);
            }
        } else {
            int topUsed = blocked ? 0 : countOccupied(0, TABLETOP_SLOTS);
            int clutter = topUsed == 0 ? 0 : (topUsed <= 9 ? 1 : (topUsed <= 18 ? 2 : 3));
            if (next.hasProperty(FurnitureCatalog.WoodenTableBlock.CLUTTER)) {
                next = next.setValue(FurnitureCatalog.WoodenTableBlock.CLUTTER, clutter);
            }
        }

        if (next != current) {
            this.level.setBlock(this.worldPosition, next, Block.UPDATE_ALL);
        }
    }

    private void dropRange(int from, int toExclusive) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        for (int i = from; i < toExclusive; i++) {
            ItemStack stack = this.items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(this.level, this.worldPosition.getX(),
                        this.worldPosition.getY() + 0.5, this.worldPosition.getZ(), stack);
                this.items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    public void dropContents() {
        dropRange(0, MAX_SLOTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", this.items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            ItemStackHandler temp = new ItemStackHandler();
            temp.deserializeNBT(registries, tag.getCompound("Items"));
            for (int i = 0; i < MAX_SLOTS; i++) {
                this.items.setStackInSlot(i, i < temp.getSlots() ? temp.getStackInSlot(i) : ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new TableStorageMenu(containerId, playerInventory, this);
    }
}
