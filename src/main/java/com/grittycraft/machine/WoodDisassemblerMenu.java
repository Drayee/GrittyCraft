package com.grittycraft.machine;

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
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Menu aligned to {@code textures/gui/gui_wood_disassembler.png} (176x166).
 * Input: (30, 35), Arrow: (58, 35, 22x15), 3x3 Outputs: (92, 17) step 18px.
 */
public class WoodDisassemblerMenu extends AbstractContainerMenu {
    private final WoodDisassemblerBlockEntity be;
    private final ContainerData data;

    public WoodDisassemblerMenu(int id, Inventory inv, BlockPos pos) {
        this(id, inv, findBE(inv, pos));
    }

    public WoodDisassemblerMenu(int id, Inventory inv, WoodDisassemblerBlockEntity be) {
        super(GrittyMenus.WOOD_DISASSEMBLER.get(), id);
        this.be = be;
        this.data = be != null ? be.getData() : new SimpleContainerData(2);

        addSlot(new SlotItemHandler(be.getItems(), WoodDisassemblerBlockEntity.INPUT_SLOT, 30, 35));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int slotIdx = WoodDisassemblerBlockEntity.OUT_START + row * 3 + col;
                addSlot(new SlotItemHandler(be.getItems(), slotIdx, 92 + col * 18, 17 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
        addDataSlots(this.data);
    }

    private static WoodDisassemblerBlockEntity findBE(Inventory inv, BlockPos pos) {
        if (inv.player.level().getBlockEntity(pos) instanceof WoodDisassemblerBlockEntity wd) {
            return wd;
        }
        return new WoodDisassemblerBlockEntity(pos, inv.player.level().getBlockState(pos));
    }

    public float getProgressRatio() {
        int total = Math.max(1, data.get(1));
        return Math.min(1.0F, Math.max(0.0F, data.get(0) / (float) total));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < WoodDisassemblerBlockEntity.TOTAL_SLOTS) {
            if (!moveItemStackTo(stack, WoodDisassemblerBlockEntity.TOTAL_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return be != null && player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 64.0D;
    }
}
