package com.grittycraft.menu;

import com.grittycraft.block.DirtWorkbenchBlockEntity;
import com.grittycraft.recipe.WorkbenchRecipe;
import com.grittycraft.registry.GrittyMenus;
import com.grittycraft.registry.GrittyRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class WorkbenchMenu extends AbstractContainerMenu {
    public static final int GRID_SIZE = 9;
    public static final int EXTRA_START = 9;
    public static final int EXTRA_COUNT = 3;
    public static final int OUTPUT_SLOT = 12;
    public static final int MACHINE_SLOT_COUNT = 13;
    public static final int PLAYER_INV_START = 13;
    public static final int PLAYER_INV_END = 49;

    public static final int BUTTON_START = 0;
    public static final int BUTTON_CANCEL = 1;
    public static final int BUTTON_SELECT_RECIPE = 100;

    private static final int SLOT_X_GRID = 152;
    private static final int SLOT_Y_GRID = 24;
    private static final int SLOT_X_EXTRA = 216;
    private static final int SLOT_X_OUTPUT = 278;
    private static final int SLOT_Y_OUTPUT = 42;

    private final DirtWorkbenchBlockEntity workbench;
    private ResourceLocation selectedRecipeId;

    public WorkbenchMenu(int containerId, Inventory inventory, DirtWorkbenchBlockEntity workbench) {
        super(GrittyMenus.WORKBENCH.get(), containerId);
        this.workbench = workbench;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new WorkbenchSlot(workbench, col + row * 3, SLOT_X_GRID + col * 18, SLOT_Y_GRID + row * 18));
            }
        }
        for (int i = 0; i < EXTRA_COUNT; i++) {
            this.addSlot(new WorkbenchSlot(workbench, EXTRA_START + i, SLOT_X_EXTRA, SLOT_Y_GRID + i * 18));
        }
        this.addSlot(new OutputSlot(workbench, OUTPUT_SLOT, SLOT_X_OUTPUT, SLOT_Y_OUTPUT));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 152 + col * 18, 120 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 152 + col * 18, 178));
        }

        this.addDataSlots(workbench.getData());
    }

    public WorkbenchMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, findWorkbench(inventory, pos));
    }

    private static DirtWorkbenchBlockEntity findWorkbench(Inventory inventory, BlockPos pos) {
        if (inventory.player.level().getBlockEntity(pos) instanceof DirtWorkbenchBlockEntity workbench) {
            return workbench;
        }
        // On the client the block entity may not be synced yet when the menu packet arrives.
        // A throwaway entity keeps slot rendering alive; real state is synchronized via data slots.
        net.minecraft.world.level.block.state.BlockState fallbackState =
                com.grittycraft.registry.GrittyBlocks.DIRT_WORKBENCH.get().defaultBlockState();
        return new DirtWorkbenchBlockEntity(pos, fallbackState);
    }

    public DirtWorkbenchBlockEntity getWorkbench() {
        return this.workbench;
    }

    public boolean isActive() {
        return this.workbench.isActive();
    }

    public int getProgress() {
        return this.workbench.getProgress();
    }

    public int getTotalTime() {
        return this.workbench.getTotalTime();
    }

    public ItemStack getResultStack() {
        return this.workbench.getResultStack();
    }

    public ResourceLocation getActiveRecipeId() {
        return this.workbench.getActiveRecipeId();
    }

    public static List<RecipeHolder<WorkbenchRecipe>> sortedRecipes(Level level) {
        List<RecipeHolder<WorkbenchRecipe>> recipes = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(GrittyRecipes.WORKBENCH_TYPE.get())
        );
        recipes.sort(Comparator.comparing(holder -> holder.id().toString()));
        return recipes;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (id == BUTTON_CANCEL) {
            return this.workbench.cancelCraft(serverPlayer);
        }
        if (id >= BUTTON_SELECT_RECIPE) {
            if (this.workbench.isActive()) {
                return false;
            }
            List<RecipeHolder<WorkbenchRecipe>> recipes = sortedRecipes(serverPlayer.level());
            int index = id - BUTTON_SELECT_RECIPE;
            if (index < 0 || index >= recipes.size()) {
                return false;
            }
            boolean filled = this.fillRecipeFromInventory(serverPlayer, recipes.get(index));
            this.broadcastChanges();
            return filled;
        }
        if (id == BUTTON_START) {
            if (this.workbench.isActive()) {
                return false;
            }
            Optional<ResourceLocation> matched = this.workbench.findMatchingRecipeId();
            if (matched.isPresent() && this.workbench.tryStart(matched.get())) {
                this.selectedRecipeId = matched.get();
                this.broadcastChanges();
                return true;
            }
            serverPlayer.displayClientMessage(Component.translatable("message.grittycraft.no_recipe"), true);
            return false;
        }
        return false;
    }

    private boolean fillRecipeFromInventory(ServerPlayer player, RecipeHolder<WorkbenchRecipe> holder) {
        WorkbenchRecipe recipe = holder.value();
        for (int slot = 0; slot < MACHINE_SLOT_COUNT - 1; slot++) {
            if (!this.workbench.getItem(slot).isEmpty()) {
                player.displayClientMessage(Component.translatable("message.grittycraft.clear_workbench"), true);
                return false;
            }
        }
        if (recipe.extras().size() > EXTRA_COUNT) {
            return false;
        }

        List<Requirement> requirements = new ArrayList<>();
        List<Ingredient> ingredients = recipe.getIngredients();
        int width = recipe.pattern().width();
        int height = recipe.pattern().height();
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                Ingredient ingredient = ingredients.get(col + row * width);
                if (!ingredient.isEmpty()) {
                    requirements.add(new Requirement(ingredient, 1, col + row * 3));
                }
            }
        }
        for (int i = 0; i < recipe.extras().size(); i++) {
            WorkbenchRecipe.ExtraIngredient extra = recipe.extras().get(i);
            requirements.add(new Requirement(extra.ingredient(), extra.count(), EXTRA_START + i));
        }

        Inventory inventory = player.getInventory();
        List<ItemStack> extracted = new ArrayList<>();
        List<ItemStack> toPlace = new ArrayList<>();
        for (Requirement requirement : requirements) {
            ItemStack taken = extractFromInventory(inventory, requirement.ingredient, requirement.count);
            if (taken.isEmpty()) {
                for (ItemStack stack : extracted) {
                    if (!inventory.add(stack)) {
                        player.drop(stack, false);
                    }
                }
                player.displayClientMessage(Component.translatable("message.grittycraft.not_enough_materials"), true);
                return false;
            }
            extracted.add(taken);
            toPlace.add(taken.copy());
        }

        int requirementIndex = 0;
        for (Requirement requirement : requirements) {
            this.workbench.setItem(requirement.targetSlot, toPlace.get(requirementIndex++));
        }
        this.selectedRecipeId = holder.id();
        this.workbench.setChanged();
        return true;
    }

    private static ItemStack extractFromInventory(Inventory inventory, Ingredient ingredient, int count) {
        int remaining = count;
        int slotCount = Math.min(36, inventory.getContainerSize());
        ItemStack result = ItemStack.EMPTY;
        for (int slot = 0; slot < slotCount && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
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
        if (remaining > 0) {
            if (!result.isEmpty()) {
                for (int i = 0; i < result.getCount(); i++) {
                    ItemStack single = result.copyWithCount(1);
                    if (!inventory.add(single)) {
                        inventory.player.drop(single, false);
                    }
                }
            }
            return ItemStack.EMPTY;
        }
        inventory.setChanged();
        return result;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < MACHINE_SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, 0, OUTPUT_SLOT, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.workbench.stillValid(player)
                && player.distanceToSqr(Vec3.atCenterOf(this.workbench.getBlockPos())) <= 64.0D;
    }

    private final class WorkbenchSlot extends Slot {
        private WorkbenchSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !WorkbenchMenu.this.workbench.isActive();
        }

        @Override
        public boolean mayPickup(Player player) {
            return !WorkbenchMenu.this.workbench.isActive();
        }
    }

    private final class OutputSlot extends Slot {
        private OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !WorkbenchMenu.this.workbench.isActive();
        }
    }

    private record Requirement(Ingredient ingredient, int count, int targetSlot) {
    }
}
