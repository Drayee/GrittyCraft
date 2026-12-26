package com.grittycraft.compat.jei;

import com.grittycraft.menu.WorkbenchMenu;
import com.grittycraft.network.TransferWorkbenchPayload;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JEI recipe transfer handler for workbench recipes: validates ingredients across both
 * player inventory and linked adjacent tables/work tables, then sends a serverbound
 * {@link TransferWorkbenchPayload} so crafting actually executes on the server.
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
    public IRecipeTransferError transferRecipe(WorkbenchMenu menu, WorkbenchCraftingRecipe recipe,
                                               IRecipeSlotsView recipeSlotsView, Player player,
                                               boolean maxTransfer, boolean doTransfer) {
        List<Transfer> transfers = buildTransfers(menu, recipe);
        if (transfers == null) {
            return this.helper.createUserErrorWithTooltip(
                    Component.translatable("jei.grittycraft.workbench.too_many_extras"));
        }
        for (Transfer transfer : transfers) {
            ItemStack existing = menu.getSlot(transfer.targetSlot).getItem();
            if (!existing.isEmpty() && !(transfer.allowTopUp && transfer.ingredient.test(existing))) {
                return this.helper.createUserErrorWithTooltip(
                        Component.translatable("jei.grittycraft.workbench.slot_occupied"));
            }
        }
        List<TransferWorkbenchPayload.SlotMove> moves = planMoves(menu, transfers);
        if (moves == null) {
            return this.helper.createUserErrorWithTooltip(
                    Component.translatable("jei.grittycraft.workbench.missing"));
        }
        if (!doTransfer) {
            return null;
        }
        // Send to server so the server's workbench grid matches the client's preview
        PacketDistributor.sendToServer(new TransferWorkbenchPayload(moves));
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
        List<ResourceLocation> toolTagIds = recipe.toolTagIds();
        int toolSlotCount = menu.getConfig().toolSlots();
        int toolStart = menu.getToolMenuStart();
        if (toolTagIds.size() > toolSlotCount) {
            return null;
        }
        boolean[] usedToolSlots = new boolean[toolSlotCount];
        for (ResourceLocation tagId : toolTagIds) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, tagId);
            Ingredient ing = Ingredient.of(tag);
            // 1. Prefer reusing a matching tool already placed in any tool slot
            int reused = -1;
            for (int i = 0; i < toolSlotCount; i++) {
                if (usedToolSlots[i]) continue;
                ItemStack existing = menu.getSlot(toolStart + i).getItem();
                if (!existing.isEmpty() && ing.test(existing)) {
                    reused = i;
                    break;
                }
            }
            if (reused >= 0) {
                usedToolSlots[reused] = true;
                continue;
            }
            // 2. Otherwise pick the first empty unreserved tool slot
            int free = -1;
            for (int i = 0; i < toolSlotCount; i++) {
                if (usedToolSlots[i]) continue;
                if (menu.getSlot(toolStart + i).getItem().isEmpty()) {
                    free = i;
                    break;
                }
            }
            if (free < 0) {
                // Force slot_occupied error
                transfers.add(new Transfer(ing, 1, toolStart));
                continue;
            }
            usedToolSlots[free] = true;
            transfers.add(new Transfer(ing, 1, toolStart + free));
        }

        List<WorkbenchExtra> extras = recipe.extras();
        int auxSlotCount = menu.getConfig().materialSlots();
        int auxStart = menu.getAuxMenuStart();
        if (extras.size() > auxSlotCount) {
            return null;
        }
        boolean[] usedAuxSlots = new boolean[auxSlotCount];
        for (WorkbenchExtra extra : extras) {
            Ingredient ing = extra.ingredient();
            int remaining = extra.count();
            // 1. Check if matching aux materials already sit in the workbench
            int matchSlot = -1;
            for (int i = 0; i < auxSlotCount; i++) {
                if (usedAuxSlots[i]) continue;
                ItemStack existing = menu.getSlot(auxStart + i).getItem();
                if (!existing.isEmpty() && ing.test(existing)) {
                    remaining -= existing.getCount();
                    usedAuxSlots[i] = true;
                    matchSlot = i;
                    if (remaining <= 0) {
                        break;
                    }
                }
            }
            if (remaining <= 0) {
                continue;
            }
            // 2. Top up the matching slot if it has room, otherwise use the first empty aux slot
            int target = -1;
            if (matchSlot >= 0) {
                ItemStack existing = menu.getSlot(auxStart + matchSlot).getItem();
                if (existing.getCount() + remaining <= existing.getMaxStackSize()) {
                    target = auxStart + matchSlot;
                }
            }
            if (target < 0) {
                for (int i = 0; i < auxSlotCount; i++) {
                    if (usedAuxSlots[i]) continue;
                    if (menu.getSlot(auxStart + i).getItem().isEmpty()) {
                        usedAuxSlots[i] = true;
                        target = auxStart + i;
                        break;
                    }
                }
            }
            if (target < 0) {
                transfers.add(new Transfer(ing, remaining, auxStart, false));
            } else {
                transfers.add(new Transfer(ing, remaining, target, matchSlot >= 0 && target == auxStart + matchSlot));
            }
        }
        return transfers;
    }

    /**
     * Plans exact menu-slot moves from player inventory and linked table storage without
     * mutating client slots. Returns {@code null} if any required item is missing.
     */
    private List<TransferWorkbenchPayload.SlotMove> planMoves(WorkbenchMenu menu, List<Transfer> transfers) {
        Map<Integer, Integer> remainingBySlot = new HashMap<>();
        int start = menu.getOutputMenuSlotIndex() + 1;
        int end = menu.slots.size();
        for (int i = start; i < end; i++) {
            ItemStack st = menu.getSlot(i).getItem();
            if (!st.isEmpty()) {
                remainingBySlot.put(i, st.getCount());
            }
        }

        List<TransferWorkbenchPayload.SlotMove> moves = new ArrayList<>();
        for (Transfer transfer : transfers) {
            int need = transfer.count;
            for (int i = start; i < end && need > 0; i++) {
                int avail = remainingBySlot.getOrDefault(i, 0);
                if (avail <= 0) {
                    continue;
                }
                Slot slot = menu.getSlot(i);
                ItemStack stack = slot.getItem();
                if (stack.isEmpty() || !transfer.ingredient.test(stack)) {
                    continue;
                }
                int take = Math.min(need, avail);
                remainingBySlot.put(i, avail - take);
                moves.add(new TransferWorkbenchPayload.SlotMove(i, transfer.targetSlot, take));
                need -= take;
            }
            if (need > 0) {
                return null;
            }
        }
        return moves;
    }

    private record Transfer(Ingredient ingredient, int count, int targetSlot, boolean allowTopUp) {
        private Transfer(Ingredient ingredient, int count, int targetSlot) {
            this(ingredient, count, targetSlot, false);
        }
    }
}
