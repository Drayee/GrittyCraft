package com.grittycraft.block;

import com.grittycraft.menu.WorkbenchMenu;
import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.workbench.WorkbenchConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class DirtWorkbenchBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int GRID_SIZE = WorkbenchConfig.GRID_SIZE;
    public static final int AUX_START = GRID_SIZE;
    public static final int MAX_AUX_SLOTS = WorkbenchConfig.MAX_MATERIAL_SLOTS;
    public static final int TOOL_START = AUX_START + MAX_AUX_SLOTS;
    public static final int MAX_TOOL_SLOTS = WorkbenchConfig.MAX_TOOL_SLOTS;
    public static final int OUTPUT_SLOT = TOOL_START + MAX_TOOL_SLOTS;
    public static final int SLOT_COUNT = OUTPUT_SLOT + 1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private boolean active;
    private int progress;
    private int totalTime;
    private int syncedEnergy;
    private int syncedMaxEnergy;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> DirtWorkbenchBlockEntity.this.active ? 1 : 0;
                case 1 -> DirtWorkbenchBlockEntity.this.progress;
                case 2 -> DirtWorkbenchBlockEntity.this.totalTime;
                case 3 -> DirtWorkbenchBlockEntity.this.getEnergyStoredForSync();
                case 4 -> DirtWorkbenchBlockEntity.this.getMaxEnergyForSync();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> DirtWorkbenchBlockEntity.this.active = value != 0;
                case 1 -> DirtWorkbenchBlockEntity.this.progress = value;
                case 2 -> DirtWorkbenchBlockEntity.this.totalTime = value;
                case 3 -> DirtWorkbenchBlockEntity.this.syncedEnergy = value;
                case 4 -> DirtWorkbenchBlockEntity.this.syncedMaxEnergy = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    public int getEnergyStoredForSync() {
        return this.syncedEnergy;
    }

    public int getMaxEnergyForSync() {
        return this.syncedMaxEnergy;
    }

    public DirtWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        this(GrittyBlockEntities.DIRT_WORKBENCH.get(), pos, state);
    }

    protected DirtWorkbenchBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DirtWorkbenchBlockEntity workbench) {
        // Recipe system removed; progress tick intentionally idle until custom logic is wired.
    }

    public WorkbenchConfig getConfig() {
        return WorkbenchConfig.forBlock(this.getBlockState().getBlock());
    }

    public ContainerData getData() {
        return this.data;
    }

    public boolean isActive() {
        return this.active;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getTotalTime() {
        return this.totalTime;
    }

    public void dropAllContents() {
        if (this.level == null) {
            return;
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty()) {
                Block.popResource(this.level, this.worldPosition, stack.copy());
                this.items.set(i, ItemStack.EMPTY);
            }
        }
        this.active = false;
        this.progress = 0;
        this.totalTime = 0;
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        tag.putBoolean("Active", this.active);
        tag.putInt("Progress", this.progress);
        tag.putInt("TotalTime", this.totalTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.active = tag.getBoolean("Active");
        this.progress = tag.getInt("Progress");
        this.totalTime = tag.getInt("TotalTime");
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = ContainerHelper.removeItem(this.items, slot, amount);
        if (!stack.isEmpty()) {
            this.setChanged();
        }
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null
                && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(Vec3.atCenterOf(this.worldPosition)) <= 64.0D;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new WorkbenchMenu(containerId, inventory, this);
    }
}
