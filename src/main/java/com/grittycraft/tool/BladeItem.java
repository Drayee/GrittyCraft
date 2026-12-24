package com.grittycraft.tool;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A tool blade item. Following Tinkers' Construct's part design, there is one item per blade type
 * (axe/shovel/spear/dagger) and the material is stored on the item stack via
 * {@link ModularToolData#BLADE_MATERIAL}. A missing component means flint.
 */
public class BladeItem extends Item {
    private final ToolType bladeType;

    public BladeItem(ToolType bladeType, Item.Properties properties) {
        super(properties);
        this.bladeType = bladeType;
    }

    public ToolType bladeType() {
        return this.bladeType;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Blades.getDisplayName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Blades.appendTooltips(stack, tooltip);
    }
}
