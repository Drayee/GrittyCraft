package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.metallurgy.FoundryCatalog;
import com.grittycraft.metallurgy.MoltenBucketItem;
import com.grittycraft.metallurgy.MoltenMetal;
import com.grittycraft.metallurgy.MoltenMetalCatalog;
import com.grittycraft.multiblock.MultiblockCatalog;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI category for multiblock furnaces (Brick Kiln / Coke Oven, Obsidian-Basalt Furnace,
 * Blast Furnace, Advanced Electric Blast Furnace). Single-mineral smelting only — no alloying.
 */
public class MultiblockFurnaceJeiCategory implements IRecipeCategory<MultiblockFurnaceJeiCategory.FurnaceEntry> {
    public static final RecipeType<FurnaceEntry> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "multiblock_furnace", FurnaceEntry.class);

    private static final int WIDTH = 180;
    private static final int HEIGHT = 76;

    private final IDrawable background;
    private final IDrawable icon;

    public record FurnaceEntry(
            Ingredient input,
            ItemStack output,
            ItemStack byproduct,
            boolean cokeOven,
            MoltenMetal molten,
            int amountMb,
            int minHeat,
            String note
    ) {
    }

    public MultiblockFurnaceJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(StationCatalog.BLAST_FURNACE_CONTROLLER.get());
    }

    @Override
    public RecipeType<FurnaceEntry> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("多方块冶炼");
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
    public void setRecipe(IRecipeLayoutBuilder builder, FurnaceEntry recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 18)
                .addIngredients(recipe.input())
                .setStandardSlotBackground();

        if (recipe.cokeOven()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 44, 18)
                    .addItemStack(new ItemStack(MultiblockCatalog.COKE_OVEN.get()))
                    .addRichTooltipCallback((v, t) -> t.add(Component.literal("仅限焦炉（5 分钟/个，不可在砖窑烧制）")));
        } else {
            builder.addSlot(RecipeIngredientRole.CATALYST, 44, 18)
                    .addItemStacks(List.of(
                            new ItemStack(StationCatalog.BLAST_FURNACE_CONTROLLER.get()),
                            new ItemStack(MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get())))
                    .addRichTooltipCallback((v, t) -> {
                        t.add(Component.literal("需炉温 ≥ " + recipe.minHeat() + " K"));
                        t.add(Component.literal("仅限单种矿物冶炼，不可合金"));
                    });
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 118, 18)
                .addItemStack(recipe.output())
                .setOutputSlotBackground();

        if (!recipe.byproduct().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 146, 18)
                    .addItemStack(recipe.byproduct())
                    .setStandardSlotBackground()
                    .addRichTooltipCallback((v, t) -> t.add(Component.literal(
                            recipe.cokeOven()
                                    ? "焦炉副产物（另副产煤焦油 30%、杂酚油 10mB/煤 或 5mB/木）"
                                    : "副产物（添加熔剂可增产 50% 并减少炉渣）"
                    )));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, FurnaceEntry recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(recipe.cokeOven() ? 80 : 60).setPosition(78, 19);
    }

    @Override
    public void draw(FurnaceEntry recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        if (!recipe.cokeOven() && recipe.molten() != null) {
            int col = 0xFF000000 | (recipe.molten().color() & 0x00FFFFFF);
            g.fill(118, 39, 134, 44, col);
            g.drawString(font, recipe.minHeat() + "K  " + recipe.amountMb() + "mB", 68, 41, 0xFFB7410E, false);
        } else {
            g.drawString(font, "焦炉 · 5分钟", 68, 41, 0xFF555555, false);
        }
        g.fill(4, 56, WIDTH - 4, 57, 0x33000000);
        g.drawString(font, recipe.note(), 6, 62, 0xFF404040, false);
    }

    public static List<FurnaceEntry> buildRecipes() {
        List<FurnaceEntry> list = new ArrayList<>();

        // 1. Coke Oven recipes (coke oven ONLY; yields creosote, coal tar, coke ash)
        ItemStack slag = new ItemStack(FoundryCatalog.SLAG.get());
        ItemStack cokeAsh = new ItemStack(FoundryCatalog.COKE_ASH.get());
        list.add(new FurnaceEntry(
                Ingredient.of(Items.COAL), new ItemStack(FoundryCatalog.COKE.get()), cokeAsh,
                true, null, 10, 0, "煤炭 → 焦炭（5分钟 · 杂酚油10mB · 煤焦油30% · 焦炉灰25%）"));
        list.add(new FurnaceEntry(
                Ingredient.of(ItemTags.LOGS), new ItemStack(Items.CHARCOAL), cokeAsh,
                true, null, 5, 0, "原木 → 木炭（5分钟 · 杂酚油5mB · 焦炉灰25%）"));
        Item bitCoalOre = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "bituminous_coal_ore"));
        Item bitCoalShard = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "bituminous_coal_shard"));
        if (bitCoalOre != Items.AIR) {
            list.add(new FurnaceEntry(Ingredient.of(bitCoalOre), new ItemStack(FoundryCatalog.COKE.get()), cokeAsh,
                    true, null, 10, 0, "烟煤矿 → 焦炭（5分钟 · 杂酚油10mB · 煤焦油30% · 焦炉灰25%）"));
        }
        if (bitCoalShard != Items.AIR) {
            list.add(new FurnaceEntry(Ingredient.of(bitCoalShard), new ItemStack(FoundryCatalog.COKE.get()), cokeAsh,
                    true, null, 10, 0, "烟煤碎片 → 焦炭（5分钟 · 杂酚油10mB · 煤焦油30% · 焦炉灰25%）"));
        }

        // 2. Molten single-mineral smelting recipes
        String[] vanillaInputs = {"iron_ore", "raw_iron", "copper_ore", "raw_copper", "gold_ore", "raw_gold"};
        for (String path : vanillaInputs) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(path));
            if (item != Items.AIR) addMoltenEntry(list, new ItemStack(item), slag);
        }
        String[] modPrefixes = {
                "hematite", "magnetite", "limonite", "chalcopyrite", "chalcocite", "malachite",
                "cassiterite", "galena", "sphalerite", "argentite", "bauxite", "pentlandite",
                "chromite", "wolframite", "pyrolusite", "ilmenite"
        };
        for (String ore : modPrefixes) {
            for (String full : new String[]{ore + "_ore", "raw_" + ore, ore + "_shard"}) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, full));
                if (item != Items.AIR) addMoltenEntry(list, new ItemStack(item), slag);
            }
        }
        return list;
    }

    private static void addMoltenEntry(List<FurnaceEntry> list, ItemStack input, ItemStack slag) {
        MoltenMetalCatalog.SmeltResult sr = MoltenMetalCatalog.resolveSmelting(input);
        if (sr == null || sr.metal().isSlag()) return;
        list.add(new FurnaceEntry(
                Ingredient.of(input),
                MoltenBucketItem.create(sr.metal(), sr.amountMb()),
                sr.slagMb() > 0 ? slag : ItemStack.EMPTY,
                false, sr.metal(), sr.amountMb(), sr.minHeat(),
                "单种矿物冶炼，不可合金（熔剂+50%产率）"
        ));
    }
}
