package com.grittycraft.tool;

import com.grittycraft.item.GrittyTiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ModularPickaxeItem extends PickaxeItem implements ModularToolItem {
    private final ToolType toolType;

    public ModularPickaxeItem(ToolType toolType, Item.Properties properties) {
        super(GrittyTiers.FLINT, properties);
        this.toolType = toolType;
    }

    @Override
    public ToolType toolType() {
        return this.toolType;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return ModularToolItem.isValidRepairItem(toRepair, repair);
    }

    @Override
    public Component getName(ItemStack stack) {
        return ModularToolItem.getDisplayName(stack, this.toolType);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        ModularToolItem.appendPartTooltips(stack, this.toolType, tooltip, flag);
    }
}
