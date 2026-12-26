package com.grittycraft.station;

import com.grittycraft.registry.GrittyMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * ContainerMenu for all 6 primitive single-block furnaces.
 */
public class SimpleFurnaceMenu extends AbstractContainerMenu {
    private final SimpleFurnaceBlockEntity furnace;
    private final SimpleFurnaceType type;
    private final ContainerData data;
    private final int machineSlotCount;

    public SimpleFurnaceMenu(int containerId, Inventory playerInv, BlockPos pos) {
        this(containerId, playerInv, findFurnace(playerInv, pos));
    }

    public SimpleFurnaceMenu(int containerId, Inventory playerInv, SimpleFurnaceBlockEntity furnace) {
        super(GrittyMenus.SIMPLE_FURNACE.get(), containerId);
        this.furnace = furnace;
        this.type = furnace.getFurnaceType();
        this.data = furnace.getData();

        IItemHandler handler = furnace.itemStorage();

        // Input slots (parallel smelting, restricted to same item type)
        for (int i = 0; i < this.type.inputSlots.length; i++) {
            int[] xy = this.type.inputSlots[i];
            this.addSlot(new SlotItemHandler(handler, i, xy[0], xy[1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return SimpleFurnaceMenu.this.furnace.canAcceptSameInput(stack);
                }
            });
        }
        // Fuel slot
        this.addSlot(new SlotItemHandler(handler, SimpleFurnaceBlockEntity.SLOT_FUEL, this.type.fuelX, this.type.fuelY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SimpleFurnaceBlockEntity.fuelBurnTime(stack) > 0;
            }
        });
        // Aux / ignition slot
        this.addSlot(new SlotItemHandler(handler, SimpleFurnaceBlockEntity.SLOT_AUX, this.type.auxX, this.type.auxY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SimpleFurnaceBlockEntity.isAuxItem(stack);
            }
        });
        // Output slot (Tier 3 furnaces accept an empty bucket here for molten metal smelting)
        this.addSlot(new SlotItemHandler(handler, SimpleFurnaceBlockEntity.SLOT_OUTPUT,
                SimpleFurnaceType.OUTPUT_X, SimpleFurnaceType.OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SimpleFurnaceMenu.this.type.canSmeltMolten() && stack.is(net.minecraft.world.item.Items.BUCKET);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                if (!player.level().isClientSide && !stack.is(net.minecraft.world.item.Items.BUCKET)) {
                    SimpleFurnaceMenu.this.furnace.awardStoredExperience(player);
                }
                super.onTake(player, stack);
            }
        });

        this.machineSlotCount = this.slots.size();

        // Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9,
                        SimpleFurnaceType.INV_X + col * 18, SimpleFurnaceType.INV_Y + row * 18));
            }
        }
        // Player hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col,
                    SimpleFurnaceType.INV_X + col * 18, SimpleFurnaceType.HOTBAR_Y));
        }

        this.addDataSlots(this.data);
    }

    private static SimpleFurnaceBlockEntity findFurnace(Inventory playerInv, BlockPos pos) {
        if (playerInv.player.level().getBlockEntity(pos) instanceof SimpleFurnaceBlockEntity f) {
            return f;
        }
        return new SimpleFurnaceBlockEntity(pos, playerInv.player.level().getBlockState(pos));
    }

    public SimpleFurnaceType getFurnaceType() {
        return this.type;
    }

    public int getBurnTime() {
        return this.data.get(0);
    }

    public int getBurnDuration() {
        return Math.max(1, this.data.get(1));
    }

    public int getCookTotal() {
        return Math.max(1, this.data.get(2));
    }

    public int getSlotProgress(int idx) {
        if (idx < 0 || idx >= SimpleFurnaceBlockEntity.SLOT_INPUT_COUNT) return 0;
        return this.data.get(3 + idx);
    }

    public int getCookProgress() {
        int max = 0;
        for (int i = 0; i < this.type.inputSlots.length; i++) {
            max = Math.max(max, getSlotProgress(i));
        }
        return max;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < this.machineSlotCount) {
            if (!this.moveItemStackTo(stack, this.machineSlotCount, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (this.type.canSmeltMolten() && stack.is(net.minecraft.world.item.Items.BUCKET)) {
                int outIdx = this.type.inputSlots.length + 2;
                if (!this.moveItemStackTo(stack, outIdx, outIdx + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (SimpleFurnaceBlockEntity.isAuxItem(stack)) {
                int auxIdx = this.type.inputSlots.length + 1;
                if (!this.moveItemStackTo(stack, auxIdx, auxIdx + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (SimpleFurnaceBlockEntity.fuelBurnTime(stack) > 0) {
                int fuelIdx = this.type.inputSlots.length;
                if (!this.moveItemStackTo(stack, fuelIdx, fuelIdx + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, this.type.inputSlots.length, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.furnace != null
                && !this.furnace.isRemoved()
                && player.distanceToSqr(Vec3.atCenterOf(this.furnace.getBlockPos())) <= 64.0D;
    }
}
