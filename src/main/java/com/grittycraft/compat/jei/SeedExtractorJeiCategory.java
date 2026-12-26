package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.machine.SeedExtractorRecipes.SeedExtractorRecipe;
import com.grittycraft.station.FurnitureCatalog;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * JEI category for {@code grittycraft:seed_extractor}: displays all dynamically discovered
 * crop-to-seed recipes across vanilla and all installed mods.
 */
public class SeedExtractorJeiCategory implements IRecipeCategory<SeedExtractorRecipe> {
    public static final RecipeType<SeedExtractorRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "seed_extractor", SeedExtractorRecipe.class);

    private static final ResourceLocation GUI_TEX =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/gui_seed_extractor.png");

    private final IDrawable background;
    private final IDrawable icon;

    public SeedExtractorJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(GUI_TEX, 26, 16, 118, 56);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(FurnitureCatalog.SEED_EXTRACTOR.get()));
    }

    @Override
    public RecipeType<SeedExtractorRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.grittycraft.seed_extractor");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SeedExtractorRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 18, 18).addItemStack(recipe.input());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 83, 8).addItemStack(recipe.primaryOutput());
        if (!recipe.secondaryOutput().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 83, 30).addItemStack(recipe.secondaryOutput());
        }
    }

    @Override
    public void draw(SeedExtractorRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g,
                     double mouseX, double mouseY) {
        if (!recipe.secondaryOutput().isEmpty()) {
            int pct = Math.round(recipe.secondaryChance() * 100);
            g.drawString(Minecraft.getInstance().font, pct + "%", 102, 34, 0xFF404040, false);
        }
        int secs = Math.max(1, recipe.processTicks() / 20);
        g.drawString(Minecraft.getInstance().font, secs + "s", 48, 38, 0xFF404040, false);
    }
}
