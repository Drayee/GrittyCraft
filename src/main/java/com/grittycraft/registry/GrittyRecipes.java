package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.recipe.WorkbenchShapedRecipe;
import com.grittycraft.recipe.WorkbenchShapelessRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class GrittyRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, GrittyCraft.MODID);
    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, GrittyCraft.MODID);

    public static final RegistryObject<RecipeSerializer<WorkbenchShapedRecipe>> WORKBENCH_SHAPED_SERIALIZER =
            SERIALIZERS.register("workbench_shaped", WorkbenchShapedRecipe.Serializer::new);

    public static final RegistryObject<RecipeSerializer<WorkbenchShapelessRecipe>> WORKBENCH_SHAPELESS_SERIALIZER =
            SERIALIZERS.register("workbench_shapeless", WorkbenchShapelessRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<WorkbenchCraftingRecipe>> WORKBENCH_TYPE =
            TYPES.register("workbench", () -> RecipeType.<WorkbenchCraftingRecipe>simple(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "workbench")));

    private GrittyRecipes() {
    }
}
