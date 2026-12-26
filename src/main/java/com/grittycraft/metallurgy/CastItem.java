package com.grittycraft.metallurgy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Reusable permanent brass mold placed onto a {@link CastingBlock} table.
 */
public class CastItem extends Item {
    private final String formKey;

    public CastItem(String formKey, Properties properties) {
        super(properties);
        this.formKey = formKey;
    }

    public String formKey() {
        return this.formKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int mb = MoltenMetalCatalog.requiredMbForForm(null, this.formKey);
        tooltip.add(Component.literal("需要熔融金属: " + mb + " mB").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("右键放置于浇筑台使用").withStyle(ChatFormatting.DARK_GRAY));
    }
}
