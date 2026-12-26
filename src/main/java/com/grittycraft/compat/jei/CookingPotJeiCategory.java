package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.cooking.CookingCatalog;
import com.grittycraft.multiblock.MultiblockCatalog;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/**
 * JEI category for Cooking Pot recipes (Stone Pot & Iron Pot placed on Pot Stand over heat).
 * Visually shows the required 3-layer stack (Pot -> Pot Stand -> Heat Source) and step-by-step flow.
 */
public class CookingPotJeiCategory implements IRecipeCategory<CookingPotJeiCategory.CookingPotRecipe> {
    public static final RecipeType<CookingPotRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "cooking_pot", CookingPotRecipe.class);

    private static final int WIDTH = 180;
    private static final int HEIGHT = 82;

    private final IDrawable background;
    private final IDrawable icon;

    public record CookingPotRecipe(Ingredient ingredient, ItemStack output, String desc) {
    }

    public CookingPotJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(CookingCatalog.STONE_POT.get());
    }

    @Override
    public RecipeType<CookingPotRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("锅具烹饪");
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
    public void setRecipe(IRecipeLayoutBuilder builder, CookingPotRecipe recipe, IFocusGroup focuses) {
        // Left 3-layer vertical diagram: Pot -> Pot Stand -> Heat Source
        builder.addSlot(RecipeIngredientRole.CATALYST, 8, 4)
                .addItemStacks(List.of(
                        new ItemStack(CookingCatalog.STONE_POT.get()),
                        new ItemStack(CookingCatalog.IRON_POT.get())))
                .addRichTooltipCallback((v, t) -> {
                    t.add(Component.literal("石锅：每次产出 1 份"));
                    t.add(Component.literal("铁锅：每次产出 2 份"));
                });
        builder.addSlot(RecipeIngredientRole.CATALYST, 8, 22)
                .addItemStack(new ItemStack(CookingCatalog.POT_STAND.get()))
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("必须条件：锅只能放置在锅架上方")));
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 8, 40)
                .addItemStacks(List.of(
                        new ItemStack(Items.CAMPFIRE),
                        new ItemStack(Items.SOUL_CAMPFIRE),
                        new ItemStack(Items.MAGMA_BLOCK),
                        new ItemStack(MultiblockCatalog.FIRE_EMBER.get())))
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("下方热源：营火 / 火焰 / 岩浆块 / 余烬火床")));

        // Cooking inputs: Water Bucket + Ingredient + Bowl
        builder.addSlot(RecipeIngredientRole.INPUT, 42, 16)
                .addItemStack(new ItemStack(Items.WATER_BUCKET))
                .setStandardSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("步骤1：空锅右键加水")));
        builder.addSlot(RecipeIngredientRole.INPUT, 64, 16)
                .addIngredients(recipe.ingredient())
                .setStandardSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("步骤2：投入食材烹煮")));
        builder.addSlot(RecipeIngredientRole.INPUT, 86, 16)
                .addItemStack(new ItemStack(Items.BOWL))
                .setStandardSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("步骤3：木碗右键盛出")));

        // Output dish
        builder.addSlot(RecipeIngredientRole.OUTPUT, 144, 16)
                .addItemStack(recipe.output())
                .setOutputSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("石锅出 1 份，铁锅出 2 份")));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CookingPotRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(60).setPosition(110, 17);
    }

    @Override
    public void draw(CookingPotRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        // Draw subtle box around the 3-layer pot setup diagram
        g.fill(5, 2, 27, 59, 0x18000000);
        g.drawString(font, "1.加水  2.投料  3.盛出", 42, 42, 0xFF555555, false);
        g.drawString(font, "铁锅x2", 140, 42, 0xFF2E7D32, false);
        g.fill(4, 62, WIDTH - 4, 63, 0x33000000);
        g.drawString(font, "条件: 锅必须在锅架上，锅架下需热源", 6, 68, 0xFF404040, false);
    }

    public static List<CookingPotRecipe> buildRecipes() {
        return List.of(
                new CookingPotRecipe(
                        Ingredient.of(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS, Items.WHEAT),
                        new ItemStack(CookingCatalog.SEED_PORRIDGE.get()),
                        "谷物/种子熬制"
                ),
                new CookingPotRecipe(
                        Ingredient.of(Items.APPLE, Items.SWEET_BERRIES),
                        new ItemStack(CookingCatalog.APPLE_PORRIDGE.get()),
                        "苹果/甜浆果熬制"
                ),
                new CookingPotRecipe(
                        Ingredient.of(Items.CARROT, Items.POTATO, Items.BEETROOT),
                        new ItemStack(CookingCatalog.VEGETABLE_PORRIDGE.get()),
                        "根茎蔬菜熬制"
                ),
                new CookingPotRecipe(
                        Ingredient.of(ItemTags.FLOWERS),
                        new ItemStack(CookingCatalog.FLOWER_TEA.get()),
                        "任意花朵冲泡"
                )
        );
    }
}
