package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class MoltenTankBlockEntity extends BlockEntity {
    public static final int CAPACITY_MB = 4000;
    private final MultiFluidBuffer buffer = new MultiFluidBuffer(CAPACITY_MB, this::onChanged);

    public MoltenTankBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MOLTEN_TANK.get(), pos, state);
    }

    public MultiFluidBuffer buffer() {
        return this.buffer;
    }

    private void onChanged() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            boolean shouldLit = !this.buffer.isEmpty();
            if (state.hasProperty(MoltenTankBlock.LIT) && state.getValue(MoltenTankBlock.LIT) != shouldLit) {
                this.level.setBlock(this.worldPosition, state.setValue(MoltenTankBlock.LIT, shouldLit), Block.UPDATE_CLIENTS);
            }
            this.level.sendBlockUpdated(this.worldPosition, state, this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.buffer.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.buffer.load(tag, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        this.buffer.save(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
