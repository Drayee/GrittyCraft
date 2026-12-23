package com.grittycraft.workbench;

import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Industrial Alloy Workbench BlockEntity.
 * Exposes:
 * - {@link ForgeCapabilities#ENERGY} (FE) on the 3 physical power-port faces (left, right, back)
 * - {@link ForgeCapabilities#ITEM_HANDLER} for hopper/pipe/conveyor automation
 * Fluid / heat / rotational stress capabilities can plug into {@link #getCapability} directly.
 */
public class AlloyWorkbenchBlockEntity extends DirtWorkbenchBlockEntity {
    public static final int DEFAULT_CAPACITY = 100_000;
    public static final int DEFAULT_MAX_RECEIVE = 1_000;

    private final MachineEnergyStorage energyStorage = new MachineEnergyStorage(
            DEFAULT_CAPACITY,
            DEFAULT_MAX_RECEIVE,
            0,
            this::setChanged
    );

    private LazyOptional<IEnergyStorage> energyCap = LazyOptional.empty();
    private LazyOptional<IItemHandler> itemCap = LazyOptional.empty();

    public AlloyWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.ALLOY_WORKBENCH.get(), pos, state);
    }

    public MachineEnergyStorage energyStorage() {
        return this.energyStorage;
    }

    @Override
    public int getEnergyStoredForSync() {
        return this.level != null && !this.level.isClientSide
                ? this.energyStorage.getEnergyStored()
                : super.getEnergyStoredForSync();
    }

    @Override
    public int getMaxEnergyForSync() {
        return this.level != null && !this.level.isClientSide
                ? this.energyStorage.getMaxEnergyStored()
                : super.getMaxEnergyForSync();
    }

    public boolean isPowerPortSide(@Nullable Direction side) {
        if (side == null) {
            return true;
        }
        if (side.getAxis().isVertical()) {
            return false;
        }
        Direction facing = this.getBlockState().hasProperty(WorkbenchStationBlock.FACING)
                ? this.getBlockState().getValue(WorkbenchStationBlock.FACING)
                : Direction.NORTH;
        // T5 Alloy bench has 3 ports (left, right, back); T4 Metal benches have 2 ports (left, back) matching 3D models.
        if (this.getBlockState().getBlock() instanceof WorkbenchStationBlock station
                && station.archetype() == WorkbenchArchetype.BASIC_MACHINE) {
            return side == facing.getCounterClockWise() || side == facing.getOpposite();
        }
        return side != facing;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.energyCap = LazyOptional.of(() -> this.energyStorage);
        this.itemCap = LazyOptional.of(() -> new InvWrapper(this));
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCap.invalidate();
        this.itemCap.invalidate();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY && this.isPowerPortSide(side)) {
            return this.energyCap.cast();
        }
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return this.itemCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.energyStorage.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.energyStorage.load(tag);
    }
}
