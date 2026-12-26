package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.metallurgy.FoundryCatalog;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.ToolMaterials;
import com.grittycraft.tool.ToolType;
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
 * JEI category documenting world-interaction acquisition methods:
 * <ul>
 *   <li>Block-break gathering (leaves/grass/vines/gravel/dirt -> grass fiber, branch, flint)</li>
 *   <li>Flint stone-grinding (right-click grindable stone with flint -> flint tool blades)</li>
 *   <li>Mortar &amp; Quern crushing/grinding (ores/raw/shards/slag -> shards/metal powders/flux)</li>
 * </ul>
 */
public class WorldAcquisitionJeiCategory implements IRecipeCategory<WorldAcquisitionJeiCategory.AcquisitionRecipe> {
    public static final RecipeType<AcquisitionRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "world_acquisition", AcquisitionRecipe.class);

    private static final int WIDTH = 180;
    private static final int HEIGHT = 72;

    private final IDrawable background;
    private final IDrawable icon;

    public record AcquisitionRecipe(
            Ingredient input,
            Ingredient catalyst,
            ItemStack output,
            String badge,
            String conditionText
    ) {
    }

    public WorldAcquisitionJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(ProcessingCatalog.QUERN.get());
    }

    @Override
    public RecipeType<AcquisitionRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("采集、打磨与研磨");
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
    public void setRecipe(IRecipeLayoutBuilder builder, AcquisitionRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 16, 18)
                .addIngredients(recipe.input())
                .setStandardSlotBackground();

        if (!recipe.catalyst().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 46, 18)
                    .addIngredients(recipe.catalyst())
                    .setStandardSlotBackground();
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 138, 18)
                .addItemStack(recipe.output())
                .setOutputSlotBackground();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, AcquisitionRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(50).setPosition(88, 19);
    }

    @Override
    public void draw(AcquisitionRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, recipe.badge(), 78, 39, 0xFF3A5F8A, false);
        g.fill(4, 54, WIDTH - 4, 55, 0x33000000);
        g.drawString(font, recipe.conditionText(), 6, 60, 0xFF404040, false);
    }

    public static List<AcquisitionRecipe> buildRecipes() {
        List<AcquisitionRecipe> list = new ArrayList<>();

        // 1. World Block-Break Gathering
        list.add(new AcquisitionRecipe(
                Ingredient.of(ItemTags.LEAVES), Ingredient.EMPTY,
                new ItemStack(GrittyItems.SOFT_BRANCH.get()), "破坏 15%",
                "破坏任意树叶掉落软树枝（概率 15%）"));
        list.add(new AcquisitionRecipe(
                Ingredient.of(Items.VINE, Items.GLOW_BERRIES, Items.TWISTING_VINES, Items.WEEPING_VINES), Ingredient.EMPTY,
                new ItemStack(GrittyItems.GRASS_FIBER.get()), "破坏 35%",
                "破坏藤蔓/垂泪藤/缠怨藤掉落草纤维（35%）"));
        list.add(new AcquisitionRecipe(
                Ingredient.of(Items.SHORT_GRASS, Items.FERN), Ingredient.EMPTY,
                new ItemStack(GrittyItems.GRASS_FIBER.get()), "破坏 25%",
                "破坏矮草/蕨类掉落草纤维（概率 25%）"));
        list.add(new AcquisitionRecipe(
                Ingredient.of(Items.TALL_GRASS, Items.LARGE_FERN), Ingredient.EMPTY,
                new ItemStack(GrittyItems.GRASS_FIBER.get()), "破坏 45%",
                "破坏高草/大型蕨掉落草纤维（概率 45%）"));
        list.add(new AcquisitionRecipe(
                Ingredient.of(Items.GRAVEL), Ingredient.EMPTY,
                new ItemStack(Items.FLINT), "破坏 25%",
                "破坏沙砾掉落燧石（概率 25%）"));
        list.add(new AcquisitionRecipe(
                Ingredient.of(Items.DIRT, Items.GRASS_BLOCK, Items.COARSE_DIRT, Items.ROOTED_DIRT), Ingredient.EMPTY,
                new ItemStack(Items.FLINT), "破坏 10%",
                "破坏泥土/草方块掉落燧石（概率 10%）"));

        // 2. Flint Stone-Grinding (right-click stone with flint, 2.0s)
        Ingredient grindStones = Ingredient.of(Items.STONE, Items.COBBLESTONE, Items.DEEPSLATE, Items.ANDESITE, Items.DIORITE, Items.GRANITE);
        for (ToolType type : new ToolType[]{
                ToolType.AXE, ToolType.PICKAXE, ToolType.SHOVEL, ToolType.HOE,
                ToolType.SPEAR, ToolType.DAGGER, ToolType.HAMMER}) {
            list.add(new AcquisitionRecipe(
                    Ingredient.of(Items.FLINT),
                    grindStones,
                    Blades.create(type, ToolMaterials.FLINT),
                    "打磨 2.0s",
                    "手持燧石右键可磨石块，选型打磨 2 秒"));
        }

        // 3. Mortar & Quern Crushing / Grinding
        Ingredient mortarOrQuern = Ingredient.of(ProcessingCatalog.MORTAR.get(), ProcessingCatalog.QUERN.get());
        Ingredient quernOnly = Ingredient.of(ProcessingCatalog.QUERN.get());

        addIfPresent(list, "calcite_ore", mortarOrQuern, new ItemStack(FoundryCatalog.FLUX_POWDER.get(), 3),
                "石臼x3/磨x4", "手持方解石矿右键石臼或石磨碾成助熔粉");
        addIfPresent(list, "calcite_shard", mortarOrQuern, new ItemStack(FoundryCatalog.FLUX_POWDER.get(), 1),
                "石臼x1/磨x2", "手持方解石碎片右键石臼或石磨碾成助熔粉");
        list.add(new AcquisitionRecipe(
                Ingredient.of(FoundryCatalog.SLAG.get()), mortarOrQuern,
                new ItemStack(FoundryCatalog.FLUX_POWDER.get(), 1), "35% 助熔粉",
                "炉渣右键石臼/石磨：35% 助熔粉 / 65% 沙砾"));

        String[][] oreToPowder = {
                {"hematite", "iron_powder"}, {"magnetite", "iron_powder"}, {"limonite", "iron_powder"},
                {"chalcopyrite", "copper_powder"}, {"chalcocite", "copper_powder"}, {"malachite", "copper_powder"},
                {"cassiterite", "tin_powder"}, {"galena", "lead_powder"}, {"sphalerite", "zinc_powder"},
                {"argentite", "silver_powder"}, {"bauxite", "aluminum_powder"}, {"pentlandite", "nickel_powder"},
                {"chromite", "chromium_powder"}, {"wolframite", "tungsten_powder"},
                {"pyrolusite", "manganese_powder"}, {"ilmenite", "titanium_powder"}
        };
        for (String[] pair : oreToPowder) {
            Item ore = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, pair[0] + "_ore"));
            Item raw = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "raw_" + pair[0]));
            Item shard = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, pair[0] + "_shard"));
            Item powder = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, pair[1]));
            if (ore != Items.AIR && shard != Items.AIR) {
                list.add(new AcquisitionRecipe(
                        Ingredient.of(ore), mortarOrQuern,
                        new ItemStack(shard, 2), "石臼/石磨",
                        "矿石右键石臼出2碎片（石磨40%概率出3）"));
            }
            if (raw != Items.AIR && shard != Items.AIR) {
                list.add(new AcquisitionRecipe(
                        Ingredient.of(raw), mortarOrQuern,
                        new ItemStack(shard, 2), "石臼x2/磨x3",
                        "粗矿右键石臼出2碎片，右键石磨出3碎片"));
            }
            if (shard != Items.AIR && powder != Items.AIR) {
                list.add(new AcquisitionRecipe(
                        Ingredient.of(shard), quernOnly,
                        new ItemStack(powder, 1), "石磨研磨",
                        "矿石碎片右键石磨磨成对应金属粉"));
            }
        }
        return list;
    }

    private static void addIfPresent(List<AcquisitionRecipe> list, String itemPath, Ingredient catalyst,
                                     ItemStack output, String badge, String cond) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, itemPath));
        if (item != Items.AIR) {
            list.add(new AcquisitionRecipe(Ingredient.of(item), catalyst, output, badge, cond));
        }
    }
}
