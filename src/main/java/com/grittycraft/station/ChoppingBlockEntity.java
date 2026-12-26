package com.grittycraft.station;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Holds a single log placed on top of the chopping block and syncs it to clients for rendering.
 */
public class ChoppingBlockEntity extends BlockEntity {
    private ItemStack heldLog = ItemStack.EMPTY;

    public ChoppingBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.CHOPPING_BLOCK.get(), pos, state);
    }

    public ItemStack getLog() {
        return this.heldLog;
    }

    public boolean hasLog() {
        return !this.heldLog.isEmpty();
    }

    public void setLog(ItemStack log) {
        this.heldLog = log.copyWithCount(1);
        this.sync();
    }

    public ItemStack takeLog() {
        ItemStack out = this.heldLog;
        this.heldLog = ItemStack.EMPTY;
        this.sync();
        return out;
    }

    private void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("HasLog", !this.heldLog.isEmpty());
        if (!this.heldLog.isEmpty()) {
            tag.put("HeldLog", this.heldLog.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.getBoolean("HasLog") && tag.contains("HeldLog")) {
            this.heldLog = ItemStack.parseOptional(registries, tag.getCompound("HeldLog"));
        } else {
            this.heldLog = ItemStack.EMPTY;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("HasLog", !this.heldLog.isEmpty());
        if (!this.heldLog.isEmpty()) {
            tag.put("HeldLog", this.heldLog.save(registries));
        }
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
