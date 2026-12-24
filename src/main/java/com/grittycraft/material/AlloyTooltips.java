package com.grittycraft.material;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class AlloyTooltips {
    private AlloyTooltips() {
    }

    public static void append(AlloyMaterial material, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.grittycraft.alloy.category", material.categoryName())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.grittycraft.alloy.composition",
                        Component.translatable(material.fieldKey("composition")))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.grittycraft.alloy.temperature",
                        Component.translatable(material.fieldKey("temperature")))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.grittycraft.alloy.use",
                        Component.translatable(material.fieldKey("use")))
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
