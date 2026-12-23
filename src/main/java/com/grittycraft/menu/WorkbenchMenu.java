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
    public static final int TOOL_START = GRID_SIZE;

    // Compact vanilla crafting-table geometry (176x166)
    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 166;
    public static final int GRID_X = 16;
    public static final int GRID_Y = 17;
    public static final int OUTPUT_Y = 35;

    private final DirtWorkbenchBlockEntity workbench;
    private final WorkbenchConfig config;
    private final int outputMenuSlotIndex;
    private final int playerInvStart;
    private final int playerInvEnd;
    private final int toolX;
    private final int arrowX;
    private final int outputX;

    public WorkbenchMenu(int containerId, Inventory inventory, DirtWorkbenchBlockEntity workbench) {
        super(GrittyMenus.WORKBENCH.get(), containerId);
        this.workbench = workbench;
        this.config = workbench.getConfig();

        int toolCount = this.config.toolSlots();
        int toolCols = toolCount == 0 ? 0 : (toolCount <= 3 ? 1 : 2);
        if (toolCols == 0) {
            this.toolX = 0;
            this.arrowX = 86;
            this.outputX = 128;
        } else if (toolCols == 1) {
            this.toolX = 80;
            this.arrowX = 106;
            this.outputX = 138;
        } else {
            this.toolX = 78;
            this.arrowX = 119;
            this.outputX = 147;
        }

        // 3x3 material grid (only first config.materialSlots() from top-left are enabled)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int index = col + row * 3;
                boolean enabled = this.config.isMaterialSlotEnabled(index);
                this.addSlot(new MaterialSlot(workbench, index, GRID_X + col * 18, GRID_Y + row * 18, enabled));
            }
        }

        // Configurable tool slots on the right side of the 3x3 grid
        for (int i = 0; i < toolCount; i++) {
            int col = i / 3;
            int row = i % 3;
            this.addSlot(new ToolSlot(workbench, DirtWorkbenchBlockEntity.TOOL_START + i,
                    this.toolX + col * 18, GRID_Y + row * 18));
        }

        // Output slot
        this.outputMenuSlotIndex = GRID_SIZE + toolCount;
        this.addSlot(new OutputSlot(workbench, DirtWorkbenchBlockEntity.OUTPUT_SLOT, this.outputX, OUTPUT_Y));

        this.playerInvStart = this.outputMenuSlotIndex + 1;

        // Player inventory (standard vanilla coordinates)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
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
        // Use the actual block state at pos so client fallback renders the exact configured slot count.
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

    public int getOutputMenuSlotIndex() {
        return this.outputMenuSlotIndex;
    }

    public int getToolX() {
        return this.toolX;
    }

    public int getArrowX() {
        return this.arrowX;
    }

    public int getOutputX() {
        return this.outputX;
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
        return this.workbench instanceof com.grittycraft.workbench.AlloyWorkbenchBlockEntity;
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
            int enabledMat = this.config.materialSlots();
            boolean moved = false;
            if (enabledMat > 0) {
                moved = this.moveItemStackTo(stack, 0, enabledMat, false);
            }
            if (!moved && this.config.toolSlots() > 0) {
                moved = this.moveItemStackTo(stack, GRID_SIZE, GRID_SIZE + this.config.toolSlots(), false);
            }
            if (!moved) {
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

    private final class MaterialSlot extends Slot {
        private final boolean enabled;

        private MaterialSlot(Container container, int slot, int x, int y, boolean enabled) {
            super(container, slot, x, y);
            this.enabled = enabled;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.enabled && !WorkbenchMenu.this.workbench.isActive();
        }

        @Override
        public boolean mayPickup(Player player) {
            return this.enabled && !WorkbenchMenu.this.workbench.isActive();
        }
    }

    private final class ToolSlot extends Slot {
        private ToolSlot(Container container, int slot, int x, int y) {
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
