package com.grittycraft.machine;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dynamically discovers ALL crop-to-seed restoration recipes after all mods load
 * (runs both on server start/datapack sync and right before JEI registers recipes).
 */
public final class SeedExtractorRecipes {
    private static final TagKey<Item> C_SEEDS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "seeds"));
    private static final TagKey<Item> PLANTABLE_SEEDS = TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("villager_plantable_seeds"));
    private static final TagKey<Item> C_CROPS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "crops"));

    private static final Map<Item, SeedExtractorRecipe> BY_INPUT = new LinkedHashMap<>();
    private static List<SeedExtractorRecipe> ALL = List.of();

    public record SeedExtractorRecipe(
            ItemStack input,
            ItemStack primaryOutput,
            ItemStack secondaryOutput,
            float secondaryChance,
            int processTicks
    ) {
    }

    private SeedExtractorRecipes() {
    }

    public static synchronized List<SeedExtractorRecipe> getAll() {
        return ALL;
    }

    public static synchronized SeedExtractorRecipe find(ItemStack input) {
        if (input.isEmpty()) {
            return null;
        }
        return BY_INPUT.get(input.getItem());
    }

    public static boolean isSeedItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(C_SEEDS) || stack.is(PLANTABLE_SEEDS)) {
            return true;
        }
        if (stack.getItem() instanceof BlockItem bi) {
            Block b = bi.getBlock();
            if (b instanceof CropBlock || b instanceof StemBlock) {
                return true;
            }
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id.getPath();
        return path.endsWith("_seeds") || path.endsWith("_seed") || path.equals("pitcher_pod");
    }

    public static synchronized void rebuild(RecipeManager manager, HolderLookup.Provider registries) {
        BY_INPUT.clear();

        // 1. Seed canonical vanilla crops explicitly
        add(Items.WHEAT, Items.WHEAT_SEEDS, 1, Items.WHEAT_SEEDS, 0.35F, 100);
        add(Items.BEETROOT, Items.BEETROOT_SEEDS, 1, Items.BEETROOT_SEEDS, 0.35F, 100);
        add(Items.PUMPKIN, Items.PUMPKIN_SEEDS, 2, Items.PUMPKIN_SEEDS, 0.50F, 120);
        add(Items.MELON_SLICE, Items.MELON_SEEDS, 1, Items.MELON_SEEDS, 0.30F, 100);
        add(Items.MELON, Items.MELON_SEEDS, 2, Items.MELON_SEEDS, 0.50F, 140);
        add(Items.TORCHFLOWER, Items.TORCHFLOWER_SEEDS, 1, Items.TORCHFLOWER_SEEDS, 0.25F, 140);
        add(Items.PITCHER_PLANT, Items.PITCHER_POD, 1, Items.PITCHER_POD, 0.25F, 140);
        add(Items.CARROT, Items.CARROT, 1, Items.CARROT, 0.20F, 100);
        add(Items.POTATO, Items.POTATO, 1, Items.POTATO, 0.20F, 100);
        add(Items.SWEET_BERRIES, Items.SWEET_BERRIES, 1, Items.SWEET_BERRIES, 0.20F, 100);
        add(Items.GLOW_BERRIES, Items.GLOW_BERRIES, 1, Items.GLOW_BERRIES, 0.20F, 100);
        add(Items.NETHER_WART, Items.NETHER_WART, 1, Items.NETHER_WART, 0.20F, 100);
        add(Items.COCOA_BEANS, Items.COCOA_BEANS, 1, Items.COCOA_BEANS, 0.20F, 100);

        // 2. Scan ALL crafting recipes across all installed mods: single crop/item -> seed
        if (manager != null) {
            for (RecipeHolder<?> holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
                var recipe = holder.value();
                ItemStack result = recipe.getResultItem(registries);
                if (result.isEmpty() || !isSeedItem(result)) {
                    continue;
                }
                List<Ingredient> nonEmpty = recipe.getIngredients().stream()
                        .filter(ing -> !ing.isEmpty())
                        .toList();
                if (nonEmpty.size() != 1) {
                    continue;
                }
                for (ItemStack candidate : nonEmpty.get(0).getItems()) {
                    if (candidate.isEmpty() || candidate.getItem() == result.getItem()) {
                        continue;
                    }
                    // Skip seed -> seed conversions
                    if (isSeedItem(candidate)) {
                        continue;
                    }
                    add(candidate.getItem(), result.getItem(), Math.max(1, result.getCount()),
                            result.getItem(), 0.25F, 100);
                }
            }
        }

        // 3. Registry name pairing across all mods (e.g. mod:tomato -> mod:tomato_seeds / mod:tomato_seed)
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR || BY_INPUT.containsKey(item)) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getPath().endsWith("_seeds") || id.getPath().endsWith("_seed")) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            String ns = id.getNamespace();
            String path = id.getPath();

            Item seedMatch = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(ns, path + "_seeds"))
                    .or(() -> BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(ns, path + "_seed")))
                    .orElse(null);

            if (seedMatch != null && seedMatch != Items.AIR && seedMatch != item) {
                if (stack.is(C_CROPS) || isSeedItem(new ItemStack(seedMatch))) {
                    add(item, seedMatch, 1, seedMatch, 0.30F, 100);
                }
            }
        }

        ALL = List.copyOf(BY_INPUT.values());
    }

    private static void add(Item input, Item primary, int primaryCount,
                            Item secondary, float secondaryChance, int ticks) {
        if (input == null || input == Items.AIR || primary == null || primary == Items.AIR) {
            return;
        }
        BY_INPUT.putIfAbsent(input, new SeedExtractorRecipe(
                new ItemStack(input, 1),
                new ItemStack(primary, primaryCount),
                secondary != null && secondary != Items.AIR ? new ItemStack(secondary, 1) : ItemStack.EMPTY,
                secondaryChance,
                ticks
        ));
    }
}
