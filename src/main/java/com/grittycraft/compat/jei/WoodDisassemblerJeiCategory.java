package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.machine.WoodDisassemblerRecipes.WoodDisassemblerRecipe;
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

import java.util.List;

/**
 * JEI category for {@code grittycraft:wood_disassembler}: displays all dynamically discovered
 * wooden-item disassembly recipes (with ropes/glues/binders/tools filtered out).
 */
public class WoodDisassemblerJeiCategory implements IRecipeCategory<WoodDisassemblerRecipe> {
    public static final RecipeType<WoodDisassemblerRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "wood_disassembler", WoodDisassemblerRecipe.class);

    private static final ResourceLocation GUI_TEX =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/gui_wood_disassembler.png");

    private final IDrawable background;
    private final IDrawable icon;

    public WoodDisassemblerJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(GUI_TEX, 20, 12, 134, 64);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(FurnitureCatalog.WOOD_DISASSEMBLER.get()));
    }

    @Override
    public RecipeType<WoodDisassemblerRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.grittycraft.wood_disassembler");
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
    public void setRecipe(IRecipeLayoutBuilder builder, WoodDisassemblerRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 10, 23).addItemStack(recipe.input());
        List<ItemStack> outputs = recipe.outputs();
        for (int i = 0; i < Math.min(9, outputs.size()); i++) {
            int col = i % 3;
            int row = i / 3;
            builder.addSlot(RecipeIngredientRole.OUTPUT, 72 + col * 18, 5 + row * 18)
                    .addItemStack(outputs.get(i));
        }
    }

    @Override
    public void draw(WoodDisassemblerRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g,
                     double mouseX, double mouseY) {
        int secs = Math.max(1, recipe.processTicks() / 20);
        g.drawString(Minecraft.getInstance().font, secs + "s", 40, 44, 0xFFE0E0E0, false);
    }
}
