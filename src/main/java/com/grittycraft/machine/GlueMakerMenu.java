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
 * Menu aligned to {@code textures/gui/gui_glue_maker.png} (256x256 atlas, main 176x166).
 * Tank (14,20,16x52), Bucket (38,54), Ingredients (38,22)&(58,22), Stir (58,54), Out (124,36).
 */
public class GlueMakerMenu extends AbstractContainerMenu {
    private final GlueMakerBlockEntity be;
    private final ContainerData data;

    public GlueMakerMenu(int id, Inventory inv, BlockPos pos) {
        this(id, inv, findBE(inv, pos));
    }

    public GlueMakerMenu(int id, Inventory inv, GlueMakerBlockEntity be) {
        super(GrittyMenus.GLUE_MAKER.get(), id);
        this.be = be;
        this.data = be != null ? be.getData() : new SimpleContainerData(3);

        addSlot(new SlotItemHandler(be.getItems(), GlueMakerBlockEntity.ING_0, 38, 22));
        addSlot(new SlotItemHandler(be.getItems(), GlueMakerBlockEntity.ING_1, 58, 22));
        addSlot(new SlotItemHandler(be.getItems(), GlueMakerBlockEntity.BUCKET_SLOT, 38, 54));
        addSlot(new SlotItemHandler(be.getItems(), GlueMakerBlockEntity.STIR_SLOT, 58, 54));
        addSlot(new SlotItemHandler(be.getItems(), GlueMakerBlockEntity.OUTPUT_SLOT, 124, 36) {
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

    private static GlueMakerBlockEntity findBE(Inventory inv, BlockPos pos) {
        if (inv.player.level().getBlockEntity(pos) instanceof GlueMakerBlockEntity gm) {
            return gm;
        }
        return new GlueMakerBlockEntity(pos, inv.player.level().getBlockState(pos));
    }

    public int getWaterMb() {
        return data.get(0);
    }

    public float getProgressRatio() {
        return Math.min(1.0F, Math.max(0.0F, data.get(1) / (float) GlueMakerBlockEntity.COOK_TIME));
    }

    public boolean isCooking() {
        return data.get(2) == 1;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 5) {
            if (!moveItemStackTo(stack, 5, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 4, false)) {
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
