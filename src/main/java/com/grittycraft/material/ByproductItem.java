package com.grittycraft.material;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A by-product item for an element that has no dedicated ore vein yet (cobalt, molybdenum,
 * vanadium, magnesium, antimony, bismuth, cadmium, niobium). The tooltip names the ore vein
 * it is associated with.
 */
public class ByproductItem extends Item {
    private final String key;

    public ByproductItem(String key, Properties properties) {
        super(properties);
        this.key = key;
    }

    public String key() {
        return this.key;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.grittycraft.byproduct." + this.key);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.grittycraft.byproduct.source",
                        Component.translatable("byproduct.grittycraft." + this.key + ".source"))
                .withStyle(ChatFormatting.GRAY));
    }
}
