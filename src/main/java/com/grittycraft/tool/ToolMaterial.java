package com.grittycraft.tool;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.Set;
import java.util.function.Supplier;

public record ToolMaterial(
        ResourceLocation id,
        int color,
        Set<ToolPartType> partTypes,
        int durability,
        float durabilityMultiplier,
        int durabilityBonus,
        float miningSpeed,
        float speedMultiplier,
        float attackDamage,
        float attackSpeedBonus,
        TagKey<Block> incorrectBlocksForDrops,
        Supplier<Ingredient> repairIngredient
) {
    public boolean supports(ToolPartType partType) {
        return this.partTypes.contains(partType);
    }

    public String translationKey() {
        return "tool_material." + this.id.getNamespace() + "." + this.id.getPath();
    }
}
