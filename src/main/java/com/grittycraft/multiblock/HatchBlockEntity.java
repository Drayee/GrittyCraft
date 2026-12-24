package com.grittycraft.multiblock;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Capability proxy hatch for real multiblocks.
 * Forwards ITEM_HANDLER (input/output hatches) and ENERGY (HV power port)
 * directly to the linked {@link MultiblockControllerBlockEntity}.
 */
public class HatchBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos controllerPos;

    public HatchBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MULTIBLOCK_HATCH.get(), pos, state);
    }

    @Nullable
    public BlockPos getControllerPos() {
        return this.controllerPos;
    }

    public void setControllerPos(@Nullable BlockPos controllerPos) {
        this.controllerPos = controllerPos == null ? null : controllerPos.immutable();
        this.setChanged();
    }

    @Nullable
    public MultiblockControllerBlockEntity getController() {
        if (this.level == null || this.controllerPos == null) {
            return null;
        }
        BlockEntity be = this.level.getBlockEntity(this.controllerPos);
        if (be instanceof MultiblockControllerBlockEntity controller && controller.isFormed()) {
            return controller;
        }
        return null;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        MultiblockControllerBlockEntity controller = this.getController();
        if (controller != null) {
            if (cap == ForgeCapabilities.ENERGY && this.getBlockState().is(MultiblockCatalog.HV_POWER_PORT.get())) {
                return controller.getCapability(cap, side);
            }
            if (cap == ForgeCapabilities.ITEM_HANDLER && (
                    this.getBlockState().is(MultiblockCatalog.ITEM_INPUT_HATCH.get())
                            || this.getBlockState().is(MultiblockCatalog.ITEM_OUTPUT_HATCH.get()))) {
                return controller.getCapability(cap, side);
            }
        }
        return super.getCapability(cap, side);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.controllerPos != null) {
            tag.putInt("ControllerX", this.controllerPos.getX());
            tag.putInt("ControllerY", this.controllerPos.getY());
            tag.putInt("ControllerZ", this.controllerPos.getZ());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("ControllerX") && tag.contains("ControllerY") && tag.contains("ControllerZ")) {
            this.controllerPos = new BlockPos(
                    tag.getInt("ControllerX"),
                    tag.getInt("ControllerY"),
                    tag.getInt("ControllerZ")
            );
        } else {
            this.controllerPos = null;
        }
    }
}
