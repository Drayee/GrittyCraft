package com.grittycraft.machine;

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
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class SeedExtractorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int OUT_PRIMARY = 1;
    public static final int OUT_SECONDARY = 2;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int progress;
    private int totalTime = 100;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? progress : totalTime;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) progress = value;
            else if (index == 1) totalTime = value;
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public SeedExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.SEED_EXTRACTOR.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SeedExtractorBlockEntity be) {
        if (SeedExtractorRecipes.getAll().isEmpty()) {
            SeedExtractorRecipes.rebuild(level.getRecipeManager(), level.registryAccess());
        }
        ItemStack input = be.items.getStackInSlot(INPUT_SLOT);
        var recipe = SeedExtractorRecipes.find(input);
        if (recipe == null || !be.canInsert(OUT_PRIMARY, recipe.primaryOutput())
                || (!recipe.secondaryOutput().isEmpty() && !be.canInsert(OUT_SECONDARY, recipe.secondaryOutput()))) {
            if (be.progress != 0) {
                be.progress = 0;
                be.setChanged();
            }
            return;
        }
        be.totalTime = Math.max(1, recipe.processTicks());
        be.progress++;
        if (be.progress >= be.totalTime) {
            be.progress = 0;
            input.shrink(1);
            be.items.setStackInSlot(INPUT_SLOT, input);
            be.insertInto(OUT_PRIMARY, recipe.primaryOutput().copy());
            if (!recipe.secondaryOutput().isEmpty() && level.random.nextFloat() < recipe.secondaryChance()) {
                be.insertInto(OUT_SECONDARY, recipe.secondaryOutput().copy());
            }
        }
        be.setChanged();
    }

    private boolean canInsert(int slot, ItemStack stack) {
        ItemStack cur = items.getStackInSlot(slot);
        if (cur.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() + stack.getCount() <= cur.getMaxStackSize();
    }

    private void insertInto(int slot, ItemStack stack) {
        ItemStack cur = items.getStackInSlot(slot);
        if (cur.isEmpty()) {
            items.setStackInSlot(slot, stack);
        } else {
            cur.grow(stack.getCount());
            items.setStackInSlot(slot, cur);
        }
    }

    public void dropContents() {
        if (level == null || level.isClientSide) return;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Progress", progress);
        tag.putInt("TotalTime", totalTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        progress = tag.getInt("Progress");
        totalTime = Math.max(1, tag.getInt("TotalTime"));
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SeedExtractorMenu(id, inv, this);
    }
}
