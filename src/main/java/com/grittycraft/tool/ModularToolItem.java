package com.grittycraft.tool;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public interface ModularToolItem {
    ToolType toolType();

    static ToolPartsComponent getParts(ItemStack stack) {
        ToolPartsComponent parts = stack.get(ModularToolData.TOOL_PARTS.get());
        return parts != null ? parts : ToolPartsComponent.DEFAULT;
    }

    static ItemStack createWithParts(Item item, ToolPartsComponent parts) {
        ItemStack stack = new ItemStack(item);
        if (item instanceof ModularToolItem modularTool) {
            ModularToolStats.applyToStack(stack, modularTool.toolType(), parts);
        }
        return stack;
    }

    static Component getDisplayName(ItemStack stack, ToolType toolType) {
        ToolPartsComponent parts = getParts(stack);
        return Component.translatable(
                "item.grittycraft.modular_tool." + toolType.id(),
                Component.translatable(parts.headMaterial().translationKey())
        );
    }

    static void appendPartTooltips(ItemStack stack, ToolType toolType, List<Component> tooltip, TooltipFlag flag) {
        ToolPartsComponent parts = getParts(stack);
        ModularToolStats stats = ModularToolStats.compute(toolType, parts);

        tooltip.add(Component.translatable(
                "tooltip.grittycraft.part.head",
                Component.translatable(parts.headMaterial().translationKey())
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.grittycraft.part.handle",
                Component.translatable(parts.handleMaterial().translationKey())
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.grittycraft.part.binding",
                Component.translatable(parts.bindingMaterial().translationKey())
        ).withStyle(ChatFormatting.GRAY));

        if (!toolType.isWeapon()) {
            tooltip.add(Component.translatable(
                    "tooltip.grittycraft.tool_speed",
                    String.format("%.1f", stats.miningSpeed())
            ).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    static boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        ToolPartsComponent parts = getParts(toRepair);
        return parts.headMaterial().repairIngredient().get().test(repair);
    }
}
