package com.grittycraft.wood;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Stores the external mod wood species id for a placed {@link ModdedStumpBlock}
 * so the renderer can draw the actual mod log cube beneath {@code stump_roots_overlay.png}.
 */
public class ModdedStumpBlockEntity extends BlockEntity {
    private ResourceLocation woodId;

    public ModdedStumpBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MODDED_STUMP.get(), pos, state);
    }

    @Nullable
    public ResourceLocation getWoodId() {
        return this.woodId;
    }

    public void setWoodId(@Nullable ResourceLocation woodId) {
        this.woodId = woodId;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("HasWood", this.woodId != null);
        if (this.woodId != null) {
            tag.putString("WoodId", this.woodId.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.getBoolean("HasWood") && tag.contains("WoodId")) {
            this.woodId = ResourceLocation.tryParse(tag.getString("WoodId"));
        } else {
            this.woodId = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("HasWood", this.woodId != null);
        if (this.woodId != null) {
            tag.putString("WoodId", this.woodId.toString());
        }
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
