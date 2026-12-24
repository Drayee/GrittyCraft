package com.grittycraft.tool;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A tool handle item. Following Tinkers' Construct's part design, there is one item per handle kind
 * and the material is stored on the item stack via {@link ModularToolData#HANDLE_MATERIAL}.
 * A missing component means branch material.
 */
public class HandleItem extends Item {
    private final HandleType handleType;

    public HandleItem(HandleType handleType, Item.Properties properties) {
        super(properties);
        this.handleType = handleType;
    }

    public HandleType handleType() {
        return this.handleType;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Handles.getDisplayName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Handles.appendTooltips(stack, tooltip);
    }
}
