package com.grittycraft.processing.sieve;

import com.grittycraft.compat.SieveCompat;
import com.grittycraft.processing.SieveBlock;
import com.grittycraft.recipe.SieveRecipe;
import com.grittycraft.registry.GrittyRecipes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Sieve drop resolution shared by the processing sieve block.
 * Combines the internal {@code grittycraft:sieve} recipes with optional-mod drop sources.
 */
public final class SieveLoot {
    /**
     * Finds all drop definitions matching the given sieve state, mesh and input item.
     * Safe on client and server (recipe managers exist on both sides).
     */
    public static List<SieveDrop> matchingDrops(Level level, BlockState state, ItemStack input) {
        List<SieveDrop> drops = new ArrayList<>();
        if (state.getBlock() instanceof SieveBlock) {
            ItemStack meshStack = SieveBlock.meshStack(state.getValue(SieveBlock.MESH));
            for (RecipeHolder<SieveRecipe> holder : level.getRecipeManager().getAllRecipesFor(GrittyRecipes.SIEVE_TYPE.get())) {
                SieveRecipe recipe = holder.value();
                if (recipe.ingredient().test(input) && (recipe.mesh().isEmpty() || recipe.mesh().test(meshStack))) {
                    drops.add(new SieveDrop(recipe.result(), recipe.resultAmount()));
                }
            }
        }
        drops.addAll(SieveCompat.findExternalDrops(level, input));
        return drops;
    }

    /**
     * Rolls each matching drop amount with the level's random source and returns the non-empty results.
     */
    public static List<ItemStack> rollDrops(ServerLevel level, List<SieveDrop> drops) {
        List<ItemStack> rolled = new ArrayList<>();
        LootContext context = new LootContext.Builder(new LootParams.Builder(level).create(LootContextParamSets.EMPTY))
                .create(Optional.empty());
        for (SieveDrop drop : drops) {
            NumberProvider amount = drop.amount();
            int count = amount.getInt(context);
            if (count > 0) {
                ItemStack result = drop.result().copy();
                result.setCount(count);
                rolled.add(result);
            }
        }
        return rolled;
    }

    /**
     * True when the given sieve state can use the input item (either internal or optional-mod recipes).
     */
    public static boolean hasRecipe(Level level, BlockState state, ItemStack input) {
        return !matchingDrops(level, state, input).isEmpty();
    }

    private SieveLoot() {
    }
}
