package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.wood.ModWoodRegistry;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI category showing wood log chopping on the Chopping Block (stump) with an axe,
 * including the 1-drumstick hunger cost and 50% sawdust byproduct.
 */
public class ChoppingJeiCategory implements IRecipeCategory<ChoppingJeiCategory.ChoppingRecipe> {
    public static final RecipeType<ChoppingRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "chopping", ChoppingRecipe.class);

    private static final TagKey<Item> AXE_TOOL_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/axe"));
    private static final ResourceLocation FOOD_FULL_ICON = ResourceLocation.withDefaultNamespace("hud/food_full");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 72;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable foodFullIcon;

    public record ChoppingRecipe(ItemStack log, ItemStack planks) {
    }

    public ChoppingJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(StationCatalog.CHOPPING_BLOCK.get());
        this.foodFullIcon = guiHelper.createDrawableSprite(FOOD_FULL_ICON, 9, 9);
    }

    @Override
    public RecipeType<ChoppingRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("砧木劈砍");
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
    public void setRecipe(IRecipeLayoutBuilder builder, ChoppingRecipe recipe, IFocusGroup focuses) {
        // Input log resting visually above the chopping block
        builder.addSlot(RecipeIngredientRole.INPUT, 18, 12)
                .addItemStack(recipe.log())
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 18, 32)
                .addItemStack(new ItemStack(StationCatalog.CHOPPING_BLOCK.get()))
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("先将原木右键放到砧木上")));

        // Required axe
        builder.addSlot(RecipeIngredientRole.CATALYST, 56, 10)
                .addIngredients(Ingredient.of(AXE_TOOL_TAG))
                .setStandardSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("手持斧头右键劈砍（消耗 1 耐久）")));

        // Primary output: 2x planks
        builder.addSlot(RecipeIngredientRole.OUTPUT, 118, 22)
                .addItemStack(recipe.planks())
                .setOutputSlotBackground();

        // Byproduct: 50% sawdust
        builder.addSlot(RecipeIngredientRole.OUTPUT, 146, 22)
                .addItemStack(new ItemStack(GrittyItems.SAWDUST.get(), 1))
                .setStandardSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("副产物概率：50%")));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ChoppingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(40).setPosition(82, 23);
        builder.addDrawable(this.foodFullIcon).setPosition(84, 43);
    }

    @Override
    public void draw(ChoppingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, "-1格", 96, 44, 0xFF6B4226, false);
        g.drawString(font, "50%", 145, 42, 0xFF555555, false);
        g.fill(4, 56, WIDTH - 4, 57, 0x33000000);
        g.drawString(font, "原木放砧木上，斧头右键劈开(耗1格饱食)", 6, 60, 0xFF404040, false);
    }

    public static List<ChoppingRecipe> buildRecipes() {
        List<ChoppingRecipe> list = new ArrayList<>();
        String[][] vanilla = {
                {"oak_log", "oak_planks"},
                {"spruce_log", "spruce_planks"},
                {"birch_log", "birch_planks"},
                {"jungle_log", "jungle_planks"},
                {"acacia_log", "acacia_planks"},
                {"dark_oak_log", "dark_oak_planks"},
                {"mangrove_log", "mangrove_planks"},
                {"cherry_log", "cherry_planks"},
                {"crimson_stem", "crimson_planks"},
                {"warped_stem", "warped_planks"},
                {"bamboo_block", "bamboo_planks"}
        };
        for (String[] pair : vanilla) {
            Item log = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(pair[0]));
            Item plank = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(pair[1]));
            if (log != Items.AIR && plank != Items.AIR) {
                list.add(new ChoppingRecipe(new ItemStack(log), new ItemStack(plank, 2)));
            }
        }
        for (ModWoodRegistry.ModWoodEntry entry : ModWoodRegistry.all()) {
            Item log = entry.log().asItem();
            Item plank = entry.planks().asItem();
            if (log != Items.AIR && plank != Items.AIR) {
                list.add(new ChoppingRecipe(new ItemStack(log), new ItemStack(plank, 2)));
            }
        }
        return list;
    }
}
