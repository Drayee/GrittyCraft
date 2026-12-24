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
 * Layout: auxiliary materials on the left of the 2x2/3x3 grid, the animated progress arrow in the
 * middle (crafting time below it), the result centered on the middle grid row with the required
 * tool slot to its right, and the hunger cost (drumstick icons) in the top-right corner.
 * Grid size follows the recipe tier: tier 1/2 workbenches use 2x2, tier 3+ use 3x3.
 */
public class WorkbenchRecipeCategory implements IRecipeCategory<WorkbenchCraftingRecipe> {
    public static final RecipeType<WorkbenchCraftingRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "workbench", WorkbenchCraftingRecipe.class);

    private static final ResourceLocation FOOD_FULL_ICON = ResourceLocation.withDefaultNamespace("hud/food_full");
    private static final ResourceLocation FOOD_HALF_ICON = ResourceLocation.withDefaultNamespace("hud/food_half");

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
    private static final int HUNGER_STEP = 8;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable foodFullIcon;
    private final IDrawable foodHalfIcon;

    public WorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(GrittyItems.DIRT_WORKBENCH.get());
        this.foodFullIcon = guiHelper.createDrawableSprite(FOOD_FULL_ICON, 9, 9);
        this.foodHalfIcon = guiHelper.createDrawableSprite(FOOD_HALF_ICON, 9, 9);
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
        int gridSize = recipe.tier() <= 2 ? 2 : 3;
        // Always draw the full grid (empty cells still show their slot background)
        IRecipeSlotBuilder[] grid = new IRecipeSlotBuilder[gridSize * gridSize];
        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                grid[row * gridSize + col] = builder.addSlot(RecipeIngredientRole.INPUT,
                        GRID_X + col * SLOT, GRID_Y + row * SLOT).setStandardSlotBackground();
            }
        }
        if (recipe instanceof WorkbenchShapedRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            NonNullList<Ingredient> ingredients = shaped.getIngredients();
            for (int row = 0; row < height && row < gridSize; row++) {
                for (int col = 0; col < width && col < gridSize; col++) {
                    Ingredient ingredient = ingredients.get(col + row * width);
                    if (!ingredient.isEmpty()) {
                        grid[row * gridSize + col].addIngredients(ingredient);
                    }
                }
            }
        } else if (recipe instanceof WorkbenchShapelessRecipe shapeless) {
            NonNullList<Ingredient> ingredients = shapeless.ingredientsList();
            for (int i = 0; i < ingredients.size() && i < grid.length; i++) {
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

        // Auxiliary materials: left column beside the grid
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

        double hunger = recipe.hunger();
        if (hunger > 0.0) {
            // Vanilla HUD scale: one drumstick icon = 2 hunger points (half icon = 1 point)
            int full = (int) Math.floor(hunger / 2.0);
            double remainder = hunger - full * 2.0;
            boolean extraFull = remainder >= 1.5;
            boolean half = !extraFull && remainder >= 0.5;
            int fullCount = Math.min(10, full + (extraFull ? 1 : 0));
            int iconCount = Math.min(10, fullCount + (half ? 1 : 0));
            int rowWidth = (iconCount - 1) * HUNGER_STEP + 9;
            int startX = WIDTH - 4 - rowWidth;
            for (int i = 0; i < fullCount; i++) {
                builder.addDrawable(this.foodFullIcon).setPosition(startX + i * HUNGER_STEP, HUNGER_Y);
            }
            if (half && iconCount > fullCount) {
                builder.addDrawable(this.foodHalfIcon).setPosition(startX + fullCount * HUNGER_STEP, HUNGER_Y);
            }
        }
    }
}
