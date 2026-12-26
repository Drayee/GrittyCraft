package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Drains molten metal from the block behind the faucet and pours it downward into
 * a casting table, casting basin, sand casting box, channel, pipe, or molten tank.
 */
public class FoundryFaucetBlockEntity extends BlockEntity {
    public static final int POUR_RATE_MB = 24;
    private boolean pouring;
    private int pourColor = 0xFFD94A2B;
    private int pourDistance = 1;

    public FoundryFaucetBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.FOUNDRY_FAUCET.get(), pos, state);
    }

    public boolean isPouring() {
        return this.pouring;
    }

    public int pourColor() {
        return this.pourColor;
    }

    public int pourDistance() {
        return this.pourDistance;
    }

    public void togglePour() {
        this.pouring = !this.pouring;
        syncState();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FoundryFaucetBlockEntity be) {
        if (!be.pouring) {
            return;
        }
        Direction facing = state.getValue(FoundryFaucetBlock.FACING);
        BlockPos sourcePos = pos.relative(facing.getOpposite());
        IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, sourcePos, facing);
        if (source == null) {
            be.stopPour();
            return;
        }

        // Find first valid fluid target up to 3 blocks below the faucet.
        IFluidHandler target = null;
        int dist = 1;
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos check = pos.below(dy);
            IFluidHandler candidate = level.getCapability(Capabilities.FluidHandler.BLOCK, check, Direction.UP);
            if (candidate != null) {
                target = candidate;
                dist = dy;
                break;
            }
            if (!level.getBlockState(check).isAir()) {
                break;
            }
        }
        if (target == null) {
            be.stopPour();
            return;
        }

        FluidStack sim = source.drain(POUR_RATE_MB, IFluidHandler.FluidAction.SIMULATE);
        if (sim.isEmpty()) {
            be.stopPour();
            return;
        }
        int accepted = target.fill(sim, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) {
            be.stopPour();
            return;
        }

        FluidStack drained = source.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        if (!drained.isEmpty()) {
            target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            MoltenMetal metal = MoltenMetalCatalog.forFluidStack(drained);
            int color = metal != null ? metal.color() : 0xFFD94A2B;
            if (color != be.pourColor || dist != be.pourDistance) {
                be.pourColor = color;
                be.pourDistance = dist;
                be.syncState();
            }
            if (level.getGameTime() % 12 == 0) {
                level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.35F, 1.3F);
            }
        } else {
            be.stopPour();
        }
    }

    private void stopPour() {
        if (this.pouring) {
            this.pouring = false;
            syncState();
        }
    }

    private void syncState() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            if (state.hasProperty(FoundryFaucetBlock.POURING) && state.getValue(FoundryFaucetBlock.POURING) != this.pouring) {
                this.level.setBlock(this.worldPosition, state.setValue(FoundryFaucetBlock.POURING, this.pouring), Block.UPDATE_CLIENTS);
            }
            this.level.sendBlockUpdated(this.worldPosition, state, this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Pouring", this.pouring);
        tag.putInt("PourColor", this.pourColor);
        tag.putInt("PourDistance", this.pourDistance);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.pouring = tag.getBoolean("Pouring");
        this.pourColor = tag.contains("PourColor") ? tag.getInt("PourColor") : 0xFFD94A2B;
        this.pourDistance = Math.max(1, tag.getInt("PourDistance"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("Pouring", this.pouring);
        tag.putInt("PourColor", this.pourColor);
        tag.putInt("PourDistance", this.pourDistance);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
