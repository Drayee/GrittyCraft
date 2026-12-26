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
 * Buffers up to 576 mB of molten metal. Automatically pulls from adjacent furnace tap holes /
 * controllers and pushes into adjacent pipes, channels, molten tanks, casting tables, basins,
 * and continuous casters.
 */
public class MoltenPipeBlockEntity extends BlockEntity {
    public static final int CAPACITY_MB = 576;
    public static final int FLOW_RATE_MB = 36;
    private final MultiFluidBuffer buffer = new MultiFluidBuffer(CAPACITY_MB, this::onChanged);

    public MoltenPipeBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MOLTEN_PIPE.get(), pos, state);
    }

    public MultiFluidBuffer buffer() {
        return this.buffer;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MoltenPipeBlockEntity be) {
        // 1. Pull from adjacent furnace controllers / tap holes / tanks if we have space.
        if (be.buffer.getFreeSpace() > 0) {
            for (Direction dir : Direction.values()) {
                BlockPos side = pos.relative(dir);
                BlockEntity neighborBe = level.getBlockEntity(side);
                if (neighborBe instanceof MoltenPipeBlockEntity || neighborBe instanceof MoltenChannelBlockEntity) {
                    continue;
                }
                if (neighborBe instanceof CastingBlockEntity || neighborBe instanceof ContinuousCasterBlockEntity) {
                    continue;
                }
                IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, side, dir.getOpposite());
                if (source != null) {
                    FluidStack sim = source.drain(Math.min(FLOW_RATE_MB, be.buffer.getFreeSpace()), IFluidHandler.FluidAction.SIMULATE);
                    if (!sim.isEmpty()) {
                        int accept = be.buffer.fill(sim, IFluidHandler.FluidAction.SIMULATE);
                        if (accept > 0) {
                            FluidStack moved = source.drain(accept, IFluidHandler.FluidAction.EXECUTE);
                            be.buffer.fill(moved, IFluidHandler.FluidAction.EXECUTE);
                        }
                    }
                }
            }
        }

        if (be.buffer.isEmpty()) {
            return;
        }

        // 2. Push into casters / channels / tanks (downward first, then sides, then up).
        Direction[] order = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};
        for (Direction dir : order) {
            BlockPos side = pos.relative(dir);
            BlockEntity neighborBe = level.getBlockEntity(side);
            if (neighborBe instanceof MoltenPipeBlockEntity other) {
                int diff = be.buffer.getTotalAmount() - other.buffer.getTotalAmount();
                if (diff > 6 || (dir == Direction.DOWN && other.buffer.getFreeSpace() > 0)) {
                    int push = dir == Direction.DOWN ? Math.min(FLOW_RATE_MB, other.buffer.getFreeSpace()) : Math.min(FLOW_RATE_MB, diff / 2);
                    FluidStack sim = be.buffer.drain(push, IFluidHandler.FluidAction.SIMULATE);
                    int accept = other.buffer.fill(sim, IFluidHandler.FluidAction.SIMULATE);
                    if (accept > 0) {
                        other.buffer.fill(be.buffer.drain(accept, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                    }
                }
                continue;
            }
            if (neighborBe instanceof CastingBlockEntity
                    || neighborBe instanceof ContinuousCasterBlockEntity
                    || neighborBe instanceof MoltenChannelBlockEntity
                    || neighborBe instanceof MoltenTankBlockEntity) {
                IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, side, dir.getOpposite());
                if (target != null) {
                    FluidStack sim = be.buffer.drain(FLOW_RATE_MB, IFluidHandler.FluidAction.SIMULATE);
                    int accept = target.fill(sim, IFluidHandler.FluidAction.SIMULATE);
                    if (accept > 0) {
                        target.fill(be.buffer.drain(accept, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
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
