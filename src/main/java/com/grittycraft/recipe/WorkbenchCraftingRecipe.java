package com.grittycraft.recipe;

import com.grittycraft.registry.GrittyRecipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;
import java.util.Optional;

/**
 * Shared contract of the GrittyCraft workbench recipes. Supports 0..4 required tools
 * in the top-right tool slots (each loses 1 durability on craft, never consumed).
 */
public interface WorkbenchCraftingRecipe extends CraftingRecipe {
    /** Crafting time in ticks. */
    int time();

    /** Hunger points (food level) deducted from the crafter when the craft finishes. */
    double hunger();

    /** Required workbench tier (1 = mound, 2 = table, 3 = smith station, 4 = basic machine, 5 = alloy machine). */
    int tier();

    /** Ordered list of required tool item-tag IDs (0..4 tools). */
    List<ResourceLocation> toolTagIds();

    /** First tool tag ID (backward-compatible helper). */
    default Optional<ResourceLocation> toolTagId() {
        List<ResourceLocation> list = toolTagIds();
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    /** Extra auxiliary materials consumed from the material slots. */
    List<WorkbenchExtra> extras();

    default List<TagKey<Item>> toolTags() {
        return toolTagIds().stream()
                .map(id -> TagKey.create(Registries.ITEM, id))
                .toList();
    }

    default Optional<TagKey<Item>> toolTag() {
        return toolTagId().map(id -> TagKey.create(Registries.ITEM, id));
    }

    @Override
    default RecipeType<?> getType() {
        return GrittyRecipes.WORKBENCH_TYPE.get();
    }
}
