package com.grittycraft.compat.exdeorum;

import com.grittycraft.GrittyCraft;
import com.grittycraft.processing.sieve.SieveDrop;
import com.grittycraft.recipe.WorkbenchShapedRecipe;
import com.grittycraft.recipe.WorkbenchShapelessRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import thedarkcolour.exdeorum.recipe.crucible.CrucibleRecipe;
import thedarkcolour.exdeorum.recipe.sieve.SieveRecipe;
import thedarkcolour.exdeorum.registry.ERecipeTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Direct Ex Deorum API adapter (compileOnly dependency).
 *
 * <p>When Ex Deorum is installed:
 * <ul>
 *   <li>Abolished Ex Deorum items (meshes, hammers, ore chunks, pebbles) stay hidden and their recipes removed;</li>
 *   <li>Overlapping non-abolished items (porcelain clay, unfired/fired crucible, crushed blackstone/deepslate/netherrack)
 *       default to Ex Deorum's items: GrittyCraft's duplicate items are hidden and GrittyCraft recipes are rewritten
 *       to use the Ex Deorum items;</li>
 *   <li>Only GrittyCraft-authored {@code grittycraft_*} sieve overrides and Ex Deorum's lava crucible melting recipes
 *       are retained from the {@code exdeorum} namespace.</li>
 * </ul>
 */
public final class ExDeorumSieveCompat {
    private static final Set<String> EX_MESH_IDS = Set.of(
            "string_mesh", "flint_mesh", "iron_mesh",
            "golden_mesh", "diamond_mesh", "netherite_mesh"
    );

    /**
     * GrittyCraft item path -> Ex Deorum item path for non-abolished overlapping items.
     * When Ex Deorum is installed, these GrittyCraft duplicates are hidden and recipes use Ex Deorum's items.
     */
    private static final Map<String, String> GRITTY_TO_EX = Map.of(
            "porcelain_clay", "porcelain_clay_ball",
            "unfired_crucible", "unfired_porcelain_crucible",
            "crucible", "porcelain_crucible",
            "crushed_blackstone", "crushed_blackstone",
            "crushed_deepslate", "crushed_deepslate",
            "crushed_netherrack", "crushed_netherrack"
    );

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

    public static boolean hasInputRecipe(Level level, ItemStack input) {
        for (RecipeHolder<SieveRecipe> holder : level.getRecipeManager().getAllRecipesFor(ERecipeTypes.SIEVE.get())) {
            if (holder.value().ingredient().test(input)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAbolishedExItem(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!"exdeorum".equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        return EX_MESH_IDS.contains(path)
                || path.endsWith("_mesh")
                || path.endsWith("_hammer")
                || path.endsWith("_ore_chunk")
                || path.endsWith("_pebble")
                || path.equals("ore_chunk");
    }

    /**
     * Hides abolished Ex Deorum items (meshes, hammers, ore chunks, pebbles) AND hides
     * GrittyCraft's own duplicates of non-abolished Ex Deorum items (crucible, porcelain clay, etc.).
     */
    public static boolean isHiddenItem(Item item) {
        if (isAbolishedExItem(item)) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (GrittyCraft.MODID.equals(id.getNamespace())) {
            return GRITTY_TO_EX.containsKey(id.getPath());
        }
        return false;
    }

    public static boolean isExMeshItem(Item item) {
        return isHiddenItem(item);
    }

    public static List<RecipeHolder<?>> filterAndRewrite(List<RecipeHolder<?>> recipes, RegistryAccess registries) {
        List<RecipeHolder<?>> out = new ArrayList<>(recipes.size());
        int removed = 0;
        int rewritten = 0;

        for (RecipeHolder<?> holder : recipes) {
            ResourceLocation id = holder.id();
            Object val = holder.value();

            if ("exdeorum".equals(id.getNamespace())) {
                if (shouldRemoveExRecipe(id, holder.value(), registries)) {
                    removed++;
                    continue;
                }
                out.add(holder);
                continue;
            }

            if (GrittyCraft.MODID.equals(id.getNamespace())) {
                RecipeHolder<?> updated = rewriteGrittyRecipe(holder, registries);
                if (updated != holder) {
                    rewritten++;
                }
                out.add(updated);
                continue;
            }

            out.add(holder);
        }

        if (removed > 0 || rewritten > 0) {
            GrittyCraft.LOGGER.info(
                    "Ex Deorum compat: removed {} native Ex Deorum recipes, redirected {} GrittyCraft recipes to Ex Deorum items",
                    removed, rewritten);
        }
        return out;
    }

    private static RecipeHolder<?> rewriteGrittyRecipe(RecipeHolder<?> holder, RegistryAccess registries) {
        Object val = holder.value();
        if (val instanceof WorkbenchShapedRecipe shaped) {
            ItemStack res = shaped.getResultItem(registries);
            ItemStack newRes = mapStack(res);
            boolean changed = newRes != res;
            NonNullList<Ingredient> oldIngs = shaped.getIngredients();
            NonNullList<Ingredient> newIngs = NonNullList.withSize(oldIngs.size(), Ingredient.EMPTY);
            for (int i = 0; i < oldIngs.size(); i++) {
                Ingredient mapped = mapIngredient(oldIngs.get(i));
                if (mapped != oldIngs.get(i)) changed = true;
                newIngs.set(i, mapped);
            }
            if (!changed) return holder;
            ShapedRecipePattern pat = new ShapedRecipePattern(shaped.getWidth(), shaped.getHeight(), newIngs, java.util.Optional.empty());
            WorkbenchShapedRecipe replacement = new WorkbenchShapedRecipe(
                    shaped.getGroup(), shaped.category(), pat, newRes, shaped.showNotification(),
                    shaped.time(), shaped.toolTagIds(), shaped.hunger(), shaped.tier(), shaped.extras());
            return new RecipeHolder<>(holder.id(), replacement);
        }
        if (val instanceof WorkbenchShapelessRecipe shapeless) {
            ItemStack res = shapeless.getResultItem(registries);
            ItemStack newRes = mapStack(res);
            boolean changed = newRes != res;
            NonNullList<Ingredient> oldIngs = shapeless.getIngredients();
            NonNullList<Ingredient> newIngs = NonNullList.create();
            for (Ingredient ing : oldIngs) {
                Ingredient mapped = mapIngredient(ing);
                if (mapped != ing) changed = true;
                newIngs.add(mapped);
            }
            if (!changed) return holder;
            WorkbenchShapelessRecipe replacement = new WorkbenchShapelessRecipe(
                    shapeless.getGroup(), shapeless.category(), newRes, newIngs,
                    shapeless.time(), shapeless.toolTagIds(), shapeless.hunger(), shapeless.tier(), shapeless.extras());
            return new RecipeHolder<>(holder.id(), replacement);
        }
        if (val instanceof SmeltingRecipe smelt) {
            ItemStack res = smelt.getResultItem(registries);
            ItemStack newRes = mapStack(res);
            Ingredient oldIn = smelt.getIngredients().isEmpty() ? Ingredient.EMPTY : smelt.getIngredients().get(0);
            Ingredient newIn = mapIngredient(oldIn);
            if (newRes == res && newIn == oldIn) return holder;
            SmeltingRecipe replacement = new SmeltingRecipe(
                    smelt.getGroup(), smelt.category(), newIn, newRes, smelt.getExperience(), smelt.getCookingTime());
            return new RecipeHolder<>(holder.id(), replacement);
        }
        return holder;
    }

    private static ItemStack mapStack(ItemStack stack) {
        if (stack.isEmpty()) return stack;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!GrittyCraft.MODID.equals(id.getNamespace())) return stack;
        String exPath = GRITTY_TO_EX.get(id.getPath());
        if (exPath == null) return stack;
        Item exItem = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("exdeorum", exPath)).orElse(Items.AIR);
        if (exItem == Items.AIR) return stack;
        return new ItemStack(exItem, stack.getCount());
    }

    private static Ingredient mapIngredient(Ingredient ing) {
        if (ing.isEmpty()) return ing;
        ItemStack[] items = ing.getItems();
        boolean changed = false;
        ItemStack[] mapped = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            ItemStack m = mapStack(items[i]);
            if (m != items[i]) changed = true;
            mapped[i] = m;
        }
        return changed ? Ingredient.of(mapped) : ing;
    }

    private static boolean shouldRemoveExRecipe(ResourceLocation id, net.minecraft.world.item.crafting.Recipe<?> recipe,
                                                RegistryAccess registries) {
        // Keep our own grittycraft_* sieve overrides
        if (recipe instanceof SieveRecipe) {
            return !id.getPath().contains("grittycraft_");
        }
        // Keep lava crucible melting recipes
        if (recipe instanceof CrucibleRecipe) {
            return false;
        }
        // Remove all native Ex Deorum sieve / compressed sieve / hammer recipes
        ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
        if (typeId != null && "exdeorum".equals(typeId.getNamespace())) {
            String typePath = typeId.getPath();
            if (typePath.contains("sieve") || typePath.contains("hammer")) {
                return true;
            }
        }
        // Remove any recipe whose result is an abolished Ex Deorum item (meshes, hammers, ore chunks, pebbles)
        // or a duplicate item that GrittyCraft already provides a tiered recipe for (porcelain clay / crucible).
        ItemStack result = recipe.getResultItem(registries);
        if (!result.isEmpty()) {
            if (isAbolishedExItem(result.getItem())) {
                return true;
            }
            ResourceLocation resId = BuiltInRegistries.ITEM.getKey(result.getItem());
            if ("exdeorum".equals(resId.getNamespace()) && GRITTY_TO_EX.containsValue(resId.getPath())) {
                return true;
            }
        }
        // Remove any recipe that requires an abolished Ex Deorum item as an ingredient
        for (Ingredient ing : recipe.getIngredients()) {
            if (ing.isEmpty()) continue;
            ItemStack[] stacks = ing.getItems();
            if (stacks.length > 0) {
                boolean allAbolished = true;
                for (ItemStack s : stacks) {
                    if (!isAbolishedExItem(s.getItem())) {
                        allAbolished = false;
                        break;
                    }
                }
                if (allAbolished) {
                    return true;
                }
            }
        }
        return false;
    }

    private ExDeorumSieveCompat() {
    }
}
