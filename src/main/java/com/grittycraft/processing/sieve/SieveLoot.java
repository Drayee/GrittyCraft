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
 * Combines the internal {@code grittycraft:sieve} recipes (tier-based: installed mesh level
 * must be at least the recipe's {@code min_mesh_level}) with optional-mod drop sources
 * (Ex Deorum, whose recipe mesh ingredients were rewritten to GrittyCraft meshes).
 */
public final class SieveLoot {
    /**
     * Finds all drop definitions matching the given sieve state, installed mesh and input item.
     * Safe on client and server (recipe managers exist on both sides).
     */
    public static List<SieveDrop> matchingDrops(Level level, BlockState state, ItemStack input) {
        if (!(state.getBlock() instanceof SieveBlock)) {
            return List.of();
        }
        return matchingDrops(level, state.getValue(SieveBlock.MESH), input);
    }

    /**
     * Finds all drop definitions matching the given mesh tier and input item (shared by
     * {@link SieveBlock} and {@link com.grittycraft.processing.HandSieveItem}).
     */
    public static List<SieveDrop> matchingDrops(Level level, SieveBlock.MeshType meshType, ItemStack input) {
        List<SieveDrop> drops = new ArrayList<>();
        if (meshType == null || meshType.level() <= 0) {
            return drops;
        }
        int meshLevel = meshType.level();
        for (RecipeHolder<SieveRecipe> holder : level.getRecipeManager().getAllRecipesFor(GrittyRecipes.SIEVE_TYPE.get())) {
            SieveRecipe recipe = holder.value();
            if (recipe.ingredient().test(input) && meshLevel >= recipe.minMeshLevel()) {
                drops.add(new SieveDrop(recipe.result(), recipe.resultAmount()));
            }
        }
        drops.addAll(SieveCompat.findExternalDrops(level, input, SieveBlock.meshStack(meshType)));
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
     * True when some sieve recipe accepts the input item regardless of the installed mesh level.
     * Used to tell "no recipe" apart from "mesh missing / mesh tier too low".
     */
    public static boolean hasInputRecipe(Level level, ItemStack input) {
        for (RecipeHolder<SieveRecipe> holder : level.getRecipeManager().getAllRecipesFor(GrittyRecipes.SIEVE_TYPE.get())) {
            if (holder.value().ingredient().test(input)) {
                return true;
            }
        }
        return SieveCompat.hasExternalInputRecipe(level, input);
    }

    private SieveLoot() {
    }
}
