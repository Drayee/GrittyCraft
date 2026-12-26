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

import java.util.List;

public class WoodDisassemblerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int OUT_START = 1;
    public static final int OUT_COUNT = 9;
    public static final int TOTAL_SLOTS = 1 + OUT_COUNT;

    private final ItemStackHandler items = new ItemStackHandler(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int progress;
    private int totalTime = 120;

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

    public WoodDisassemblerBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.WOOD_DISASSEMBLER.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WoodDisassemblerBlockEntity be) {
        if (WoodDisassemblerRecipes.getAll().isEmpty()) {
            WoodDisassemblerRecipes.rebuild(level.getRecipeManager(), level.registryAccess());
        }
        ItemStack input = be.items.getStackInSlot(INPUT_SLOT);
        var recipe = WoodDisassemblerRecipes.find(input);
        if (recipe == null || !be.canFitAllOutputs(recipe.outputs())) {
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
            input.shrink(recipe.input().getCount());
            be.items.setStackInSlot(INPUT_SLOT, input);
            for (ItemStack out : recipe.outputs()) {
                be.insertOutput(out.copy());
            }
        }
        be.setChanged();
    }

    private boolean canFitAllOutputs(List<ItemStack> outputs) {
        ItemStack[] sim = new ItemStack[OUT_COUNT];
        for (int i = 0; i < OUT_COUNT; i++) {
            sim[i] = items.getStackInSlot(OUT_START + i).copy();
        }
        for (ItemStack out : outputs) {
            int rem = out.getCount();
            for (int i = 0; i < OUT_COUNT && rem > 0; i++) {
                if (sim[i].isEmpty()) {
                    int put = Math.min(rem, out.getMaxStackSize());
                    sim[i] = out.copyWithCount(put);
                    rem -= put;
                } else if (ItemStack.isSameItemSameComponents(sim[i], out)) {
                    int space = sim[i].getMaxStackSize() - sim[i].getCount();
                    int put = Math.min(rem, space);
                    if (put > 0) {
                        sim[i].grow(put);
                        rem -= put;
                    }
                }
            }
            if (rem > 0) return false;
        }
        return true;
    }

    private void insertOutput(ItemStack stack) {
        int rem = stack.getCount();
        for (int i = 0; i < OUT_COUNT && rem > 0; i++) {
            ItemStack cur = items.getStackInSlot(OUT_START + i);
            if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, stack)) {
                int space = cur.getMaxStackSize() - cur.getCount();
                int put = Math.min(rem, space);
                if (put > 0) {
                    cur.grow(put);
                    items.setStackInSlot(OUT_START + i, cur);
                    rem -= put;
                }
            }
        }
        for (int i = 0; i < OUT_COUNT && rem > 0; i++) {
            ItemStack cur = items.getStackInSlot(OUT_START + i);
            if (cur.isEmpty()) {
                int put = Math.min(rem, stack.getMaxStackSize());
                items.setStackInSlot(OUT_START + i, stack.copyWithCount(put));
                rem -= put;
            }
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
        return new WoodDisassemblerMenu(id, inv, this);
    }
}
