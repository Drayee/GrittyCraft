package com.grittycraft.compat.jei;

import com.grittycraft.menu.WorkbenchMenu;
import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.recipe.WorkbenchExtra;
import com.grittycraft.recipe.WorkbenchShapedRecipe;
import com.grittycraft.recipe.WorkbenchShapelessRecipe;
import com.grittycraft.registry.GrittyMenus;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JEI recipe transfer handler for workbench recipes: moves the 3x3 grid ingredients, the required
 * tool (into a tool slot) and the auxiliary extras (into the material slots) from the player
 * inventory into the workbench menu.
 */
public class WorkbenchRecipeTransferHandler implements IRecipeTransferHandler<WorkbenchMenu, WorkbenchCraftingRecipe> {
    private final IRecipeTransferHandlerHelper helper;

    public WorkbenchRecipeTransferHandler(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }

    @Override
    public Class<? extends WorkbenchMenu> getContainerClass() {
        return WorkbenchMenu.class;
    }

    @Override
    public Optional<MenuType<WorkbenchMenu>> getMenuType() {
        return Optional.of(GrittyMenus.WORKBENCH.get());
    }

    @Override
    public RecipeType<WorkbenchCraftingRecipe> getRecipeType() {
        return WorkbenchRecipeCategory.RECIPE_TYPE;
    }

    @Override
    public IRecipeTransferError transferRecipe(WorkbenchMenu menu, WorkbenchCraftingRecipe recipe, IRecipeSlotsView recipeSlotsView,
                                               Player player, boolean maxTransfer, boolean doTransfer) {
        List<Transfer> transfers = buildTransfers(menu, recipe);
        if (transfers == null) {
            return this.helper.createUserErrorWithTooltip(
                    Component.translatable("jei.grittycraft.workbench.too_many_extras"));
        }
        for (Transfer transfer : transfers) {
            Slot slot = menu.getSlot(transfer.targetSlot);
            if (!slot.getItem().isEmpty()) {
                return this.helper.createUserErrorWithTooltip(
                        Component.translatable("jei.grittycraft.workbench.slot_occupied"));
            }
        }
        if (!canSupply(player, transfers)) {
            return this.helper.createUserErrorWithTooltip(
                    Component.translatable("jei.grittycraft.workbench.missing"));
        }
        if (!doTransfer) {
            return null;
        }
        for (Transfer transfer : transfers) {
            ItemStack taken = takeFromInventory(player, transfer.ingredient, transfer.count);
            if (taken.isEmpty()) {
                return this.helper.createInternalError();
            }
            Slot slot = menu.getSlot(transfer.targetSlot);
            slot.set(taken);
            slot.setChanged();
        }
        menu.broadcastChanges();
        return null;
    }

    private List<Transfer> buildTransfers(WorkbenchMenu menu, WorkbenchCraftingRecipe recipe) {
        List<Transfer> transfers = new ArrayList<>();
        int gridSize = menu.getGridSize();
        if (recipe instanceof WorkbenchShapedRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            if (width > gridSize || height > gridSize) {
                return null;
            }
            NonNullList<Ingredient> ingredients = shaped.getIngredients();
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    Ingredient ingredient = ingredients.get(col + row * width);
                    if (!ingredient.isEmpty()) {
                        transfers.add(new Transfer(ingredient, 1, col + row * gridSize));
                    }
                }
            }
        } else if (recipe instanceof WorkbenchShapelessRecipe shapeless) {
            NonNullList<Ingredient> ingredients = shapeless.ingredientsList();
            if (ingredients.size() > gridSize * gridSize) {
                return null;
            }
            for (int i = 0; i < ingredients.size(); i++) {
                if (!ingredients.get(i).isEmpty()) {
                    transfers.add(new Transfer(ingredients.get(i), 1, i));
                }
            }
        }
        if (recipe.toolTagId().isPresent()) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, recipe.toolTagId().get());
            transfers.add(new Transfer(Ingredient.of(tag), 1, menu.getToolMenuStart()));
        }
        List<WorkbenchExtra> extras = recipe.extras();
        if (extras.size() > menu.getConfig().materialSlots()) {
            return null;
        }
        for (int i = 0; i < extras.size(); i++) {
            WorkbenchExtra extra = extras.get(i);
            transfers.add(new Transfer(extra.ingredient(), extra.count(), menu.getAuxMenuStart() + i));
        }
        return transfers;
    }

    private boolean canSupply(Player player, List<Transfer> transfers) {
        for (Transfer transfer : transfers) {
            int have = 0;
            for (int i = 0; i < 36; i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && transfer.ingredient.test(stack)) {
                    have += stack.getCount();
                }
            }
            if (have < transfer.count) {
                return false;
            }
        }
        return true;
    }

    private ItemStack takeFromInventory(Player player, Ingredient ingredient, int count) {
        int remaining = count;
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < 36 && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }
            int take = Math.min(remaining, stack.getCount());
            if (result.isEmpty()) {
                result = stack.copyWithCount(take);
            } else {
                result.grow(take);
            }
            stack.shrink(take);
            remaining -= take;
        }
        return remaining > 0 ? ItemStack.EMPTY : result;
    }

    private record Transfer(Ingredient ingredient, int count, int targetSlot) {
    }
}
