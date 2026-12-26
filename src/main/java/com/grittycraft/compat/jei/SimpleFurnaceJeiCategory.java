package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.metallurgy.MoltenBucketItem;
import com.grittycraft.metallurgy.MoltenMetal;
import com.grittycraft.metallurgy.MoltenMetalCatalog;
import com.grittycraft.station.SimpleFurnaceType;
import com.grittycraft.station.StationCatalog;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI category for single-block furnace molten-metal smelting (obsidian / basalt furnaces),
 * showing that an empty bucket is required in the right output slot to collect the molten metal.
 */
public class SimpleFurnaceJeiCategory implements IRecipeCategory<SimpleFurnaceJeiCategory.MoltenBucketRecipe> {
    public static final RecipeType<MoltenBucketRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "simple_furnace_molten", MoltenBucketRecipe.class);

    private static final int WIDTH = 180;
    private static final int HEIGHT = 72;

    private final IDrawable background;
    private final IDrawable icon;

    public record MoltenBucketRecipe(
            Ingredient input,
            ItemStack outputBucket,
            MoltenMetal metal,
            int amountMb
    ) {
    }

    public SimpleFurnaceJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(StationCatalog.OBSIDIAN_FURNACE.get());
    }

    @Override
    public RecipeType<MoltenBucketRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("熔融出桶");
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
    public void setRecipe(IRecipeLayoutBuilder builder, MoltenBucketRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 18)
                .addIngredients(recipe.input())
                .setStandardSlotBackground();

        builder.addSlot(RecipeIngredientRole.INPUT, 38, 18)
                .addItemStack(new ItemStack(Items.BUCKET))
                .setStandardSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("必须将空桶放入右侧输出槽")));

        builder.addSlot(RecipeIngredientRole.CATALYST, 66, 18)
                .addItemStacks(List.of(
                        new ItemStack(StationCatalog.OBSIDIAN_FURNACE.get()),
                        new ItemStack(StationCatalog.BASALT_FURNACE.get())))
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("需使用黑曜石炉或玄武岩炉")));

        builder.addSlot(RecipeIngredientRole.OUTPUT, 138, 18)
                .addItemStack(recipe.outputBucket())
                .setOutputSlotBackground();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MoltenBucketRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(SimpleFurnaceType.OBSIDIAN.cookTicks / 2).setPosition(98, 19);
    }

    @Override
    public void draw(MoltenBucketRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        // Color swatch of the molten metal
        int col = 0xFF000000 | (recipe.metal().color() & 0x00FFFFFF);
        g.fill(138, 39, 154, 44, col);
        g.drawString(font, recipe.amountMb() + " mB", 92, 39, 0xFF8C3B1A, false);
        g.fill(4, 54, WIDTH - 4, 55, 0x33000000);
        g.drawString(font, "右侧输出槽须放空桶，完成后右键倒入浇筑", 6, 60, 0xFF404040, false);
    }

    public static List<MoltenBucketRecipe> buildRecipes() {
        List<MoltenBucketRecipe> list = new ArrayList<>();
        String[] sampleOres = {
                "iron_ore", "raw_iron", "copper_ore", "raw_copper", "gold_ore", "raw_gold"
        };
        for (String path : sampleOres) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(path));
            if (item != Items.AIR) {
                addIfSmeltable(list, new ItemStack(item));
            }
        }
        String[] modPrefixes = {
                "hematite", "magnetite", "limonite", "chalcopyrite", "chalcocite", "malachite",
                "cassiterite", "galena", "sphalerite", "argentite", "bauxite", "pentlandite",
                "chromite", "wolframite", "pyrolusite", "ilmenite"
        };
        for (String ore : modPrefixes) {
            Item oreItem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, ore + "_ore"));
            Item rawItem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "raw_" + ore));
            Item shardItem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, ore + "_shard"));
            if (oreItem != Items.AIR) addIfSmeltable(list, new ItemStack(oreItem));
            if (rawItem != Items.AIR) addIfSmeltable(list, new ItemStack(rawItem));
            if (shardItem != Items.AIR) addIfSmeltable(list, new ItemStack(shardItem));
        }
        return list;
    }

    private static void addIfSmeltable(List<MoltenBucketRecipe> list, ItemStack input) {
        MoltenMetalCatalog.SmeltResult sr = MoltenMetalCatalog.resolveSmelting(input);
        if (sr == null || sr.metal().isSlag()) return;
        list.add(new MoltenBucketRecipe(
                Ingredient.of(input),
                MoltenBucketItem.create(sr.metal(), sr.amountMb()),
                sr.metal(),
                sr.amountMb()
        ));
    }
}
