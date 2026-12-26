package com.grittycraft.menu;

import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyMenus;
import com.grittycraft.station.TableClusterHelper;
import com.grittycraft.workbench.WorkbenchConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.List;

public class WorkbenchMenu extends AbstractContainerMenu {
    public static final int GRID_SIZE = WorkbenchConfig.GRID_SIZE;

    // Compact Vanilla+ layout with dedicated top row for aux materials (left) & tools (right)
    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 196;

    public static final int TOP_ROW_Y = 18;
    public static final int AUX_START_X = 12;
    public static final int TOOL_RIGHT_EDGE_X = 164;

    public static final int GRID_X = 24;
    public static final int GRID_Y = 46;
    public static final int ARROW_X = 92;
    public static final int ARROW_Y = 66;
    public static final int OUTPUT_X = 128;
    public static final int OUTPUT_Y = 64;

    public static final int INV_X = 8;
    public static final int INV_Y = 114;
    public static final int HOTBAR_Y = 172;

    private final DirtWorkbenchBlockEntity workbench;
    private final WorkbenchConfig config;
    private final int auxMenuStart;
    private final int toolMenuStart;
    private final int outputMenuSlotIndex;
    private final int playerInvStart;
    private final int playerInvEnd;
    private final int linkedStorageStart;
    private final int linkedStorageEnd;
    private final List<BlockPos> clusterStations;
    private final int toolStartX;

    public WorkbenchMenu(int containerId, Inventory inventory, DirtWorkbenchBlockEntity workbench) {
        super(GrittyMenus.WORKBENCH.get(), containerId);
        this.workbench = workbench;
        this.config = workbench.getConfig();
        workbench.setOwner(inventory.player);

        int auxCount = this.config.materialSlots();
        int toolCount = this.config.toolSlots();
        this.toolStartX = TOOL_RIGHT_EDGE_X - toolCount * 18;

        // 1. Crafting grid sized by workbench tier (2x2 for tier 1/2, 3x3 for tier 3+)
        int gridSize = this.config.gridSize();
        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                int index = col + row * gridSize;
                this.addSlot(new ActiveSlot(workbench, index, GRID_X + col * 18, GRID_Y + row * 18));
            }
        }

        // 2. Top-left horizontal auxiliary material slots (rope, glue, etc.)
        this.auxMenuStart = gridSize * gridSize;
        for (int i = 0; i < auxCount; i++) {
            this.addSlot(new ActiveSlot(workbench, DirtWorkbenchBlockEntity.AUX_START + i,
                    AUX_START_X + i * 18, TOP_ROW_Y));
        }

        // 3. Top-right horizontal tool slots
        this.toolMenuStart = this.auxMenuStart + auxCount;
        for (int i = 0; i < toolCount; i++) {
            this.addSlot(new ActiveSlot(workbench, DirtWorkbenchBlockEntity.TOOL_START + i,
                    this.toolStartX + i * 18, TOP_ROW_Y));
        }

        // 4. Output slot
        this.outputMenuSlotIndex = this.toolMenuStart + toolCount;
        this.addSlot(new OutputSlot(workbench, DirtWorkbenchBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y));

        this.playerInvStart = this.outputMenuSlotIndex + 1;

        // 5. Player inventory (standard 9x3 + 9x1 hotbar)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, INV_X + col * 18, HOTBAR_Y));
        }
        this.playerInvEnd = this.playerInvStart + 36;

        // 6. Real interactive slots for all active storage slots in connected tables/work tables
        TableClusterHelper.ClusterInfo cluster = TableClusterHelper.collectCluster(
                workbench.getLevel(), workbench.getBlockPos());
        this.clusterStations = cluster.stations();
        this.linkedStorageStart = this.playerInvEnd;
        for (TableClusterHelper.LinkedSlotRef ref : cluster.linkedSlots()) {
            this.addSlot(new LinkedStorageSlot(ref.storage().getItems(), ref.slotIndex()));
        }
        this.linkedStorageEnd = this.slots.size();

        this.addDataSlots(workbench.getData());
    }

    public WorkbenchMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, findWorkbench(inventory, pos));
    }

    private static DirtWorkbenchBlockEntity findWorkbench(Inventory inventory, BlockPos pos) {
        if (inventory.player.level().getBlockEntity(pos) instanceof DirtWorkbenchBlockEntity workbench) {
            return workbench;
        }
        BlockState state = inventory.player.level().getBlockState(pos);
        if (state.isAir()) {
            state = GrittyBlocks.DIRT_WORKBENCH.get().defaultBlockState();
        }
        return new DirtWorkbenchBlockEntity(pos, state);
    }

    public DirtWorkbenchBlockEntity getWorkbench() {
        return this.workbench;
    }

    public WorkbenchConfig getConfig() {
        return this.config;
    }

    public int getGridSize() {
        return this.config.gridSize();
    }

    public int getAuxMenuStart() {
        return this.auxMenuStart;
    }

    public int getToolMenuStart() {
        return this.toolMenuStart;
    }

    public int getToolStartX() {
        return this.toolStartX;
    }

    public int getOutputMenuSlotIndex() {
        return this.outputMenuSlotIndex;
    }

    public boolean isActive() {
        return this.workbench.isActive();
    }

    public int getProgress() {
        return this.workbench.getProgress();
    }

    public int getTotalTime() {
        return this.workbench.getTotalTime();
    }

    public boolean isPoweredMachine() {
        if (this.workbench.getBlockState().getBlock() instanceof com.grittycraft.workbench.WorkbenchStationBlock station) {
            return station.archetype() == com.grittycraft.workbench.WorkbenchArchetype.BASIC_MACHINE
                    || station.archetype() == com.grittycraft.workbench.WorkbenchArchetype.ALLOY_MACHINE;
        }
        return false;
    }

    public int getEnergyStored() {
        return this.workbench.getEnergyStoredForSync();
    }

    public int getMaxEnergyStored() {
        return this.workbench.getMaxEnergyForSync();
    }

    public int getLinkedStorageStart() {
        return this.linkedStorageStart;
    }

    public int getLinkedStorageEnd() {
        return this.linkedStorageEnd;
    }

    public int getLinkedStorageCount() {
        return Math.max(0, this.linkedStorageEnd - this.linkedStorageStart);
    }

    public List<BlockPos> getClusterStations() {
        return this.clusterStations;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.isActive()) {
            return false;
        }
        if (id >= 0 && id < this.clusterStations.size() && player instanceof ServerPlayer serverPlayer) {
            BlockPos targetPos = this.clusterStations.get(id);
            if (!targetPos.equals(this.workbench.getBlockPos()) && player.level().isLoaded(targetPos)) {
                BlockState targetState = player.level().getBlockState(targetPos);
                BlockEntity be = player.level().getBlockEntity(targetPos);
                MenuProvider provider = be instanceof MenuProvider mp ? mp : targetState.getMenuProvider(player.level(), targetPos);
                if (provider != null) {
                    if (be instanceof com.grittycraft.station.TableStorageBlockEntity storage && !storage.canOpenGui()) {
                        return false;
                    }
                    serverPlayer.openMenu(provider, targetPos);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId == this.outputMenuSlotIndex && this.workbench.isActive()) {
            if (!player.level().isClientSide) {
                this.workbench.cancelCrafting();
            }
            return;
        }
        if (slotId == this.outputMenuSlotIndex
                && !this.workbench.isActive()
                && this.workbench.getItem(DirtWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty()) {
            if (!player.level().isClientSide && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE)) {
                this.workbench.requestCraft(player, clickType == ClickType.QUICK_MOVE);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < this.playerInvStart) {
            if (!this.moveItemStackTo(stack, this.playerInvStart, this.playerInvEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= this.linkedStorageStart) {
            if (!this.moveItemStackTo(stack, this.playerInvStart, this.playerInvEnd, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Try crafting grid / aux / tools first, then linked tables
            if (!this.moveItemStackTo(stack, 0, this.outputMenuSlotIndex, false)) {
                if (this.linkedStorageEnd <= this.linkedStorageStart
                        || !this.moveItemStackTo(stack, this.linkedStorageStart, this.linkedStorageEnd, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.workbench.stillValid(player)
                && player.distanceToSqr(Vec3.atCenterOf(this.workbench.getBlockPos())) <= 64.0D;
    }

    private final class ActiveSlot extends Slot {
        private ActiveSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !WorkbenchMenu.this.workbench.isActive();
        }

        @Override
        public boolean mayPickup(Player player) {
            return !WorkbenchMenu.this.workbench.isActive();
        }
    }

    private final class OutputSlot extends Slot {
        private OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !WorkbenchMenu.this.workbench.isActive();
        }
    }

    /**
     * Real server-synced slot backed by an adjacent table/work table. Marked inactive
     * so vanilla {@code AbstractContainerScreen} skips drawing/hit-testing it at (-9999,-9999);
     * {@link WorkbenchLinkedPanels} renders it in the scrollable viewport and forwards clicks.
     */
    private static final class LinkedStorageSlot extends SlotItemHandler {
        private LinkedStorageSlot(IItemHandler itemHandler, int index) {
            super(itemHandler, index, -9999, -9999);
        }

        @Override
        public boolean isActive() {
            return false;
        }
    }
}
