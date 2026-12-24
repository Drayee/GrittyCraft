package com.grittycraft.multiblock;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible shell BlockEntity replacing member blocks while a multiblock is formed in A2 mode.
 * Stores the exact original BlockState so the structure always dissolves cleanly,
 * and proxies ITEM_HANDLER / ENERGY capabilities to the controller.
 */
public class MultiblockShellBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos controllerPos;
    private BlockState originalState = Blocks.AIR.defaultBlockState();
    private boolean itemHatch;
    private boolean energyPort;

    public MultiblockShellBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MULTIBLOCK_SHELL.get(), pos, state);
    }

    public void configure(BlockPos controllerPos, BlockState originalState) {
        this.controllerPos = controllerPos.immutable();
        this.originalState = originalState;
        this.itemHatch = originalState.is(MultiblockCatalog.ITEM_INPUT_HATCH.get())
                || originalState.is(MultiblockCatalog.ITEM_OUTPUT_HATCH.get());
        this.energyPort = originalState.is(MultiblockCatalog.HV_POWER_PORT.get());
        this.setChanged();
    }

    @Nullable
    public BlockPos getControllerPos() {
        return this.controllerPos;
    }

    public BlockState getOriginalState() {
        return this.originalState;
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
            if (cap == ForgeCapabilities.ENERGY && this.energyPort) {
                return controller.getCapability(cap, side);
            }
            if (cap == ForgeCapabilities.ITEM_HANDLER && this.itemHatch) {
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
        tag.put("OriginalState", NbtUtils.writeBlockState(this.originalState));
        tag.putBoolean("ItemHatch", this.itemHatch);
        tag.putBoolean("EnergyPort", this.energyPort);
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
        if (tag.contains("OriginalState")) {
            this.originalState = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("OriginalState"));
        }
        this.itemHatch = tag.getBoolean("ItemHatch");
        this.energyPort = tag.getBoolean("EnergyPort");
    }
}
