package com.grittycraft.multiblock;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible shell BlockEntity replacing member blocks while a multiblock is formed in A2 mode.
 * Stores the exact original BlockState so the structure always dissolves cleanly,
 * stores the canonical cell coordinates {@code (lx, ly, lz)} + {@code patternId} + {@code facing}
 * for exact sculpted collision shapes and climbable ladder support, and proxies capabilities.
 */
public class MultiblockShellBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos controllerPos;
    private BlockState originalState = Blocks.AIR.defaultBlockState();
    private boolean itemHatch;
    private boolean energyPort;
    private boolean tapHole;
    private String patternId = "";
    private int lx;
    private int ly;
    private int lz;
    private Direction facing = Direction.NORTH;

    public MultiblockShellBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MULTIBLOCK_SHELL.get(), pos, state);
    }

    public void configure(BlockPos controllerPos, BlockState originalState,
                          String patternId, int lx, int ly, int lz, Direction facing) {
        this.controllerPos = controllerPos.immutable();
        this.originalState = originalState;
        this.itemHatch = originalState.is(MultiblockCatalog.ITEM_INPUT_HATCH.get())
                || originalState.is(MultiblockCatalog.ITEM_OUTPUT_HATCH.get());
        this.energyPort = originalState.is(MultiblockCatalog.HV_POWER_PORT.get());
        this.tapHole = originalState.is(MultiblockCatalog.TAP_HOLE.get());
        this.patternId = patternId != null ? patternId : "";
        this.lx = lx;
        this.ly = ly;
        this.lz = lz;
        this.facing = facing != null ? facing : Direction.NORTH;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState s = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, s, s, Block.UPDATE_CLIENTS);
        }
    }

    @Nullable
    public BlockPos getControllerPos() {
        return this.controllerPos;
    }

    public BlockState getOriginalState() {
        return this.originalState;
    }

    public boolean isItemHatch() {
        return this.itemHatch;
    }

    public boolean isEnergyPort() {
        return this.energyPort;
    }

    public boolean isTapHole() {
        return this.tapHole;
    }

    public String getPatternId() {
        return this.patternId;
    }

    public int getLx() {
        return this.lx;
    }

    public int getLy() {
        return this.ly;
    }

    public int getLz() {
        return this.lz;
    }

    public Direction getFacing() {
        return this.facing;
    }

    public boolean isLadderCell() {
        return MultiblockCollisionShapes.isLadderCell(this.patternId, this.lx, this.ly, this.lz);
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
        tag.putBoolean("TapHole", this.tapHole);
        tag.putString("PatternId", this.patternId);
        tag.putInt("Lx", this.lx);
        tag.putInt("Ly", this.ly);
        tag.putInt("Lz", this.lz);
        tag.putInt("Facing", this.facing.get2DDataValue());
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
        this.tapHole = tag.getBoolean("TapHole");
        this.patternId = tag.getString("PatternId");
        this.lx = tag.getInt("Lx");
        this.ly = tag.getInt("Ly");
        this.lz = tag.getInt("Lz");
        this.facing = Direction.from2DDataValue(tag.getInt("Facing"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putString("PatternId", this.patternId);
        tag.putInt("Lx", this.lx);
        tag.putInt("Ly", this.ly);
        tag.putInt("Lz", this.lz);
        tag.putInt("Facing", this.facing.get2DDataValue());
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
