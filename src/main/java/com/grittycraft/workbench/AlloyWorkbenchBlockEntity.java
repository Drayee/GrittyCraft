package com.grittycraft.workbench;

import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Industrial Alloy Workbench BlockEntity.
 * Exposes (registered in {@link com.grittycraft.registry.GrittyCapabilities}):
 * - {@link net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage#BLOCK} (FE) on the
 *   physical power-port faces (left, right, back for T5; left, back for T4)
 * - {@link net.neoforged.neoforge.capabilities.Capabilities.ItemHandler#BLOCK} for hopper/pipe/
 *   conveyor automation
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
    private final IItemHandler itemHandler = new InvWrapper(this);

    public AlloyWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.ALLOY_WORKBENCH.get(), pos, state);
    }

    public MachineEnergyStorage energyStorage() {
        return this.energyStorage;
    }

    public IItemHandler itemHandler() {
        return this.itemHandler;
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
