package com.grittycraft.multiblock;

import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.workbench.MachineEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared BlockEntity for all real GrittyCraft multiblock controllers.
 * Periodically validates the 3D pattern, updates FORMED blockstate,
 * links hatch proxies to this controller, and exposes shared FE/item pools.
 */
public class MultiblockControllerBlockEntity extends BlockEntity {
    public static final int DEFAULT_ENERGY_CAPACITY = 500_000;
    public static final int DEFAULT_MAX_RECEIVE = 4_000;

    private final MachineEnergyStorage energyStorage = new MachineEnergyStorage(
            DEFAULT_ENERGY_CAPACITY, DEFAULT_MAX_RECEIVE, 0, this::setChanged
    );
    private final ItemStackHandler itemStorage = new ItemStackHandler(4) {
        @Override
        protected void onContentsChanged(int slot) {
            MultiblockControllerBlockEntity.this.setChanged();
        }
    };

    private LazyOptional<IEnergyStorage> energyCap = LazyOptional.empty();
    private LazyOptional<IItemHandler> itemCap = LazyOptional.empty();
    private final List<BlockPos> linkedHatches = new ArrayList<>();
    private boolean formed;
    private int checkTimer;

    public MultiblockControllerBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MULTIBLOCK_CONTROLLER.get(), pos, state);
    }

    public boolean isFormed() {
        return this.formed;
    }

    public MachineEnergyStorage energyStorage() {
        return this.energyStorage;
    }

    public ItemStackHandler itemStorage() {
        return this.itemStorage;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.energyCap = LazyOptional.of(() -> this.energyStorage);
        this.itemCap = LazyOptional.of(() -> this.itemStorage);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCap.invalidate();
        this.itemCap.invalidate();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (this.formed) {
            if (cap == ForgeCapabilities.ENERGY) {
                return this.energyCap.cast();
            }
            if (cap == ForgeCapabilities.ITEM_HANDLER) {
                return this.itemCap.cast();
            }
        }
        return super.getCapability(cap, side);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MultiblockControllerBlockEntity be) {
        if (++be.checkTimer >= 20) {
            be.checkTimer = 0;
            be.revalidate(null);
        }
    }

    public MultiblockPattern.MatchResult revalidate(@Nullable ServerPlayer feedbackPlayer) {
        if (this.level == null || this.level.isClientSide) {
            return null;
        }
        MultiblockPattern pattern = MultiblockDefinitions.forController(this.getBlockState().getBlock());
        if (pattern == null) {
            return null;
        }
        Direction facing = this.getBlockState().hasProperty(MultiblockControllerBlock.FACING)
                ? this.getBlockState().getValue(MultiblockControllerBlock.FACING)
                : Direction.NORTH;

        MultiblockPattern.MatchResult result = pattern.check(this.level, this.worldPosition, facing);
        boolean wasFormed = this.formed;
        this.formed = result.valid();

        if (this.formed) {
            this.linkHatches(result.members());
        } else {
            this.unlinkHatches();
        }

        if (wasFormed != this.formed) {
            BlockState current = this.level.getBlockState(this.worldPosition);
            if (current.hasProperty(MultiblockControllerBlock.FORMED)) {
                this.level.setBlock(
                        this.worldPosition,
                        current.setValue(MultiblockControllerBlock.FORMED, this.formed),
                        Block.UPDATE_ALL
                );
            }
            this.setChanged();
        }

        if (feedbackPlayer != null) {
            if (result.valid()) {
                feedbackPlayer.displayClientMessage(
                        Component.literal("§a多方块已成型！§r " + pattern.dimensionsLabel()
                                + " | 能量 " + this.energyStorage.getEnergyStored()
                                + "/" + this.energyStorage.getMaxEnergyStored() + " FE"),
                        true
                );
            } else {
                BlockPos mp = result.missingPos();
                feedbackPlayer.displayClientMessage(
                        Component.literal("§c未成型：§r坐标 (" + mp.getX() + ", " + mp.getY() + ", " + mp.getZ()
                                + ") 缺少 §e" + result.expectedHint()),
                        true
                );
            }
        }
        return result;
    }

    private void linkHatches(List<BlockPos> members) {
        this.unlinkHatches();
        if (this.level == null) {
            return;
        }
        for (BlockPos memberPos : members) {
            if (this.level.getBlockEntity(memberPos) instanceof HatchBlockEntity hatch) {
                hatch.setControllerPos(this.worldPosition);
                this.linkedHatches.add(memberPos.immutable());
            }
        }
    }

    public void unlinkHatches() {
        if (this.level == null) {
            this.linkedHatches.clear();
            return;
        }
        for (BlockPos hatchPos : this.linkedHatches) {
            if (this.level.getBlockEntity(hatchPos) instanceof HatchBlockEntity hatch) {
                hatch.setControllerPos(null);
            }
        }
        this.linkedHatches.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Formed", this.formed);
        this.energyStorage.save(tag);
        tag.put("Items", this.itemStorage.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.formed = tag.getBoolean("Formed");
        this.energyStorage.load(tag);
        if (tag.contains("Items")) {
            this.itemStorage.deserializeNBT(registries, tag.getCompound("Items"));
        }
    }
}
