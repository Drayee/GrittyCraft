package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Buffers up to 288 mB of molten metal, visually showing the flowing stream inside the channel,
 * drains downward into casting tables/basins/tanks, and equalizes horizontally with neighbor channels.
 */
public class MoltenChannelBlockEntity extends BlockEntity {
    public static final int CAPACITY_MB = 288;
    public static final int FLOW_RATE_MB = 24;
    private final MultiFluidBuffer buffer = new MultiFluidBuffer(CAPACITY_MB, this::onChanged);

    public MoltenChannelBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MOLTEN_CHANNEL.get(), pos, state);
    }

    public MultiFluidBuffer buffer() {
        return this.buffer;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MoltenChannelBlockEntity be) {
        if (be.buffer.isEmpty()) {
            return;
        }
        // 1. Prioritize draining downward into a casting table / basin / tank / channel below.
        BlockPos below = pos.below();
        IFluidHandler down = level.getCapability(Capabilities.FluidHandler.BLOCK, below, Direction.UP);
        if (down != null) {
            FluidStack sim = be.buffer.drain(FLOW_RATE_MB, IFluidHandler.FluidAction.SIMULATE);
            int take = down.fill(sim, IFluidHandler.FluidAction.SIMULATE);
            if (take > 0) {
                FluidStack moved = be.buffer.drain(take, IFluidHandler.FluidAction.EXECUTE);
                down.fill(moved, IFluidHandler.FluidAction.EXECUTE);
                return;
            }
        }
        // 2. Equalize horizontally across neighboring molten channels / pipes / casters.
        int myAmount = be.buffer.getTotalAmount();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(dir);
            if (level.getBlockEntity(side) instanceof MoltenChannelBlockEntity other) {
                int diff = myAmount - other.buffer.getTotalAmount();
                if (diff > 4) {
                    int push = Math.min(FLOW_RATE_MB, diff / 2);
                    FluidStack sim = be.buffer.drain(push, IFluidHandler.FluidAction.SIMULATE);
                    int accept = other.buffer.fill(sim, IFluidHandler.FluidAction.SIMULATE);
                    if (accept > 0) {
                        other.buffer.fill(be.buffer.drain(accept, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                        myAmount = be.buffer.getTotalAmount();
                    }
                }
            } else {
                IFluidHandler neighbor = level.getCapability(Capabilities.FluidHandler.BLOCK, side, dir.getOpposite());
                if (neighbor != null && !(level.getBlockEntity(side) instanceof MoltenTankBlockEntity)) {
                    FluidStack sim = be.buffer.drain(FLOW_RATE_MB, IFluidHandler.FluidAction.SIMULATE);
                    int accept = neighbor.fill(sim, IFluidHandler.FluidAction.SIMULATE);
                    if (accept > 0) {
                        neighbor.fill(be.buffer.drain(accept, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                    }
                }
            }
        }
    }

    private void onChanged() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState s = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, s, s, Block.UPDATE_CLIENTS);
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
