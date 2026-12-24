package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.recipe.SieveRecipe;
import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.recipe.WorkbenchShapedRecipe;
import com.grittycraft.recipe.WorkbenchShapelessRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class GrittyRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, GrittyCraft.MODID);
    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WorkbenchShapedRecipe>> WORKBENCH_SHAPED_SERIALIZER =
            SERIALIZERS.register("workbench_shaped", WorkbenchShapedRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WorkbenchShapelessRecipe>> WORKBENCH_SHAPELESS_SERIALIZER =
            SERIALIZERS.register("workbench_shapeless", WorkbenchShapelessRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<WorkbenchCraftingRecipe>> WORKBENCH_TYPE =
            TYPES.register("workbench", () -> RecipeType.<WorkbenchCraftingRecipe>simple(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "workbench")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SieveRecipe>> SIEVE_SERIALIZER =
            SERIALIZERS.register("sieve", SieveRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SieveRecipe>> SIEVE_TYPE =
            TYPES.register("sieve", () -> RecipeType.<SieveRecipe>simple(
                    ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "sieve")));

    private GrittyRecipes() {
    }
}
