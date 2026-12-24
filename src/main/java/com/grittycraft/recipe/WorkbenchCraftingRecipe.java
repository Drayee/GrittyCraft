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
 * Shared contract of the GrittyCraft workbench recipes. Both {@link WorkbenchShapedRecipe}
 * (a {@code ShapedRecipe} subclass) and {@link WorkbenchShapelessRecipe}
 * (a {@code ShapelessRecipe} subclass) implement this interface.
 */
public interface WorkbenchCraftingRecipe extends CraftingRecipe {
    /** Crafting time in ticks. */
    int time();

    /** Hunger points (food level) deducted from the crafter when the craft finishes. */
    double hunger();

    /** Required workbench tier (1 = mound, 2 = table, 3 = smith station, 4 = basic machine, 5 = alloy machine). */
    int tier();

    /** Optional item tag id of the tool required in a tool slot (e.g. {@code grittycraft:tools/knife}). */
    Optional<ResourceLocation> toolTagId();

    /** Extra auxiliary materials consumed from the material slots. */
    List<WorkbenchExtra> extras();

    default Optional<TagKey<Item>> toolTag() {
        return toolTagId().map(id -> TagKey.create(Registries.ITEM, id));
    }

    @Override
    default RecipeType<?> getType() {
        return GrittyRecipes.WORKBENCH_TYPE.get();
    }
}
