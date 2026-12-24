package com.grittycraft.compat.exdeorum;

import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.processing.sieve.SieveDrop;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import thedarkcolour.exdeorum.recipe.sieve.CompressedSieveRecipe;
import thedarkcolour.exdeorum.recipe.sieve.SieveRecipe;
import thedarkcolour.exdeorum.registry.ERecipeTypes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Direct Ex Deorum API adapter (compileOnly dependency).
 *
 * <p>Only loaded when {@link com.grittycraft.compat.CompatHooks#exDeorum()} is {@code true};
 * never reference this class from code that runs without Ex Deorum installed.
 *
 * <p>When Ex Deorum is present GrittyCraft replaces its 6 sieve meshes with our 13-mesh tier
 * system:
 * <ul>
 *   <li>Ex Deorum's mesh crafting recipes are removed and its mesh items are hidden from
 *       creative tabs / JEI;</li>
 *   <li>{@code exdeorum:sieve} and {@code exdeorum:compressed_sieve} recipes are rewritten so
 *       their mesh ingredient becomes "all GrittyCraft meshes of the mapped tier or higher"
 *       (Ex string=L1, flint/iron=L2, golden/diamond=L3, netherite=L4);</li>
 *   <li>the {@code exdeorum:sieve_meshes} item tag is overridden by
 *       {@code data/exdeorum/tags/item/sieve_meshes.json} so Ex Deorum's own sieve logic
 *       ({@code SieveLogic.isValidMesh}) accepts GrittyCraft meshes.</li>
 * </ul>
 */
public final class ExDeorumSieveCompat {
    /** Ex Deorum mesh ids mapped to the minimum GrittyCraft mesh tier that replaces them. */
    private static final Map<String, Integer> EX_MESH_LEVELS = new LinkedHashMap<>();

    static {
        EX_MESH_LEVELS.put("string_mesh", 1);
        EX_MESH_LEVELS.put("flint_mesh", 2);
        EX_MESH_LEVELS.put("iron_mesh", 2);
        EX_MESH_LEVELS.put("golden_mesh", 3);
        EX_MESH_LEVELS.put("diamond_mesh", 3);
        EX_MESH_LEVELS.put("netherite_mesh", 4);
    }

    /**
     * All sieve drops from Ex Deorum recipes matching the input item and the installed mesh.
     * After {@link #filterAndRewrite(List)} ran, recipe meshes are ingredients containing all
     * GrittyCraft meshes of the required tier or higher, so the mesh is checked against the
     * GrittyCraft mesh stack.
     */
    public static List<SieveDrop> findDrops(Level level, ItemStack input, ItemStack meshStack) {
        List<SieveDrop> drops = new ArrayList<>();
        for (RecipeHolder<SieveRecipe> holder : level.getRecipeManager().getAllRecipesFor(ERecipeTypes.SIEVE.get())) {
            SieveRecipe recipe = holder.value();
            if (recipe.ingredient().test(input) && (recipe.mesh().isEmpty() || recipe.mesh().test(meshStack))) {
                drops.add(new SieveDrop(recipe.result().copy(), recipe.resultAmount()));
            }
        }
        return drops;
    }

    /** True when Ex Deorum has a sieve recipe for the input item, ignoring the mesh. */
    public static boolean hasInputRecipe(Level level, ItemStack input) {
        for (RecipeHolder<SieveRecipe> holder : level.getRecipeManager().getAllRecipesFor(ERecipeTypes.SIEVE.get())) {
            if (holder.value().ingredient().test(input)) {
                return true;
            }
        }
        return false;
    }

    /** True when the item is one of Ex Deorum's own sieve mesh items. */
    public static boolean isExMeshItem(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return "exdeorum".equals(id.getNamespace()) && EX_MESH_LEVELS.containsKey(id.getPath());
    }

    /**
     * Removes Ex Deorum mesh crafting recipes and rewrites Ex Deorum sieve recipes so their
     * mesh ingredient accepts GrittyCraft meshes of the mapped tier or higher. Called during
     * recipe filtering before the recipe list is synced to clients.
     */
    public static List<RecipeHolder<?>> filterAndRewrite(List<RecipeHolder<?>> recipes) {
        List<RecipeHolder<?>> out = new ArrayList<>(recipes.size());
        for (RecipeHolder<?> holder : recipes) {
            ResourceLocation id = holder.id();
            if ("exdeorum".equals(id.getNamespace()) && id.getPath().endsWith("_mesh")) {
                // Ex Deorum's own mesh crafting recipes (e.g. flint_mesh, iron_mesh_from_flint_mesh).
                continue;
            }
            Object value = holder.value();
            if (value instanceof SieveRecipe sieve) {
                Ingredient replacement = tierMeshIngredient(sieve.mesh());
                if (replacement != null) {
                    SieveRecipe rewritten;
                    if (value instanceof CompressedSieveRecipe compressed) {
                        rewritten = new CompressedSieveRecipe(compressed.ingredient(), compressed.result(),
                                compressed.resultAmount(), replacement, compressed.byHandOnly());
                    } else {
                        rewritten = new SieveRecipe(sieve.ingredient(), sieve.result(),
                                sieve.resultAmount(), replacement, sieve.byHandOnly());
                    }
                    out.add(new RecipeHolder<>(id, rewritten));
                    continue;
                }
            }
            out.add(holder);
        }
        return out;
    }

    /**
     * Maps Ex Deorum mesh items inside an ingredient to "all GrittyCraft meshes of tier >= level".
     * Returns {@code null} when the ingredient does not reference any Ex Deorum mesh item.
     */
    private static Ingredient tierMeshIngredient(Ingredient mesh) {
        if (mesh.isEmpty()) {
            return null;
        }
        int minLevel = 0;
        for (ItemStack stack : mesh.getItems()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if ("exdeorum".equals(id.getNamespace())) {
                Integer level = EX_MESH_LEVELS.get(id.getPath());
                if (level != null) {
                    minLevel = Math.max(minLevel, level);
                }
            }
        }
        if (minLevel <= 0) {
            return null;
        }
        List<Item> items = ProcessingCatalog.meshItemsAtLeast(minLevel);
        return Ingredient.of(items.toArray(Item[]::new));
    }

    private ExDeorumSieveCompat() {
    }
}
