package com.grittycraft.multiblock;

import com.grittycraft.registry.GrittyMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * ContainerMenu for all 4 multiblock furnaces (Brick Kiln, Obsidian Furnace, Blast Furnace, Adv Blast Furnace).
 * Enforces single-mineral ore input locking (no alloying allowed).
 */
public class MultiblockFurnaceMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 24;

    private final MultiblockControllerBlockEntity controller;
    private final MultiblockFurnaceType furnaceType;
    private final ContainerData data;
    private final int machineSlotCount;

    public MultiblockFurnaceMenu(int containerId, Inventory playerInv, BlockPos pos) {
        this(containerId, playerInv, findController(playerInv, pos));
    }

    public MultiblockFurnaceMenu(int containerId, Inventory playerInv, MultiblockControllerBlockEntity controller) {
        super(GrittyMenus.MULTIBLOCK_FURNACE.get(), containerId);
        this.controller = controller;
        this.furnaceType = controller.getFurnaceType();
        this.data = controller.getMenuData();

        IItemHandler handler = controller.itemStorage();

        // 1. Ore / input slots (0..oreSlots.length-1) — locked to a single mineral type!
        for (int i = 0; i < this.furnaceType.oreSlots.length; i++) {
            int[] xy = this.furnaceType.oreSlots[i];
            this.addSlot(new SlotItemHandler(handler, i, xy[0], xy[1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return controller.canAcceptOreInput(stack);
                }
            });
        }

        // 2. Fuel / ignition slot (slot index 12 in handler)
        this.addSlot(new SlotItemHandler(handler, MultiblockControllerBlockEntity.SLOT_FUEL,
                this.furnaceType.fuelX, this.furnaceType.fuelY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (furnaceType == MultiblockFurnaceType.COKE_OVEN) {
                    return com.grittycraft.station.SimpleFurnaceBlockEntity.isAuxItem(stack);
                }
                return MultiblockControllerBlockEntity.isFuelItem(stack);
            }
        });

        // 3. Flux slot (slot index 13 in handler, if supported)
        if (this.furnaceType.hasFlux()) {
            this.addSlot(new SlotItemHandler(handler, MultiblockControllerBlockEntity.SLOT_FLUX,
                    this.furnaceType.fluxX, this.furnaceType.fluxY) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return MultiblockControllerBlockEntity.isFluxItem(stack);
                }
            });
        }

        // 4. Solid output slots (slot indices 14..15, Brick Kiln only)
        for (int i = 0; i < this.furnaceType.outputSlots.length; i++) {
            int[] xy = this.furnaceType.outputSlots[i];
            this.addSlot(new SlotItemHandler(handler, MultiblockControllerBlockEntity.SLOT_OUTPUT_START + i, xy[0], xy[1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }

        // 5. Slag / bucket byproduct slots (slot indices 16..17)
        for (int i = 0; i < this.furnaceType.slagSlots.length; i++) {
            int[] xy = this.furnaceType.slagSlots[i];
            this.addSlot(new SlotItemHandler(handler, MultiblockControllerBlockEntity.SLOT_SLAG_START + i, xy[0], xy[1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return furnaceType == MultiblockFurnaceType.COKE_OVEN
                            && MultiblockSmeltingHelper.isEmptyBucket(stack);
                }
            });
        }

        this.machineSlotCount = this.slots.size();

        // 6. Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9,
                        this.furnaceType.invX + col * 18, this.furnaceType.invY + row * 18));
            }
        }
        // 7. Player hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, this.furnaceType.invX + col * 18, this.furnaceType.hotbarY));
        }

        this.addDataSlots(this.data);
    }

    private static MultiblockControllerBlockEntity findController(Inventory playerInv, BlockPos pos) {
        if (playerInv.player.level().getBlockEntity(pos) instanceof MultiblockControllerBlockEntity ctrl) {
            return ctrl;
        }
        return new MultiblockControllerBlockEntity(pos, playerInv.player.level().getBlockState(pos));
    }

    public MultiblockFurnaceType getFurnaceType() {
        return this.furnaceType;
    }

    public MultiblockControllerBlockEntity getController() {
        return this.controller;
    }

    public int getHeat() {
        return this.data.get(0);
    }

    public int getMaxHeat() {
        return Math.max(1, this.data.get(1));
    }

    public int getFuelTicks() {
        return this.data.get(2);
    }

    public int getMaxFuelTicks() {
        return Math.max(1, this.data.get(3));
    }

    public int getFluxCharge() {
        return this.data.get(4);
    }

    public int getMaxFluxCharge() {
        return Math.max(1, this.data.get(5));
    }

    public int getEnergyStored() {
        return this.data.get(6) * 100;
    }

    public int getMaxEnergyStored() {
        return Math.max(1, this.data.get(7) * 100);
    }

    public int getTankAmount() {
        return this.data.get(8);
    }

    public int getTankCapacity() {
        return Math.max(1, this.data.get(9));
    }

    /** Returns ARGB color of the single molten metal currently in the tank (0 if empty). */
    public int getTankColor() {
        int hi = this.data.get(10) & 0xFFFF;
        int lo = this.data.get(11) & 0xFFFF;
        return (hi << 16) | lo;
    }

    /** Returns 0..100 smelt progress percentage for ore slot {@code idx}. */
    public int getSlotProgressPercent(int idx) {
        if (idx < 0 || idx >= 12) return 0;
        return Math.max(0, Math.min(100, this.data.get(12 + idx)));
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
            // Try fuel/flux first if matching, then ore slots
            if (!this.moveItemStackTo(stack, 0, this.machineSlotCount, false)) {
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
        return this.controller != null
                && !this.controller.isRemoved()
                && this.controller.isFormed()
                && player.distanceToSqr(Vec3.atCenterOf(this.controller.getBlockPos())) <= 100.0D;
    }
}
