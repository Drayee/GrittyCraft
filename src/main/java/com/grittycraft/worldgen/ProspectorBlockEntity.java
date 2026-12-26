package com.grittycraft.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Stores the 3-second (3-plunge) prospecting animation state and syncs it to the client renderer. */
public class ProspectorBlockEntity extends BlockEntity {
    public static final int SCAN_DURATION_TICKS = 60; // 3 seconds (3 downward probes)

    private boolean active;
    private long startTick;
    private UUID owner;

    public ProspectorBlockEntity(BlockPos pos, BlockState state) {
        super(com.grittycraft.registry.GrittyBlockEntities.ORE_PROSPECTOR.get(), pos, state);
    }

    public void startScan(long tick, UUID playerId) {
        this.active = true;
        this.startTick = tick;
        this.owner = playerId;
        setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public void finishScan() {
        this.active = false;
        this.owner = null;
        setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public boolean isActive() {
        return this.active;
    }

    public UUID getOwner() {
        return this.owner;
    }

    /** 0..1 animation progress based on the level's game time. */
    public float getProgress(long currentTick, float partialTick) {
        if (!this.active) {
            return 0.0F;
        }
        long elapsed = currentTick - this.startTick;
        return Math.max(0.0F, Math.min(1.0F, (elapsed + partialTick) / (float) SCAN_DURATION_TICKS));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("active", this.active);
        tag.putLong("startTick", this.startTick);
        if (this.owner != null) {
            tag.putUUID("owner", this.owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.active = tag.getBoolean("active");
        this.startTick = tag.getLong("startTick");
        this.owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("active", this.active);
        tag.putLong("startTick", this.startTick);
        if (this.owner != null) {
            tag.putUUID("owner", this.owner);
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        this.active = tag.getBoolean("active");
        this.startTick = tag.getLong("startTick");
        this.owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
