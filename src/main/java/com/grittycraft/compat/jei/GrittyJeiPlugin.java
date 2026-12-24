package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.registry.GrittyRecipes;
import com.grittycraft.workbench.WorkbenchCatalog;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * JEI integration for the GrittyCraft workbench recipes: custom category showing time, tool,
 * hunger cost and workbench tier, plus recipe transfer into the workbench menu.
 */
@JeiPlugin
public class GrittyJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new WorkbenchRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        List<WorkbenchCraftingRecipe> recipes = minecraft.level.getRecipeManager()
                .getAllRecipesFor(GrittyRecipes.WORKBENCH_TYPE.get()).stream()
                .map(holder -> holder.value())
                .toList();
        registration.addRecipes(WorkbenchRecipeCategory.RECIPE_TYPE, recipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(GrittyItems.DIRT_WORKBENCH.get()),
                WorkbenchRecipeCategory.RECIPE_TYPE);
        for (DeferredHolder<Item, Item> item : WorkbenchCatalog.allItems()) {
            registration.addRecipeCatalyst(new ItemStack(item.get()), WorkbenchRecipeCategory.RECIPE_TYPE);
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
                new WorkbenchRecipeTransferHandler(registration.getTransferHelper()),
                WorkbenchRecipeCategory.RECIPE_TYPE);
    }
}
