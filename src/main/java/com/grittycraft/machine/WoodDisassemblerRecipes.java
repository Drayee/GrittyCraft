package com.grittycraft.machine;

import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.registry.GrittyRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dynamically discovers ALL wooden-item disassembly recipes across ALL installed mods
 * (including both vanilla crafting recipes and GrittyCraft workbench recipes).
 *
 * <p>Binding/consumable extras such as ropes ({@code #grittycraft:ropes}), glues
 * ({@code #grittycraft:glues}), string, resin, and damageable tools are NEVER refunded.
 */
public final class WoodDisassemblerRecipes {
    private static final TagKey<Item> ROPES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("grittycraft", "ropes"));
    private static final TagKey<Item> GLUES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("grittycraft", "glues"));
    private static final TagKey<Item> ROUGH_PLANKS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("grittycraft", "rough_planks"));
    private static final TagKey<Item> PLANED_PLANKS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("grittycraft", "planed_planks"));
    private static final TagKey<Item> MORTISE_PLANKS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("grittycraft", "mortise_planks"));

    private static final Map<Item, WoodDisassemblerRecipe> BY_INPUT = new LinkedHashMap<>();
    private static List<WoodDisassemblerRecipe> ALL = List.of();

    public record WoodDisassemblerRecipe(
            ItemStack input,
            List<ItemStack> outputs,
            int processTicks
    ) {
    }

    private WoodDisassemblerRecipes() {
    }

    public static synchronized List<WoodDisassemblerRecipe> getAll() {
        return ALL;
    }

    public static synchronized WoodDisassemblerRecipe find(ItemStack input) {
        if (input.isEmpty()) {
            return null;
        }
        WoodDisassemblerRecipe recipe = BY_INPUT.get(input.getItem());
        if (recipe == null || input.getCount() < recipe.input().getCount()) {
            return null;
        }
        return recipe;
    }

    public static boolean isExcludedRefund(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        if (stack.is(ROPES) || stack.is(GLUES) || stack.is(Items.STRING) || stack.is(Items.SLIME_BALL)) {
            return true;
        }
        if (stack.isDamageableItem()) {
            return true;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.contains("rope") || path.contains("glue") || path.contains("resin") || path.equals("rope_net");
    }

    public static boolean isWoodIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.is(ItemTags.PLANKS)
                || stack.is(ItemTags.LOGS)
                || stack.is(ItemTags.WOODEN_SLABS)
                || stack.is(ItemTags.WOODEN_STAIRS)
                || stack.is(ItemTags.WOODEN_FENCES)
                || stack.is(ItemTags.WOODEN_DOORS)
                || stack.is(ItemTags.WOODEN_TRAPDOORS)
                || stack.is(ItemTags.WOODEN_PRESSURE_PLATES)
                || stack.is(ItemTags.WOODEN_BUTTONS)
                || stack.is(ItemTags.FENCE_GATES)
                || stack.is(ROUGH_PLANKS)
                || stack.is(PLANED_PLANKS)
                || stack.is(MORTISE_PLANKS)
                || stack.is(Items.STICK);
    }

    public static synchronized void rebuild(RecipeManager manager, HolderLookup.Provider registries) {
        BY_INPUT.clear();
        if (manager == null) {
            ALL = List.of();
            return;
        }

        // 1. Scan GrittyCraft Workbench recipes first (so custom mod wood recipes are preferred)
        for (RecipeHolder<WorkbenchCraftingRecipe> holder : manager.getAllRecipesFor(GrittyRecipes.WORKBENCH_TYPE.get())) {
            processRecipe(holder.value().getResultItem(registries), holder.value().getIngredients());
        }

        // 2. Scan ALL vanilla & modded crafting table recipes
        for (RecipeHolder<?> holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
            var recipe = holder.value();
            processRecipe(recipe.getResultItem(registries), recipe.getIngredients());
        }

        ALL = List.copyOf(BY_INPUT.values());
    }

    private static void processRecipe(ItemStack result, List<Ingredient> ingredients) {
        if (result.isEmpty() || result.getCount() <= 0 || result.getCount() > 16) {
            return;
        }
        // Don't disassemble raw planks/logs/sticks/ropes/glues themselves
        if (result.is(ItemTags.PLANKS) || result.is(ItemTags.LOGS) || result.is(Items.STICK)
                || isExcludedRefund(result)) {
            return;
        }
        if (BY_INPUT.containsKey(result.getItem())) {
            return;
        }

        List<ItemStack> refunds = new ArrayList<>();
        boolean hasWood = false;
        int totalNonEmpty = 0;

        for (Ingredient ing : ingredients) {
            if (ing.isEmpty()) {
                continue;
            }
            ItemStack[] choices = ing.getItems();
            if (choices.length == 0) {
                continue;
            }
            ItemStack pick = choices[0];
            if (pick.isEmpty()) {
                continue;
            }
            totalNonEmpty++;
            if (isWoodIngredient(pick)) {
                hasWood = true;
            }
            if (isExcludedRefund(pick)) {
                continue;
            }
            addMerged(refunds, pick.copyWithCount(1));
        }

        if (!hasWood || totalNonEmpty == 0 || refunds.isEmpty()) {
            return;
        }
        // Cap at 9 output slots to fit the 3x3 grid cleanly
        if (refunds.size() > 9) {
            refunds = new ArrayList<>(refunds.subList(0, 9));
        }

        BY_INPUT.put(result.getItem(), new WoodDisassemblerRecipe(
                result.copy(),
                List.copyOf(refunds),
                120
        ));
    }

    private static void addMerged(List<ItemStack> list, ItemStack toAdd) {
        for (ItemStack existing : list) {
            if (ItemStack.isSameItemSameComponents(existing, toAdd)
                    && existing.getCount() + toAdd.getCount() <= existing.getMaxStackSize()) {
                existing.grow(toAdd.getCount());
                return;
            }
        }
        list.add(toAdd);
    }
}
