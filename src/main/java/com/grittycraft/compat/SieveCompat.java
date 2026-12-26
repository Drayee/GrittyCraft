package com.grittycraft.compat;

import com.grittycraft.compat.exdeorum.ExDeorumSieveCompat;
import com.grittycraft.processing.sieve.SieveDrop;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Gate for external sieve recipe sources. The actual Ex Deorum adapter is only loaded
 * when the {@code exdeorum} mod is present; otherwise everything falls back to the
 * internal {@code grittycraft:sieve} recipe type.
 */
public final class SieveCompat {
    /**
     * Returns sieve drops contributed by installed optional mods (currently Ex Deorum).
     * Safe to call on both client and server; returns an empty list when no optional mod is loaded.
     */
    public static List<SieveDrop> findExternalDrops(Level level, ItemStack input, ItemStack meshStack) {
        if (CompatHooks.exDeorum()) {
            return ExDeorumSieveCompat.findDrops(level, input, meshStack);
        }
        return List.of();
    }

    /** True when an optional mod has a sieve recipe for this input, ignoring the mesh. */
    public static boolean hasExternalInputRecipe(Level level, ItemStack input) {
        if (CompatHooks.exDeorum()) {
            return ExDeorumSieveCompat.hasInputRecipe(level, input);
        }
        return false;
    }

    /**
     * Lets optional mods rewrite / remove recipes before the recipe list is synced.
     * With Ex Deorum loaded this removes its mesh crafting recipes and switches its sieve
     * recipes from Ex Deorum mesh items to GrittyCraft mesh tiers.
     */
    public static List<RecipeHolder<?>> transformRecipes(List<RecipeHolder<?>> recipes,
                                                         net.minecraft.core.RegistryAccess registries) {
        if (CompatHooks.exDeorum()) {
            return ExDeorumSieveCompat.filterAndRewrite(recipes, registries);
        }
        return recipes;
    }

    /** True when an optional mod asks to hide the item from creative tabs / JEI. */
    public static boolean isHiddenItem(Item item) {
        return CompatHooks.exDeorum() && ExDeorumSieveCompat.isExMeshItem(item);
    }

    private SieveCompat() {
    }
}
