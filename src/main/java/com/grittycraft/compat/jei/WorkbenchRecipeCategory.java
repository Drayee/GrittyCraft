package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.recipe.WorkbenchExtra;
import com.grittycraft.recipe.WorkbenchShapedRecipe;
import com.grittycraft.recipe.WorkbenchShapelessRecipe;
import com.grittycraft.registry.GrittyItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Locale;

/**
 * JEI category for the GrittyCraft workbench recipes. Shows the 3x3 pattern, the required tool
 * (if any), auxiliary extras, the result and the recipe metadata (time / tool / hunger / tier).
 */
public class WorkbenchRecipeCategory implements IRecipeCategory<WorkbenchCraftingRecipe> {
    public static final RecipeType<WorkbenchCraftingRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "workbench", WorkbenchCraftingRecipe.class);

    private static final int WIDTH = 176;
    private static final int HEIGHT = 148;

    private static final int GRID_X = 20;
    private static final int GRID_Y = 18;
    private static final int SLOT = 18;
    private static final int ARROW_X = 82;
    private static final int ARROW_Y = 38;
    private static final int OUT_X = 112;
    private static final int OUT_Y = 28;
    private static final int TOOL_X = 140;
    private static final int TOOL_Y = 28;
    private static final int EXTRA_X = 20;
    private static final int EXTRA_Y = 84;
    private static final int INFO_X = 20;
    private static final int INFO_Y = 108;

    private final IDrawable background;
    private final IDrawable icon;

    public WorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(GrittyItems.DIRT_WORKBENCH.get());
    }

    @Override
    public RecipeType<WorkbenchCraftingRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.grittycraft.workbench.title");
    }

    @Override
    public IDrawable getBackground() {
        return this.background;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, WorkbenchCraftingRecipe recipe, IFocusGroup focuses) {
        // Always draw a full 3x3 grid (empty cells still show their slot background)
        IRecipeSlotBuilder[] grid = new IRecipeSlotBuilder[9];
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                grid[row * 3 + col] = builder.addSlot(RecipeIngredientRole.INPUT,
                        GRID_X + col * SLOT, GRID_Y + row * SLOT).setStandardSlotBackground();
            }
        }
        if (recipe instanceof WorkbenchShapedRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            NonNullList<Ingredient> ingredients = shaped.getIngredients();
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    Ingredient ingredient = ingredients.get(col + row * width);
                    if (!ingredient.isEmpty()) {
                        grid[row * 3 + col].addIngredients(ingredient);
                    }
                }
            }
        } else if (recipe instanceof WorkbenchShapelessRecipe shapeless) {
            NonNullList<Ingredient> ingredients = shapeless.ingredientsList();
            for (int i = 0; i < ingredients.size() && i < 9; i++) {
                if (!ingredients.get(i).isEmpty()) {
                    grid[i].addIngredients(ingredients.get(i));
                }
            }
        }

        if (recipe.toolTagId().isPresent()) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, recipe.toolTagId().get());
            builder.addSlot(RecipeIngredientRole.INPUT, TOOL_X, TOOL_Y)
                    .addIngredients(Ingredient.of(tag))
                    .setStandardSlotBackground();
        }

        List<WorkbenchExtra> extras = recipe.extras();
        for (int i = 0; i < extras.size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, EXTRA_X + i * SLOT, EXTRA_Y)
                    .addIngredients(extras.get(i).ingredient())
                    .setStandardSlotBackground();
        }

        Minecraft minecraft = Minecraft.getInstance();
        ItemStack result = recipe.getResultItem(minecraft.level.registryAccess());
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUT_X, OUT_Y)
                .addItemStack(result)
                .setOutputSlotBackground();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, WorkbenchCraftingRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(ARROW_X, ARROW_Y);
        int y = INFO_Y;
        int width = WIDTH - INFO_X - 4;
        builder.addText(Component.translatable("jei.grittycraft.workbench.time",
                String.format(Locale.ROOT, "%.1f", recipe.time() / 20.0F)), INFO_X, y, width, 10);
        y += 10;
        if (recipe.toolTagId().isPresent()) {
            String path = recipe.toolTagId().get().getPath();
            String toolName = path.substring(path.lastIndexOf('/') + 1);
            builder.addText(Component.translatable("jei.grittycraft.workbench.tool",
                    Component.translatable("tag.grittycraft.tools." + toolName)), INFO_X, y, width, 10);
            y += 10;
        }
        if (recipe.hunger() > 0) {
            builder.addText(Component.translatable("jei.grittycraft.workbench.hunger", recipe.hunger()),
                    INFO_X, y, width, 10);
            y += 10;
        }
        builder.addText(Component.translatable("jei.grittycraft.workbench.tier", recipe.tier()), INFO_X, y, width, 10);
        y += 10;
        for (WorkbenchExtra extra : recipe.extras()) {
            if (extra.count() > 1) {
                builder.addText(Component.translatable("jei.grittycraft.workbench.extra", extra.count()),
                        INFO_X, y, width, 10);
                y += 10;
            }
        }
    }
}
