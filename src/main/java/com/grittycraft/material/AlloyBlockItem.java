package com.grittycraft.material;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Block item of an alloy block. Its display name is "&lt;alloy&gt;块" / "&lt;alloy&gt; Block".
 */
public class AlloyBlockItem extends BlockItem {
    private final AlloyMaterial material;

    public AlloyBlockItem(Block block, AlloyMaterial material, Properties properties) {
        super(block, properties);
        this.material = material;
    }

    public AlloyMaterial material() {
        return this.material;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.grittycraft.alloy_block", this.material.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        AlloyTooltips.append(this.material, tooltip);
    }
}
