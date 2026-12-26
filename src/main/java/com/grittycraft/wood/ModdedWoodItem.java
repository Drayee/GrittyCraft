package com.grittycraft.wood;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Universal tinted wooden plank part for any external mod tree species.
 * Displays the species' localized planks name prefixed by the woodworking stage.
 */
public class ModdedWoodItem extends Item {
    private final String stageLabel;

    public ModdedWoodItem(String stageLabel, Properties properties) {
        super(properties);
        this.stageLabel = stageLabel;
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation woodId = ModWoodData.getWoodId(stack);
        ModWoodRegistry.ModWoodEntry entry = ModWoodRegistry.get(woodId);
        if (entry != null) {
            return Component.literal(this.stageLabel).append(entry.planks().getName());
        }
        return super.getName(stack);
    }
}
