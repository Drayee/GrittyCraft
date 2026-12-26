package com.grittycraft.butchery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Holds a single {@link CorpseItem} placed on top of a {@link ButcheryTableBlock}.
 */
public class ButcheryTableBlockEntity extends BlockEntity {
    private ItemStack corpse = ItemStack.EMPTY;

    public ButcheryTableBlockEntity(BlockPos pos, BlockState state) {
        super(ButcheryCatalog.BUTCHERY_TABLE_BE.get(), pos, state);
    }

    public ItemStack getCorpse() {
        return this.corpse;
    }

    public boolean hasCorpse() {
        return !this.corpse.isEmpty();
    }

    public void setCorpse(ItemStack stack) {
        this.corpse = stack.copy();
        this.setChanged();
    }

    public ItemStack takeCorpse() {
        ItemStack out = this.corpse.copy();
        this.corpse = ItemStack.EMPTY;
        this.setChanged();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.corpse.isEmpty()) {
            tag.put("Corpse", this.corpse.saveOptional(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.corpse = tag.contains("Corpse")
                ? ItemStack.parseOptional(registries, tag.getCompound("Corpse"))
                : ItemStack.EMPTY;
    }
}
