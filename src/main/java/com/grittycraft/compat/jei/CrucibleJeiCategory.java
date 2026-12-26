package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.cooking.CookingCatalog;
import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.registry.StoneCatalog;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI category for Crucible lava melting (crushed stones, cobble, magma blocks -> lava over heat).
 */
public class CrucibleJeiCategory implements IRecipeCategory<CrucibleJeiCategory.CrucibleMeltRecipe> {
    public static final RecipeType<CrucibleMeltRecipe> RECIPE_TYPE =
            RecipeType.create(GrittyCraft.MODID, "crucible_melt", CrucibleMeltRecipe.class);

    private static final int WIDTH = 180;
    private static final int HEIGHT = 76;

    private final IDrawable background;
    private final IDrawable icon;

    public record CrucibleMeltRecipe(ItemStack input, int lavaMb) {
    }

    public CrucibleJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemLike(CookingCatalog.CRUCIBLE.get());
    }

    @Override
    public RecipeType<CrucibleMeltRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("坩埚熔岩");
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
    public void setRecipe(IRecipeLayoutBuilder builder, CrucibleMeltRecipe recipe, IFocusGroup focuses) {
        // Input meltable stone / magma block
        builder.addSlot(RecipeIngredientRole.INPUT, 18, 12)
                .addItemStack(recipe.input())
                .setStandardSlotBackground();

        // Crucible & heat source stack below
        builder.addSlot(RecipeIngredientRole.CATALYST, 50, 12)
                .addItemStack(new ItemStack(CookingCatalog.CRUCIBLE.get()))
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("手持碎石/岩浆块右键投入坩埚")));
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 50, 32)
                .addItemStacks(List.of(
                        new ItemStack(Items.CAMPFIRE),
                        new ItemStack(Items.SOUL_CAMPFIRE),
                        new ItemStack(Items.MAGMA_BLOCK),
                        new ItemStack(Items.LAVA_BUCKET),
                        new ItemStack(MultiblockCatalog.FIRE_EMBER.get())))
                .addRichTooltipCallback((v, t) -> {
                    t.add(Component.literal("热源速度："));
                    t.add(Component.literal("营火/火焰：80 mB/s"));
                    t.add(Component.literal("岩浆块/灵魂火：120 mB/s"));
                    t.add(Component.literal("岩浆/余烬火床：160 mB/s"));
                });

        // Bucket + Lava output
        builder.addSlot(RecipeIngredientRole.OUTPUT, 138, 18)
                .addItemStack(new ItemStack(Items.LAVA_BUCKET))
                .setOutputSlotBackground()
                .addRichTooltipCallback((v, t) -> t.add(Component.literal("满 1000 mB 后用空桶右键舀出岩浆桶")));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CrucibleMeltRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(80).setPosition(90, 19);
    }

    @Override
    public void draw(CrucibleMeltRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, "+" + recipe.lavaMb() + "mB", 84, 39, 0xFFD84315, false);
        g.fill(4, 56, WIDTH - 4, 57, 0x33000000);
        g.drawString(font, "下方需热源(可隔锅架)，满1000mB用桶舀", 6, 62, 0xFF404040, false);
    }

    public static List<CrucibleMeltRecipe> buildRecipes() {
        List<CrucibleMeltRecipe> list = new ArrayList<>();
        list.add(new CrucibleMeltRecipe(new ItemStack(Items.MAGMA_BLOCK), 1000));
        for (StoneCatalog.RockEntry rock : StoneCatalog.allRocks().values()) {
            list.add(new CrucibleMeltRecipe(new ItemStack(rock.crushedItem().get()), 250));
        }
        list.add(new CrucibleMeltRecipe(new ItemStack(Items.COBBLESTONE), 250));
        list.add(new CrucibleMeltRecipe(new ItemStack(Items.COBBLED_DEEPSLATE), 250));
        list.add(new CrucibleMeltRecipe(new ItemStack(Items.NETHERRACK), 250));
        list.add(new CrucibleMeltRecipe(new ItemStack(Items.GRAVEL), 250));
        list.add(new CrucibleMeltRecipe(new ItemStack(Items.BASALT), 250));
        list.add(new CrucibleMeltRecipe(new ItemStack(Items.BLACKSTONE), 250));
        return list;
    }
}
