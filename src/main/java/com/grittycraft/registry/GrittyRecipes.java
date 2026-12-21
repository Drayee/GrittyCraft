package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.recipe.WorkbenchRecipe;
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

    public static final RegistryObject<RecipeSerializer<WorkbenchRecipe>> WORKBENCH_SERIALIZER =
            SERIALIZERS.register("workbench", WorkbenchRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<WorkbenchRecipe>> WORKBENCH_TYPE =
            TYPES.register("workbench", () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "workbench")));

    private GrittyRecipes() {
    }
}
