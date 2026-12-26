package com.grittycraft.wood;

import com.grittycraft.GrittyCraft;
import com.grittycraft.recipe.WorkbenchShapelessRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import java.util.List;
import java.util.Optional;

/**
 * Dynamically generates the 3-step plank processing chain for every discovered external-mod wood species:
 *   mod planks --(axe)--> 2x modded_rough_plank[woodId]
 *   modded_rough_plank[woodId] --(plane)--> modded_planed_plank[woodId]
 *   modded_planed_plank[woodId] --(chisel)--> modded_mortise_plank[woodId]
 */
public final class ModWoodRecipes {
    private static final ResourceLocation TOOL_AXE =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/axe");
    private static final ResourceLocation TOOL_PLANE =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/plane");
    private static final ResourceLocation TOOL_CHISEL =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/chisel");

    private ModWoodRecipes() {
    }

    public static void appendGeneratedRecipes(List<RecipeHolder<?>> recipes) {
        int added = 0;
        for (ModWoodRegistry.ModWoodEntry wood : ModWoodRegistry.all()) {
            String key = wood.id().getNamespace() + "_" + wood.woodName();

            ItemStack roughOut = ModWoodData.withWood(new ItemStack(ModdedWoodCatalog.MODDED_ROUGH_PLANK.get(), 2), wood.id());
            ItemStack planedOut = ModWoodData.withWood(new ItemStack(ModdedWoodCatalog.MODDED_PLANED_PLANK.get(), 1), wood.id());
            ItemStack mortiseOut = ModWoodData.withWood(new ItemStack(ModdedWoodCatalog.MODDED_MORTISE_PLANK.get(), 1), wood.id());

            ItemStack roughIn = roughOut.copyWithCount(1);
            ItemStack planedIn = planedOut.copyWithCount(1);

            recipes.add(new RecipeHolder<>(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "modwood/rough_" + key),
                    new WorkbenchShapelessRecipe(
                            "", CraftingBookCategory.MISC, roughOut,
                            NonNullList.of(Ingredient.EMPTY, Ingredient.of(wood.planks())),
                            60, Optional.of(TOOL_AXE), 0.25, 1, List.of()
                    )
            ));
            recipes.add(new RecipeHolder<>(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "modwood/planed_" + key),
                    new WorkbenchShapelessRecipe(
                            "", CraftingBookCategory.MISC, planedOut,
                            NonNullList.of(Ingredient.EMPTY, DataComponentIngredient.of(false, roughIn)),
                            80, Optional.of(TOOL_PLANE), 0.25, 1, List.of()
                    )
            ));
            recipes.add(new RecipeHolder<>(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "modwood/mortise_" + key),
                    new WorkbenchShapelessRecipe(
                            "", CraftingBookCategory.MISC, mortiseOut,
                            NonNullList.of(Ingredient.EMPTY, DataComponentIngredient.of(false, planedIn)),
                            80, Optional.of(TOOL_CHISEL), 0.5, 1, List.of()
                    )
            ));
            added += 3;
        }
        if (added > 0) {
            GrittyCraft.LOGGER.info("Generated {} dynamic woodworking recipes for external-mod trees", added);
        }
    }
}
