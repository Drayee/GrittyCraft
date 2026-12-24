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
 * JEI category for the GrittyCraft workbench recipes.
 * Layout: auxiliary materials on the left of the 3x3 grid, the animated progress arrow in the
 * middle (crafting time below it), the result centered on the middle grid row with the required
 * tool slot to its right, and the hunger cost (food icon + count) in the top-right corner.
 */
public class WorkbenchRecipeCategory implements IRecipeCategory<WorkbenchCraftingRecipe> {
    public static final RecipeType<WorkbenchCraftingRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "workbench", WorkbenchCraftingRecipe.class);

    private static final ResourceLocation FOOD_ICON =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/food_full.png");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 78;

    private static final int GRID_X = 34;
    private static final int GRID_Y = 18;
    private static final int SLOT = 18;

    private static final int EXTRA_X = 10;
    private static final int EXTRA_Y = 18;

    private static final int ARROW_X = 96;
    private static final int ARROW_Y = 38;
    private static final int OUT_X = 126;
    private static final int OUT_Y = 36;
    private static final int TOOL_X = 150;
    private static final int TOOL_Y = 36;

    private static final int HUNGER_Y = 4;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable foodIcon;

    public WorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(GrittyItems.DIRT_WORKBENCH.get());
        this.foodIcon = guiHelper.createDrawable(FOOD_ICON, 0, 0, 9, 9);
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

        // Required tool: matched by item tag, placed to the right of the result
        if (recipe.toolTagId().isPresent()) {
            ResourceLocation tagId = recipe.toolTagId().get();
            TagKey<Item> tag = TagKey.create(Registries.ITEM, tagId);
            builder.addSlot(RecipeIngredientRole.INPUT, TOOL_X, TOOL_Y)
                    .addIngredients(Ingredient.of(tag))
                    .setStandardSlotBackground()
                    .addRichTooltipCallback((slotView, tooltip) -> tooltip.add(Component.literal("#" + tagId)));
        }

        // Auxiliary materials: left column beside the 3x3 grid
        List<WorkbenchExtra> extras = recipe.extras();
        for (int i = 0; i < extras.size(); i++) {
            WorkbenchExtra extra = extras.get(i);
            IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT,
                            EXTRA_X, EXTRA_Y + i * SLOT)
                    .addIngredients(extra.ingredient())
                    .setStandardSlotBackground();
            if (extra.count() > 1) {
                slot.addRichTooltipCallback((slotView, tooltip) ->
                        tooltip.add(Component.translatable("jei.grittycraft.workbench.extra", extra.count())));
            }
        }

        Minecraft minecraft = Minecraft.getInstance();
        ItemStack result = recipe.getResultItem(minecraft.level.registryAccess());
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUT_X, OUT_Y)
                .addItemStack(result)
                .setOutputSlotBackground();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, WorkbenchCraftingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(recipe.time()).setPosition(ARROW_X, ARROW_Y);
        int timeY = ARROW_Y + 17;
        builder.addText(Component.translatable("jei.grittycraft.workbench.time",
                String.format(Locale.ROOT, "%.1f", recipe.time() / 20.0F)), ARROW_X, timeY, 40, 9);

        if (recipe.hunger() > 0) {
            // Vanilla HUD-style row of drumsticks in the top-right corner (8px step, right-aligned)
            int count = Math.min(recipe.hunger(), 10);
            int rowWidth = (count - 1) * 8 + 9;
            int startX = WIDTH - 4 - rowWidth;
            for (int i = 0; i < count; i++) {
                builder.addDrawable(this.foodIcon).setPosition(startX + i * 8, HUNGER_Y);
            }
        }
    }
}
