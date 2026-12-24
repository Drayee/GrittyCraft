package com.grittycraft.menu;

import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyMenus;
import com.grittycraft.workbench.WorkbenchConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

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
        } else {
            // Try 3x3 crafting grid first, then aux materials, then tools
            if (!this.moveItemStackTo(stack, 0, this.outputMenuSlotIndex, false)) {
                return ItemStack.EMPTY;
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
}
