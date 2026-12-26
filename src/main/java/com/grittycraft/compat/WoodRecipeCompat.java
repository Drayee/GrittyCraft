package com.grittycraft.compat;

import com.grittycraft.GrittyCraft;
import com.grittycraft.recipe.WorkbenchExtra;
import com.grittycraft.recipe.WorkbenchShapedRecipe;
import com.grittycraft.recipe.WorkbenchShapelessRecipe;
import com.grittycraft.registry.WoodworkingCatalog;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Dynamically adapts crafting recipes from every installed external mod into GrittyCraft's
 * layered progression tiers:
 * <ul>
 *   <li><b>T2 Wooden Workbench</b>: default tier for general / wooden external-mod recipes
 *       (upgrades planks to processed planed/mortise planks + saw/chisel + glue).</li>
 *   <li><b>T3 Stone/Brick Workbench + Artisan Tool Kit</b>: any recipe producing a durable
 *       or non-durable tool.</li>
 *   <li><b>T3+ Workbench + Artisan Riveter</b>: any recipe producing wearable armor with
 *       defense &gt; 0.</li>
 *   <li><b>T4 Metal Workbench + Portable Smelter &amp; Pouring Ladle</b>: any recipe using
 *       metal ingots, metal blocks, or metal nuggets.</li>
 * </ul>
 */
public final class WoodRecipeCompat {
    private static final TagKey<Item> PLANED_PLANKS_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "planed_planks"));
    private static final TagKey<Item> MORTISE_PLANKS_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "mortise_planks"));
    private static final TagKey<Item> GLUES_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "glues"));

    private static final TagKey<Item> C_INGOTS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots"));
    private static final TagKey<Item> C_NUGGETS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets"));

    private static final ResourceLocation TOOL_SAW =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/saw");
    private static final ResourceLocation TOOL_CHISEL =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/chisel");
    private static final ResourceLocation TOOL_ARTISAN_KIT =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/artisan_tool_kit");
    private static final ResourceLocation TOOL_ARTISAN_RIVETER =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/artisan_riveter");
    private static final ResourceLocation TOOL_PORTABLE_SMELTER =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/portable_smelter");
    private static final ResourceLocation TOOL_POURING_LADLE =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/pouring_ladle");

    private static final Set<String> GLUE_KEYWORDS = Set.of(
            "sieve", "barrel", "crucible", "chest", "station", "table", "crate", "drawer", "box", "builder"
    );
    private static final Set<String> WOOD_KEYWORDS = Set.of(
            "sieve", "barrel", "crucible", "table", "station", "chest", "rack", "stand",
            "pattern", "bench", "slab", "stairs", "fence", "gate", "door", "trapdoor",
            "sign", "boat", "raft", "bucket", "shelf", "drawer", "crate", "box", "frame",
            "builder", "wooden", "wood", "plank", "timber"
    );
    private static final Set<String> METAL_NAMES = Set.of(
            "iron", "gold", "copper", "netherite", "tin", "lead", "zinc", "silver", "aluminum",
            "aluminium", "nickel", "chromium", "chrome", "tungsten", "manganese", "titanium",
            "bronze", "brass", "steel", "electrum", "invar", "constantan", "platinum", "osmium",
            "uranium", "cobalt", "manyullyn", "hepatizon", "rose_gold", "pig_iron", "amethyst_bronze"
    );
    private static final Set<String> TOOL_SUFFIXES = Set.of(
            "_pickaxe", "_axe", "_shovel", "_hoe", "_sword", "_hammer", "_wrench", "_knife",
            "_saw", "_chisel", "_file", "_drill", "_shears", "_tool", "_rod", "_wand",
            "_crook", "_sickle", "_paxel", "_mattock", "_cleaver", "_dagger", "_spear", "_bow"
    );

    private WoodRecipeCompat() {
    }

    public static List<RecipeHolder<?>> transformRecipes(List<RecipeHolder<?>> recipes) {
        List<RecipeHolder<?>> out = new ArrayList<>(recipes.size());
        int adapted = 0;

        for (RecipeHolder<?> holder : recipes) {
            String ns = holder.id().getNamespace();
            if (GrittyCraft.MODID.equals(ns) || "minecraft".equals(ns)) {
                out.add(holder);
                continue;
            }
            Object value = holder.value();
            if (value instanceof WorkbenchShapedRecipe || value instanceof WorkbenchShapelessRecipe) {
                out.add(holder);
                continue;
            }
            if (value instanceof ShapedRecipe shaped) {
                RecipeHolder<?> converted = tryAdaptShaped(holder.id(), shaped);
                if (converted != null) {
                    out.add(converted);
                    adapted++;
                    continue;
                }
            } else if (value instanceof ShapelessRecipe shapeless) {
                RecipeHolder<?> converted = tryAdaptShapeless(holder.id(), shapeless);
                if (converted != null) {
                    out.add(converted);
                    adapted++;
                    continue;
                }
            }
            out.add(holder);
        }

        if (adapted > 0) {
            GrittyCraft.LOGGER.info("Adapted {} external-mod recipes to GrittyCraft tiered workbenches", adapted);
        }
        return out;
    }

    private record TierRules(int tier, int time, double hunger, List<ResourceLocation> tools, List<WorkbenchExtra> extras) {
    }

    private static TierRules evaluateTierRules(ItemStack result, List<Ingredient> ingredients,
                                               String resultPath, boolean isWood, boolean heavyWood) {
        int tier = 2;
        int time = isWood ? (heavyWood ? 100 : 60) : 40;
        double hunger = isWood ? (heavyWood ? 0.5 : 0.25) : 0.0;
        List<ResourceLocation> tools = new ArrayList<>();
        List<WorkbenchExtra> extras = new ArrayList<>();
        if (isWood && needsGlue(resultPath)) {
            extras.add(new WorkbenchExtra(Ingredient.of(GLUES_TAG), 1));
        }

        boolean usesMetal = usesMetalMaterials(ingredients);
        boolean isDefenseArmor = isDefensiveArmor(result);
        boolean isTool = isDefenseArmor || isToolItem(result);

        // Rule: Durable or non-durable tools (including armor) -> T3 + Artisan Tool Kit (tool slot, -1 durability)
        if (isTool) {
            tier = Math.max(tier, 3);
            time = Math.max(time, 120);
            hunger = Math.max(hunger, 0.75);
            tools.add(TOOL_ARTISAN_KIT);
        }

        // Rule: Wearable armor with defense > 0 -> T3+ + Artisan Riveter (tool slot, -1 durability)
        if (isDefenseArmor) {
            tier = Math.max(tier, 3);
            time = Math.max(time, 140);
            hunger = Math.max(hunger, 1.0);
            tools.add(TOOL_ARTISAN_RIVETER);
        }

        // Rule: Uses metal ingots / blocks / nuggets -> T4 + Portable Smelter & Pouring Ladle (tool slots, -1 durability)
        if (usesMetal) {
            tier = Math.max(tier, 4);
            time = Math.max(time, 160);
            hunger = Math.max(hunger, 1.0);
            tools.add(TOOL_PORTABLE_SMELTER);
            tools.add(TOOL_POURING_LADLE);
        }

        // Wooden base tool only when no higher-tier tools are required
        if (isWood && tools.isEmpty()) {
            tools.add(heavyWood ? TOOL_SAW : TOOL_CHISEL);
        }

        return new TierRules(tier, time, hunger, List.copyOf(tools), List.copyOf(extras));
    }

    private static RecipeHolder<?> tryAdaptShaped(ResourceLocation id, ShapedRecipe recipe) {
        ItemStack result = recipe.getResultItem(null);
        if (result == null || result.isEmpty()) {
            return null;
        }
        NonNullList<Ingredient> original = recipe.getIngredients();
        int plankCount = countPlankIngredients(original);
        String resultPath = id.getPath();
        boolean isWood = plankCount > 0 && (looksWooden(resultPath) || plankCount * 2 >= countNonEmpty(original));
        boolean heavy = isWood && (plankCount >= 4 || recipe.getWidth() > 2 || recipe.getHeight() > 2);
        TagKey<Item> targetTag = heavy ? MORTISE_PLANKS_TAG : PLANED_PLANKS_TAG;

        NonNullList<Ingredient> updated = NonNullList.withSize(original.size(), Ingredient.EMPTY);
        for (int i = 0; i < original.size(); i++) {
            updated.set(i, isWood
                    ? upgradePlankIngredient(original.get(i), targetTag, heavy ? "mortise" : "planed")
                    : original.get(i));
        }

        TierRules rules = evaluateTierRules(result, original, resultPath, isWood, heavy);
        ShapedRecipePattern pattern = new ShapedRecipePattern(recipe.getWidth(), recipe.getHeight(), updated, Optional.empty());
        WorkbenchShapedRecipe wrapped = new WorkbenchShapedRecipe(
                recipe.getGroup(),
                recipe.category(),
                pattern,
                result.copy(),
                recipe.showNotification(),
                rules.time(),
                rules.tools(),
                rules.hunger(),
                rules.tier(),
                rules.extras()
        );
        return new RecipeHolder<>(id, wrapped);
    }

    private static RecipeHolder<?> tryAdaptShapeless(ResourceLocation id, ShapelessRecipe recipe) {
        ItemStack result = recipe.getResultItem(null);
        if (result == null || result.isEmpty()) {
            return null;
        }
        NonNullList<Ingredient> original = recipe.getIngredients();
        int plankCount = countPlankIngredients(original);
        String resultPath = id.getPath();
        boolean isWood = plankCount > 0 && (looksWooden(resultPath) || plankCount * 2 >= countNonEmpty(original));
        boolean heavy = isWood && plankCount >= 4;
        TagKey<Item> targetTag = heavy ? MORTISE_PLANKS_TAG : PLANED_PLANKS_TAG;

        NonNullList<Ingredient> updated = NonNullList.withSize(original.size(), Ingredient.EMPTY);
        for (int i = 0; i < original.size(); i++) {
            updated.set(i, isWood
                    ? upgradePlankIngredient(original.get(i), targetTag, heavy ? "mortise" : "planed")
                    : original.get(i));
        }

        TierRules rules = evaluateTierRules(result, original, resultPath, isWood, heavy);
        WorkbenchShapelessRecipe wrapped = new WorkbenchShapelessRecipe(
                recipe.getGroup(),
                recipe.category(),
                result.copy(),
                updated,
                rules.time(),
                rules.tools(),
                rules.hunger(),
                rules.tier(),
                rules.extras()
        );
        return new RecipeHolder<>(id, wrapped);
    }

    private static boolean usesMetalMaterials(List<Ingredient> ingredients) {
        for (Ingredient ing : ingredients) {
            if (ing.isEmpty()) continue;
            for (ItemStack s : ing.getItems()) {
                if (s.is(C_INGOTS) || s.is(C_NUGGETS)) {
                    return true;
                }
                String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
                if (path.endsWith("_ingot") || path.endsWith("_nugget")) {
                    return true;
                }
                if (path.endsWith("_block")) {
                    String prefix = path.substring(0, path.length() - 6);
                    if (METAL_NAMES.contains(prefix)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isDefensiveArmor(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armor && armor.getDefense() > 0;
    }

    private static boolean isToolItem(ItemStack stack) {
        Item item = stack.getItem();
        if (stack.isDamageableItem()
                || item instanceof TieredItem
                || item instanceof ProjectileWeaponItem
                || item instanceof ShearsItem
                || item instanceof FlintAndSteelItem
                || item instanceof FishingRodItem
                || item instanceof ShieldItem
                || item instanceof BrushItem) {
            return true;
        }
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        for (String suf : TOOL_SUFFIXES) {
            if (path.endsWith(suf)) {
                return true;
            }
        }
        return false;
    }

    private static int countNonEmpty(List<Ingredient> ingredients) {
        int n = 0;
        for (Ingredient ing : ingredients) {
            if (!ing.isEmpty()) n++;
        }
        return n;
    }

    private static int countPlankIngredients(List<Ingredient> ingredients) {
        int n = 0;
        for (Ingredient ing : ingredients) {
            if (isPlankIngredient(ing)) n++;
        }
        return n;
    }

    private static boolean isPlankIngredient(Ingredient ing) {
        if (ing.isEmpty()) return false;
        ItemStack[] stacks = ing.getItems();
        if (stacks.length == 0) return false;
        for (ItemStack stack : stacks) {
            if (stack.is(ItemTags.PLANKS)) return true;
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if ("minecraft".equals(itemId.getNamespace()) && itemId.getPath().endsWith("_planks")) {
                return true;
            }
        }
        return false;
    }

    private static Ingredient upgradePlankIngredient(Ingredient ing, TagKey<Item> fallbackTag, String stagePrefix) {
        if (!isPlankIngredient(ing)) return ing;
        ItemStack[] stacks = ing.getItems();
        if (stacks.length == 1) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stacks[0].getItem());
            String path = itemId.getPath();
            if ("minecraft".equals(itemId.getNamespace()) && path.endsWith("_planks")) {
                String wood = path.substring(0, path.length() - "_planks".length());
                if (WoodworkingCatalog.WOOD_IDS.contains(wood)) {
                    Item target = BuiltInRegistries.ITEM.get(
                            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, stagePrefix + "_" + wood + "_plank")
                    );
                    if (target != net.minecraft.world.item.Items.AIR) {
                        return Ingredient.of(target);
                    }
                }
            }
        }
        return Ingredient.of(fallbackTag);
    }

    private static boolean looksWooden(String path) {
        for (String kw : WOOD_KEYWORDS) {
            if (path.contains(kw)) return true;
        }
        return false;
    }

    private static boolean needsGlue(String path) {
        for (String kw : GLUE_KEYWORDS) {
            if (path.contains(kw)) return true;
        }
        return false;
    }
}
