package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.processing.SieveBlock;
import com.grittycraft.recipe.SieveRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.providers.number.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * JEI category for GrittyCraft's own tiered Sieve recipes (both Hand Sieve and Placed Sieve),
 * featuring the animated sifting debris sprite, required mesh tier, drop chance, and hunger/time notes.
 */
public class SieveJeiCategory implements IRecipeCategory<SieveRecipe> {
    public static final RecipeType<SieveRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "sieve", SieveRecipe.class);

    private static final ResourceLocation PROGRESS_TEX =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/hand_sieve_progress.png");

    private static final int WIDTH = 180;
    private static final int HEIGHT = 72;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableAnimated siftAnim;

    public SieveJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(ProcessingCatalog.HAND_SIEVE.get());
        this.siftAnim = guiHelper.drawableBuilder(PROGRESS_TEX, 0, 0, 16, 16)
                .setTextureSize(16, 16)
                .buildAnimated(50, IDrawableAnimated.StartDirection.TOP, false);
    }

    @Override
    public RecipeType<SieveRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("筛网筛选");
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
    public void setRecipe(IRecipeLayoutBuilder builder, SieveRecipe recipe, IFocusGroup focuses) {
        // Input material
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 18)
                .addIngredients(recipe.ingredient())
                .setStandardSlotBackground();

        // Qualifying meshes (tier >= minMeshLevel)
        List<ItemStack> meshes = new ArrayList<>();
        for (SieveBlock.MeshType type : SieveBlock.MeshType.values()) {
            if (type.level() >= recipe.minMeshLevel()) {
                meshes.add(SieveBlock.meshStack(type));
            }
        }
        builder.addSlot(RecipeIngredientRole.CATALYST, 44, 18)
                .addItemStacks(meshes)
                .setStandardSlotBackground()
                .addRichTooltipCallback((v, t) ->
                        t.add(Component.literal("需要 " + meshTierName(recipe.minMeshLevel()) + " 及以上筛网")));

        // Output drop
        String chanceStr = formatDropChance(recipe.resultAmount());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 134, 18)
                .addItemStack(recipe.result())
                .setOutputSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("掉落概率/数量：" + chanceStr)));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, SieveRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(60).setPosition(98, 19);
    }

    @Override
    public void draw(SieveRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        // Animated falling debris icon between mesh and arrow
        this.siftAnim.draw(g, 74, 19);
        g.drawString(font, formatDropChance(recipe.resultAmount()), 124, 39, 0xFF2E7D32, false);
        g.fill(4, 54, WIDTH - 4, 55, 0x33000000);
        g.drawString(font, "手持:10s耗1格饱食 | 放置台:不耗饱食", 6, 60, 0xFF404040, false);
    }

    private static String meshTierName(int level) {
        return switch (level) {
            case 1 -> "简易";
            case 2 -> "金属";
            case 3 -> "合金";
            case 4 -> "高级";
            default -> "基础";
        };
    }

    private static String formatDropChance(NumberProvider provider) {
        if (provider instanceof BinomialDistributionGenerator bin) {
            if (bin.n() instanceof ConstantValue nVal && bin.p() instanceof ConstantValue pVal) {
                float p = pVal.value();
                int n = Math.round(nVal.value());
                String pct = p < 0.01F
                        ? String.format(Locale.ROOT, "%.2f%%", p * 100.0F)
                        : String.format(Locale.ROOT, "%.1f%%", p * 100.0F);
                return n > 1 ? n + "×" + pct : pct;
            }
        } else if (provider instanceof ConstantValue c) {
            return "×" + Math.round(c.value());
        } else if (provider instanceof UniformGenerator u) {
            if (u.min() instanceof ConstantValue min && u.max() instanceof ConstantValue max) {
                return Math.round(min.value()) + "~" + Math.round(max.value());
            }
        }
        return "概率掉落";
    }
}
