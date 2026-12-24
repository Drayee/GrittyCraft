package com.grittycraft.compat.exdeorum;

import com.grittycraft.processing.sieve.SieveDrop;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import thedarkcolour.exdeorum.recipe.sieve.SieveRecipe;
import thedarkcolour.exdeorum.registry.ERecipeTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Direct Ex Deorum API adapter (compileOnly dependency).
 *
 * <p>Only loaded when {@link com.grittycraft.compat.CompatHooks#exDeorum()} is {@code true};
 * never reference this class from code that runs without Ex Deorum installed.
 */
public final class ExDeorumSieveCompat {
    /**
     * Reads all loaded {@code exdeorum:sieve} recipes matching the given input item.
     * Mesh requirements are intentionally not enforced: Ex Deorum meshes are its own items
     * and GrittyCraft uses its own interchangeable mesh items.
     */
    public static List<SieveDrop> findDrops(Level level, ItemStack input) {
        List<SieveDrop> drops = new ArrayList<>();
        for (RecipeHolder<SieveRecipe> holder : level.getRecipeManager().getAllRecipesFor(ERecipeTypes.SIEVE.get())) {
            SieveRecipe recipe = holder.value();
            if (recipe.ingredient().test(input)) {
                drops.add(new SieveDrop(recipe.result().copy(), recipe.resultAmount()));
            }
        }
        return drops;
    }

    private ExDeorumSieveCompat() {
    }
}
