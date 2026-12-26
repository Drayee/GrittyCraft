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
 * Menu aligned to {@code textures/gui/gui_seed_extractor.png} (176x166).
 * Input: (44, 34), Outputs: (109, 24), (109, 46), Arrow: (74, 35, 22x15).
 */
public class SeedExtractorMenu extends AbstractContainerMenu {
    private final SeedExtractorBlockEntity be;
    private final ContainerData data;

    public SeedExtractorMenu(int id, Inventory inv, BlockPos pos) {
        this(id, inv, findBE(inv, pos));
    }

    public SeedExtractorMenu(int id, Inventory inv, SeedExtractorBlockEntity be) {
        super(GrittyMenus.SEED_EXTRACTOR.get(), id);
        this.be = be;
        this.data = be != null ? be.getData() : new SimpleContainerData(2);

        addSlot(new SlotItemHandler(be.getItems(), SeedExtractorBlockEntity.INPUT_SLOT, 44, 34));
        addSlot(new SlotItemHandler(be.getItems(), SeedExtractorBlockEntity.OUT_PRIMARY, 109, 24) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addSlot(new SlotItemHandler(be.getItems(), SeedExtractorBlockEntity.OUT_SECONDARY, 109, 46) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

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

    private static SeedExtractorBlockEntity findBE(Inventory inv, BlockPos pos) {
        if (inv.player.level().getBlockEntity(pos) instanceof SeedExtractorBlockEntity se) {
            return se;
        }
        return new SeedExtractorBlockEntity(pos, inv.player.level().getBlockState(pos));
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
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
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
