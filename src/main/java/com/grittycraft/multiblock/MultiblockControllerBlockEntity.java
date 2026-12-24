package com.grittycraft.multiblock;

import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.workbench.MachineEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
 * Controller BlockEntity for wrench-triggered A2 multiblocks:
 * - While unformed: shows real individual blocks; right-click reports missing block/pos.
 * - Right-click with Adjustable Wrench: validates 3D pattern and forms into A2 mode
 *   (replaces members with invisible proxy shells, hides controller model, renders giant 3x3xH model via BER).
 * - Right-click with Adjustable Wrench while formed (or breaking any member): cleanly restores all original blocks.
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
    private final List<BlockPos> shellPositions = new ArrayList<>();
    private boolean formed;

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
    public AABB getRenderBoundingBox() {
        // Generous bounding box so the giant 3x3xH A2 model is never frustum-culled.
        return new AABB(this.worldPosition).inflate(4.5, 5.0, 4.5);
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
        // Formation/dissolution is driven by Adjustable Wrench or breaking a member block.
    }

    public void reportStatus(ServerPlayer player) {
        if (this.level == null) {
            return;
        }
        MultiblockPattern pattern = MultiblockDefinitions.forController(this.getBlockState().getBlock());
        if (pattern == null) {
            return;
        }
        if (this.formed) {
            player.displayClientMessage(
                    Component.literal("§a已成型（A2 整体模式）：§r" + pattern.dimensionsLabel()
                            + " | 能量 " + this.energyStorage.getEnergyStored()
                            + "/" + this.energyStorage.getMaxEnergyStored()
                            + " FE（用活动扳手右键解散）"),
                    true
            );
            return;
        }
        Direction facing = this.getFacing();
        MultiblockPattern.MatchResult result = pattern.check(this.level, this.worldPosition, facing);
        if (result.valid()) {
            player.displayClientMessage(
                    Component.literal("§e结构完整！§r请手持 §b活动扳手§r 右键控制器切换为 A2 整体建筑"),
                    true
            );
        } else {
            BlockPos mp = result.missingPos();
            player.displayClientMessage(
                    Component.literal("§c未成型：§r坐标 (" + mp.getX() + ", " + mp.getY() + ", " + mp.getZ()
                            + ") 缺少 §e" + result.expectedHint()),
                    true
            );
        }
    }

    public void toggleWithWrench(ServerPlayer player) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (this.formed) {
            this.dissolve(null);
            player.displayClientMessage(Component.literal("§7已解散为独立构件方块"), true);
            return;
        }
        MultiblockPattern pattern = MultiblockDefinitions.forController(this.getBlockState().getBlock());
        if (pattern == null) {
            return;
        }
        Direction facing = this.getFacing();
        MultiblockPattern.MatchResult result = pattern.check(this.level, this.worldPosition, facing);
        if (!result.valid()) {
            BlockPos mp = result.missingPos();
            player.displayClientMessage(
                    Component.literal("§c无法成型：§r坐标 (" + mp.getX() + ", " + mp.getY() + ", " + mp.getZ()
                            + ") 缺少 §e" + result.expectedHint()),
                    true
            );
            return;
        }
        this.formA2(result.members());
        player.displayClientMessage(
                Component.literal("§a已切换为 A2 整体多方块！§r" + pattern.dimensionsLabel()),
                true
        );
    }

    private void formA2(List<BlockPos> members) {
        if (this.level == null) {
            return;
        }
        this.shellPositions.clear();
        BlockState shellState = MultiblockCatalog.MULTIBLOCK_SHELL.get().defaultBlockState();
        for (BlockPos memberPos : members) {
            BlockState original = this.level.getBlockState(memberPos);
            this.level.setBlock(memberPos, shellState, Block.UPDATE_ALL);
            if (this.level.getBlockEntity(memberPos) instanceof MultiblockShellBlockEntity shell) {
                shell.configure(this.worldPosition, original);
            }
            this.shellPositions.add(memberPos.immutable());
        }
        this.formed = true;
        BlockState current = this.level.getBlockState(this.worldPosition);
        if (current.hasProperty(MultiblockControllerBlock.FORMED)) {
            this.level.setBlock(this.worldPosition, current.setValue(MultiblockControllerBlock.FORMED, true), Block.UPDATE_ALL);
        }
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, current, this.level.getBlockState(this.worldPosition), Block.UPDATE_ALL);
    }

    public void dissolve(@Nullable BlockPos skipPos) {
        if (this.level == null) {
            return;
        }
        List<BlockPos> toRestore = new ArrayList<>(this.shellPositions);
        this.shellPositions.clear();
        this.formed = false;

        for (BlockPos shellPos : toRestore) {
            if (skipPos != null && shellPos.equals(skipPos)) {
                continue;
            }
            if (this.level.getBlockEntity(shellPos) instanceof MultiblockShellBlockEntity shell) {
                BlockState original = shell.getOriginalState();
                this.level.setBlock(shellPos, original, Block.UPDATE_ALL);
            }
        }
        BlockState current = this.level.getBlockState(this.worldPosition);
        if (current.is(this.getBlockState().getBlock()) && current.hasProperty(MultiblockControllerBlock.FORMED)) {
            this.level.setBlock(this.worldPosition, current.setValue(MultiblockControllerBlock.FORMED, false), Block.UPDATE_ALL);
        }
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, current, this.level.getBlockState(this.worldPosition), Block.UPDATE_ALL);
    }

    public Direction getFacing() {
        return this.getBlockState().hasProperty(MultiblockControllerBlock.FACING)
                ? this.getBlockState().getValue(MultiblockControllerBlock.FACING)
                : Direction.NORTH;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Formed", this.formed);
        this.energyStorage.save(tag);
        tag.put("Items", this.itemStorage.serializeNBT(registries));
        ListTag shells = new ListTag();
        for (BlockPos p : this.shellPositions) {
            CompoundTag pt = new CompoundTag();
            pt.putInt("X", p.getX());
            pt.putInt("Y", p.getY());
            pt.putInt("Z", p.getZ());
            shells.add(pt);
        }
        tag.put("Shells", shells);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.formed = tag.getBoolean("Formed");
        this.energyStorage.load(tag);
        if (tag.contains("Items")) {
            this.itemStorage.deserializeNBT(registries, tag.getCompound("Items"));
        }
        this.shellPositions.clear();
        if (tag.contains("Shells", Tag.TAG_LIST)) {
            ListTag shells = tag.getList("Shells", Tag.TAG_COMPOUND);
            for (int i = 0; i < shells.size(); i++) {
                CompoundTag pt = shells.getCompound(i);
                this.shellPositions.add(new BlockPos(pt.getInt("X"), pt.getInt("Y"), pt.getInt("Z")));
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("Formed", this.formed);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
