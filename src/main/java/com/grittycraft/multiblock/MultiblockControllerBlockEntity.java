package com.grittycraft.multiblock;

import com.grittycraft.metallurgy.MoltenMetal;
import com.grittycraft.metallurgy.MultiFluidBuffer;
import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.workbench.MachineEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller BlockEntity for all 4 A2 multiblock furnaces:
 * Brick Kiln / Coke Oven, Obsidian-Basalt Furnace, Blast Furnace, and Advanced Electric Blast Furnace.
 *
 * <p>Rules:
 * <ul>
 *   <li><b>No alloying</b>: these furnaces only smelt minerals into a single molten metal (or coke/charcoal).</li>
 *   <li><b>Single mineral lock</b>: once a metal is loaded in the ore slots or present in the molten tank,
 *       only items resolving to that same metal can be inserted until the furnace is emptied.</li>
 * </ul>
 */
public class MultiblockControllerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DEFAULT_ENERGY_CAPACITY = 500_000;
    public static final int DEFAULT_MAX_RECEIVE = 4_000;
    public static final int MOLTEN_CAPACITY_MB = 32_000;
    public static final int AMBIENT_HEAT = 300;
    public static final int MAX_FLUX_CHARGE = 64;

    public static final int SLOT_ORE_COUNT = 12;
    public static final int SLOT_FUEL = 12;
    public static final int SLOT_FLUX = 13;
    public static final int SLOT_OUTPUT_START = 14;
    public static final int SLOT_OUTPUT_COUNT = 2;
    public static final int SLOT_SLAG_START = 16;
    public static final int SLOT_SLAG_COUNT = 2;
    public static final int TOTAL_SLOTS = 18;

    private final MachineEnergyStorage energyStorage = new MachineEnergyStorage(
            DEFAULT_ENERGY_CAPACITY, DEFAULT_MAX_RECEIVE, 0, this::setChanged
    );

    private final ItemStackHandler itemStorage = new ItemStackHandler(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            MultiblockControllerBlockEntity.this.setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot < SLOT_ORE_COUNT) {
                return slot < getFurnaceType().oreSlots.length && canAcceptOreInput(stack);
            }
            if (slot == SLOT_FUEL) {
                if (getFurnaceType() == MultiblockFurnaceType.COKE_OVEN) {
                    return com.grittycraft.station.SimpleFurnaceBlockEntity.isAuxItem(stack);
                }
                return isFuelItem(stack);
            }
            if (slot == SLOT_FLUX) {
                return getFurnaceType().hasFlux() && isFluxItem(stack);
            }
            if (slot == SLOT_SLAG_START && getFurnaceType() == MultiblockFurnaceType.COKE_OVEN) {
                return MultiblockSmeltingHelper.isEmptyBucket(stack);
            }
            return false;
        }
    };

    private final MultiFluidBuffer moltenBuffer = new MultiFluidBuffer(MOLTEN_CAPACITY_MB, this::onMoltenChanged);

    private final List<BlockPos> shellPositions = new ArrayList<>();
    private final int[] slotProgress = new int[SLOT_ORE_COUNT];
    private boolean formed;
    private String formedPatternId = "";
    private int fuelTicks;
    private int maxFuelTicks = 1600;
    private int heat = AMBIENT_HEAT;
    private int fluxCharge;
    private int creosoteMb;
    private boolean lit;
    private int clientTankAmount;
    private int clientTankMax;
    private int clientTankColorHi;
    private int clientTankColorLo;
    private int clientEnergyScaled;
    private int clientMaxEnergyScaled;

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            MultiblockFurnaceType type = getFurnaceType();
            return switch (index) {
                case 0 -> heat;
                case 1 -> type.maxHeat;
                case 2 -> fuelTicks;
                case 3 -> Math.max(1, maxFuelTicks);
                case 4 -> fluxCharge;
                case 5 -> MAX_FLUX_CHARGE;
                case 6 -> isClientLevel() ? clientEnergyScaled : energyStorage.getEnergyStored() / 100;
                case 7 -> isClientLevel() ? Math.max(1, clientMaxEnergyScaled) : DEFAULT_ENERGY_CAPACITY / 100;
                case 8 -> isClientLevel() ? clientTankAmount
                        : (type == MultiblockFurnaceType.COKE_OVEN ? creosoteMb : moltenBuffer.getTotalAmount());
                case 9 -> isClientLevel() ? Math.max(1, clientTankMax)
                        : Math.max(1, type.tankCapacity);
                case 10 -> isClientLevel() ? clientTankColorHi
                        : (((type == MultiblockFurnaceType.COKE_OVEN ? com.grittycraft.metallurgy.CreosoteFluid.COLOR : getTankDisplayColor()) >>> 16) & 0xFFFF);
                case 11 -> isClientLevel() ? clientTankColorLo
                        : ((type == MultiblockFurnaceType.COKE_OVEN ? com.grittycraft.metallurgy.CreosoteFluid.COLOR : getTankDisplayColor()) & 0xFFFF);
                default -> {
                    int s = index - 12;
                    if (s >= 0 && s < SLOT_ORE_COUNT) {
                        yield Math.min(100, (slotProgress[s] * 100) / Math.max(1, type.smeltTicks));
                    }
                    yield 0;
                }
            };
        }

        @Override
        public void set(int index, int value) {
            MultiblockFurnaceType type = getFurnaceType();
            switch (index) {
                case 0 -> heat = value;
                case 2 -> fuelTicks = value;
                case 3 -> maxFuelTicks = Math.max(1, value);
                case 4 -> fluxCharge = value;
                case 6 -> clientEnergyScaled = value;
                case 7 -> clientMaxEnergyScaled = Math.max(1, value);
                case 8 -> {
                    clientTankAmount = value;
                    if (type == MultiblockFurnaceType.COKE_OVEN) {
                        creosoteMb = value;
                    }
                }
                case 9 -> clientTankMax = Math.max(1, value);
                case 10 -> clientTankColorHi = value & 0xFFFF;
                case 11 -> clientTankColorLo = value & 0xFFFF;
                default -> {
                    int s = index - 12;
                    if (s >= 0 && s < SLOT_ORE_COUNT) {
                        slotProgress[s] = Math.round(value * Math.max(1, type.smeltTicks) / 100.0F);
                    }
                }
            }
        }

        @Override
        public int getCount() {
            return MultiblockFurnaceMenu.DATA_COUNT;
        }
    };

    public MultiblockControllerBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.MULTIBLOCK_CONTROLLER.get(), pos, state);
    }

    private boolean isClientLevel() {
        return this.level != null && this.level.isClientSide;
    }

    public boolean isFormed() {
        return this.formed;
    }

    public boolean isLit() {
        return this.getBlockState().hasProperty(MultiblockControllerBlock.LIT)
                && this.getBlockState().getValue(MultiblockControllerBlock.LIT);
    }

    public String getFormedPatternId() {
        return this.formedPatternId;
    }

    public MultiblockFurnaceType getFurnaceType() {
        if (!this.formedPatternId.isEmpty()) {
            return MultiblockFurnaceType.fromPatternId(this.formedPatternId);
        }
        if (isCokeOven()) return MultiblockFurnaceType.BRICK_KILN;
        if (isAdvBlastFurnace()) return MultiblockFurnaceType.ADV_BLAST;
        return MultiblockFurnaceType.BLAST;
    }

    public ContainerData getMenuData() {
        return this.menuData;
    }

    public MachineEnergyStorage energyStorage() {
        return this.energyStorage;
    }

    public ItemStackHandler itemStorage() {
        return this.itemStorage;
    }

    public MultiFluidBuffer moltenBuffer() {
        return this.moltenBuffer;
    }

    public boolean isCokeOven() {
        return this.getBlockState().is(StationCatalog.COKE_OVEN_CONTROLLER.get());
    }

    public boolean isAdvBlastFurnace() {
        return this.getBlockState().is(MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get());
    }

    public boolean isBlastFurnace() {
        return this.getBlockState().is(StationCatalog.BLAST_FURNACE_CONTROLLER.get()) || isAdvBlastFurnace();
    }

    private void onMoltenChanged() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState s = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, s, s, Block.UPDATE_CLIENTS);
        }
    }

    private int getTankDisplayColor() {
        MoltenMetal m = getTankMetal();
        return m != null ? m.color() : 0;
    }

    @Nullable
    public MoltenMetal getTankMetal() {
        return MultiblockSmeltingHelper.getTankMetal(this.moltenBuffer);
    }

    /**
     * Returns the single metal currently locked into this furnace (either already molten in the tank,
     * or currently queued in any ore input slot), or {@code null} if the furnace is completely empty.
     */
    @Nullable
    public MoltenMetal getActiveMetal() {
        return MultiblockSmeltingHelper.getActiveMetal(this.itemStorage, getFurnaceType(), this.moltenBuffer);
    }

    /**
     * Enforces single-mineral smelting (no mixing / no alloying).
     */
    public boolean canAcceptOreInput(ItemStack stack) {
        return MultiblockSmeltingHelper.canAcceptOreInput(this.level, this.itemStorage, getFurnaceType(), getActiveMetal(), stack);
    }

    public static boolean isCokeInput(ItemStack stack) {
        return MultiblockSmeltingHelper.isCokeInput(stack);
    }

    public static boolean isFuelItem(ItemStack stack) {
        return fuelValueOf(stack) > 0;
    }

    public static boolean isFluxItem(ItemStack stack) {
        return fluxValueOf(stack) > 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MultiblockControllerBlockEntity be) {
        if (!be.formed) {
            return;
        }
        MultiblockFurnaceType type = be.getFurnaceType();
        if (type == MultiblockFurnaceType.COKE_OVEN) {
            be.tickCokeOven(level, pos, type);
            return;
        }
        be.consumeFuelAndFluxIfNeeded(type);
        be.tickTemperature(level, pos, type);

        if (type == MultiblockFurnaceType.BRICK_KILN) {
            be.tickBrickKiln(level, pos, type);
        } else {
            be.tickMoltenFurnace(level, pos, type);
        }
    }

    private void consumeFuelAndFluxIfNeeded(MultiblockFurnaceType type) {
        // Pull flux from flux slot into internal fluxCharge buffer
        if (type.hasFlux() && this.fluxCharge < MAX_FLUX_CHARGE) {
            ItemStack fluxStack = this.itemStorage.getStackInSlot(SLOT_FLUX);
            int fv = fluxValueOf(fluxStack);
            if (fv > 0 && this.fluxCharge + fv <= MAX_FLUX_CHARGE) {
                fluxStack.shrink(1);
                this.itemStorage.setStackInSlot(SLOT_FLUX, fluxStack);
                this.fluxCharge += fv;
                this.setChanged();
            }
        }
        // Burn fuel from fuel slot whenever fuelTicks == 0 and any ore slot has work
        if (this.fuelTicks <= 0 && hasAnyInput(type)) {
            ItemStack fuelStack = this.itemStorage.getStackInSlot(SLOT_FUEL);
            int burn = fuelValueOf(fuelStack);
            if (burn > 0) {
                fuelStack.shrink(1);
                this.itemStorage.setStackInSlot(SLOT_FUEL, fuelStack);
                this.fuelTicks = burn;
                this.maxFuelTicks = burn;
                this.setChanged();
            }
        }
    }

    private boolean hasAnyInput(MultiblockFurnaceType type) {
        return MultiblockSmeltingHelper.hasAnyInput(this.itemStorage, type);
    }

    private void tickTemperature(Level level, BlockPos pos, MultiblockFurnaceType type) {
        boolean heated = false;
        if (this.fuelTicks > 0) {
            this.fuelTicks--;
            heated = true;
        } else if (type.hasEnergy() && this.energyStorage.getEnergyStored() >= 40) {
            this.energyStorage.extractEnergy(40, false);
            heated = true;
        }
        if (heated) {
            if (this.heat < type.maxHeat && level.getGameTime() % 4 == 0) {
                this.heat = Math.min(type.maxHeat, this.heat + (type == MultiblockFurnaceType.ADV_BLAST ? 18 : 10));
            }
            if (level instanceof ServerLevel sl && level.getGameTime() % 20 == 0) {
                sl.sendParticles(type == MultiblockFurnaceType.BRICK_KILN ? ParticleTypes.SMOKE : ParticleTypes.FLAME,
                        pos.getX() + 0.5, pos.getY() + 2.2, pos.getZ() + 0.5,
                        2, 0.25, 0.12, 0.25, 0.01);
            }
        } else if (this.heat > AMBIENT_HEAT && level.getGameTime() % 20 == 0) {
            this.heat = Math.max(AMBIENT_HEAT, this.heat - 8);
        }
        BlockState curState = level.getBlockState(pos);
        if (curState.hasProperty(MultiblockControllerBlock.LIT) && curState.getValue(MultiblockControllerBlock.LIT) != heated) {
            level.setBlock(pos, curState.setValue(MultiblockControllerBlock.LIT, heated), Block.UPDATE_ALL);
        }
    }

    public static final int COKE_OVEN_BURN_TICKS = 600; // 30 seconds

    private void tickCokeOven(Level level, BlockPos pos, MultiblockFurnaceType type) {
        boolean tankFull = this.creosoteMb >= type.tankCapacity;
        boolean canWork = hasAnyInput(type) && !tankFull;

        if (canWork) {
            if (this.lit) {
                // While actively working, keep ignition bar pinned at full 30s
                this.fuelTicks = COKE_OVEN_BURN_TICKS;
                this.maxFuelTicks = COKE_OVEN_BURN_TICKS;
            } else {
                // Cold furnace -> requires ignition item
                ItemStack aux = this.itemStorage.getStackInSlot(SLOT_FUEL);
                if (com.grittycraft.station.SimpleFurnaceBlockEntity.isAuxItem(aux)) {
                    if (aux.isDamageableItem()) {
                        aux.setDamageValue(aux.getDamageValue() + 1);
                        if (aux.getDamageValue() >= aux.getMaxDamage()) {
                            aux = ItemStack.EMPTY;
                        }
                    } else {
                        aux.shrink(1);
                    }
                    this.itemStorage.setStackInSlot(SLOT_FUEL, aux);
                    level.playSound(null, pos, net.minecraft.sounds.SoundEvents.FLINTANDSTEEL_USE,
                            net.minecraft.sounds.SoundSource.BLOCKS, 0.75F, 1.0F);
                    this.lit = true;
                    this.fuelTicks = COKE_OVEN_BURN_TICKS;
                    this.maxFuelTicks = COKE_OVEN_BURN_TICKS;
                    this.setChanged();
                }
            }
        } else {
            // Not working (no input or creosote tank full) -> burn timer decays toward 0
            if (this.fuelTicks > 0) {
                this.fuelTicks--;
                this.setChanged();
            } else if (this.lit) {
                this.lit = false;
                this.setChanged();
            }
        }

        boolean isLitNow = this.fuelTicks > 0;
        BlockState curState = level.getBlockState(pos);
        if (curState.hasProperty(MultiblockControllerBlock.LIT) && curState.getValue(MultiblockControllerBlock.LIT) != isLitNow) {
            level.setBlock(pos, curState.setValue(MultiblockControllerBlock.LIT, isLitNow), Block.UPDATE_ALL);
        }

        if (canWork && this.lit) {
            if (level instanceof ServerLevel sl && level.getGameTime() % 20 == 0) {
                sl.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 2.2, pos.getZ() + 0.5,
                        2, 0.25, 0.12, 0.25, 0.01);
            }
            int nextCreosote = MultiblockSmeltingHelper.tickCokeOven(
                    level, pos, type, this.itemStorage, this.slotProgress, this.creosoteMb);
            if (nextCreosote != this.creosoteMb) {
                this.creosoteMb = nextCreosote;
            }
            this.setChanged();
        } else {
            int nextCreosote = MultiblockSmeltingHelper.tryFillCreosoteBucket(
                    level, pos, this.itemStorage, this.creosoteMb);
            if (nextCreosote != this.creosoteMb) {
                this.creosoteMb = nextCreosote;
                this.setChanged();
            }
        }
    }

    private void tickBrickKiln(Level level, BlockPos pos, MultiblockFurnaceType type) {
        if (MultiblockSmeltingHelper.tickBrickKiln(level, pos, type, this.itemStorage, this.slotProgress, this.heat)) {
            this.setChanged();
        }
    }

    private void tickMoltenFurnace(Level level, BlockPos pos, MultiblockFurnaceType type) {
        this.fluxCharge = MultiblockSmeltingHelper.tickMoltenFurnace(
                level, pos, type, this.itemStorage, this.moltenBuffer,
                this.slotProgress, this.heat, this.fluxCharge, this::setChanged
        );
    }

    public void openFurnaceGui(ServerPlayer player) {
        if (!this.formed) {
            reportStatus(player);
            return;
        }
        player.openMenu(this, this.worldPosition);
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(getFurnaceType().displayName);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MultiblockFurnaceMenu(containerId, playerInventory, this);
    }

    private static int fuelValueOf(ItemStack stack) {
        return MultiblockSmeltingHelper.fuelValueOf(stack);
    }

    private static int fluxValueOf(ItemStack stack) {
        return MultiblockSmeltingHelper.fluxValueOf(stack);
    }

    public void reportStatus(ServerPlayer player) {
        if (this.level == null) {
            return;
        }
        if (this.formed) {
            openFurnaceGui(player);
            return;
        }
        MultiblockStructureHelper.reportUnformedStatus(
                this.level, this.worldPosition, this.getBlockState().getBlock(), this.getFacing(), player
        );
    }

    public boolean formIfValid() {
        return formIfValid(null);
    }

    public boolean formIfValid(@Nullable String preferredPatternId) {
        if (this.level == null || this.level.isClientSide || this.formed) {
            return this.formed;
        }
        String patternId = MultiblockStructureHelper.tryFormPreferred(
                this.level, this.worldPosition, this.getBlockState().getBlock(),
                this.getFacing(), preferredPatternId, this.shellPositions, null
        );
        if (patternId != null) {
            markFormed(patternId);
            return true;
        }
        return false;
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
        String patternId = MultiblockStructureHelper.tryFormWithFeedback(
                this.level, this.worldPosition, this.getBlockState().getBlock(),
                this.getFacing(), this.shellPositions, player
        );
        if (patternId != null) {
            markFormed(patternId);
        }
    }

    private void markFormed(String patternId) {
        this.formed = true;
        this.formedPatternId = patternId;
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
        this.formed = false;
        this.formedPatternId = "";
        MultiblockStructureHelper.restoreShells(this.level, this.shellPositions, skipPos);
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
        tag.putString("FormedPattern", this.formedPatternId);
        tag.putInt("FuelTicks", this.fuelTicks);
        tag.putInt("MaxFuelTicks", this.maxFuelTicks);
        tag.putInt("Heat", this.heat);
        tag.putInt("FluxCharge", this.fluxCharge);
        tag.putInt("CreosoteMb", this.creosoteMb);
        tag.putBoolean("Lit", this.lit);
        tag.putIntArray("SlotProgress", this.slotProgress);
        this.energyStorage.save(tag);
        this.moltenBuffer.save(tag, registries);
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
        this.formedPatternId = tag.getString("FormedPattern");
        this.fuelTicks = tag.getInt("FuelTicks");
        this.maxFuelTicks = Math.max(1, tag.contains("MaxFuelTicks") ? tag.getInt("MaxFuelTicks") : 1600);
        this.heat = tag.contains("Heat") ? tag.getInt("Heat") : AMBIENT_HEAT;
        this.fluxCharge = tag.getInt("FluxCharge");
        this.creosoteMb = tag.getInt("CreosoteMb");
        this.lit = tag.getBoolean("Lit");
        if (tag.contains("SlotProgress")) {
            int[] arr = tag.getIntArray("SlotProgress");
            System.arraycopy(arr, 0, this.slotProgress, 0, Math.min(arr.length, this.slotProgress.length));
        }
        this.energyStorage.load(tag);
        this.moltenBuffer.load(tag, registries);
        if (tag.contains("Items")) {
            this.itemStorage.deserializeNBT(registries, tag.getCompound("Items"));
            // Guard against older saves where ItemStackHandler serialized a smaller Size (e.g. 4 -> 18)
            if (this.itemStorage.getSlots() < TOTAL_SLOTS) {
                int oldCount = this.itemStorage.getSlots();
                ItemStack[] saved = new ItemStack[oldCount];
                for (int i = 0; i < oldCount; i++) {
                    saved[i] = this.itemStorage.getStackInSlot(i).copy();
                }
                this.itemStorage.setSize(TOTAL_SLOTS);
                for (int i = 0; i < oldCount; i++) {
                    this.itemStorage.setStackInSlot(i, saved[i]);
                }
            }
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
        tag.putString("FormedPattern", this.formedPatternId);
        this.moltenBuffer.save(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
