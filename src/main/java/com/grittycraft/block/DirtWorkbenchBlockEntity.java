package com.grittycraft.block;

import com.grittycraft.menu.WorkbenchMenu;
import com.grittycraft.recipe.WorkbenchRecipe;
import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.registry.GrittyRecipes;
import com.grittycraft.tool.ToolPartItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DirtWorkbenchBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int GRID_SIZE = 9;
    public static final int EXTRA_START = 9;
    public static final int EXTRA_COUNT = 3;
    public static final int OUTPUT_SLOT = 12;
    public static final int SLOT_COUNT = 13;
    public static final int ACTIVE_INPUT_COUNT = GRID_SIZE + EXTRA_COUNT;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final NonNullList<ItemStack> activeInputs = NonNullList.withSize(ACTIVE_INPUT_COUNT, ItemStack.EMPTY);
    private boolean active;
    private int progress;
    private int totalTime;
    private ResourceLocation activeRecipeId;
    private ItemStack result = ItemStack.EMPTY;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> DirtWorkbenchBlockEntity.this.active ? 1 : 0;
                case 1 -> DirtWorkbenchBlockEntity.this.progress;
                case 2 -> DirtWorkbenchBlockEntity.this.totalTime;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> DirtWorkbenchBlockEntity.this.active = value != 0;
                case 1 -> DirtWorkbenchBlockEntity.this.progress = value;
                case 2 -> DirtWorkbenchBlockEntity.this.totalTime = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public DirtWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.DIRT_WORKBENCH.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DirtWorkbenchBlockEntity workbench) {
        if (!workbench.active) {
            return;
        }
        workbench.progress++;
        if (workbench.progress >= workbench.totalTime) {
            workbench.finishCraft();
        } else if (workbench.progress % 20 == 0) {
            workbench.setChanged();
        }
    }

    public ContainerData getData() {
        return this.data;
    }

    public boolean isActive() {
        return this.active;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getTotalTime() {
        return this.totalTime;
    }

    public ItemStack getResultStack() {
        return this.result;
    }

    public ResourceLocation getActiveRecipeId() {
        return this.activeRecipeId;
    }

    public CraftingInput gridInput() {
        List<ItemStack> grid = new ArrayList<>(GRID_SIZE);
        for (int i = 0; i < GRID_SIZE; i++) {
            grid.add(this.items.get(i));
        }
        return CraftingInput.of(3, 3, grid);
    }

    private Optional<WorkbenchRecipe> findRecipe(ResourceLocation recipeId) {
        if (this.level == null) {
            return Optional.empty();
        }
        Optional<RecipeHolder<?>> holder = this.level.getRecipeManager().byKey(recipeId);
        if (holder.isPresent() && holder.get().value() instanceof WorkbenchRecipe recipe) {
            return Optional.of(recipe);
        }
        return Optional.empty();
    }

    public Optional<ResourceLocation> findMatchingRecipeId() {
        if (this.level == null) {
            return Optional.empty();
        }
        CraftingInput input = this.gridInput();
        for (RecipeHolder<WorkbenchRecipe> holder : this.level.getRecipeManager().getAllRecipesFor(GrittyRecipes.WORKBENCH_TYPE.get())) {
            WorkbenchRecipe recipe = holder.value();
            if (recipe.matches(input, this.level) && this.hasExtras(recipe)) {
                return Optional.of(holder.id());
            }
        }
        return Optional.empty();
    }

    private boolean hasExtras(WorkbenchRecipe recipe) {
        for (WorkbenchRecipe.ExtraIngredient extra : recipe.extras()) {
            int available = 0;
            for (int slot = EXTRA_START; slot < EXTRA_START + EXTRA_COUNT; slot++) {
                ItemStack stack = this.items.get(slot);
                if (!stack.isEmpty() && extra.ingredient().test(stack)) {
                    available += stack.getCount();
                }
            }
            if (available < extra.count()) {
                return false;
            }
        }
        return true;
    }

    private static int countMatching(WorkbenchRecipe.ExtraIngredient extra, NonNullList<ItemStack> container) {
        int available = 0;
        for (int slot = EXTRA_START; slot < EXTRA_START + EXTRA_COUNT; slot++) {
            ItemStack stack = container.get(slot);
            if (!stack.isEmpty() && extra.ingredient().test(stack)) {
                available += stack.getCount();
            }
        }
        return available;
    }

    public boolean tryStart(ResourceLocation recipeId) {
        if (this.active || this.level == null || this.level.isClientSide) {
            return false;
        }
        if (!this.items.get(OUTPUT_SLOT).isEmpty()) {
            return false;
        }
        Optional<WorkbenchRecipe> optional = this.findRecipe(recipeId);
        if (optional.isEmpty()) {
            return false;
        }
        WorkbenchRecipe recipe = optional.get();
        if (!recipe.matches(this.gridInput(), this.level) || !this.hasExtras(recipe)) {
            return false;
        }

        for (int i = 0; i < ACTIVE_INPUT_COUNT; i++) {
            this.activeInputs.set(i, this.items.get(i).copy());
        }

        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                continue;
            }
            boolean consumed = false;
            for (int slot = 0; slot < GRID_SIZE; slot++) {
                ItemStack stack = this.items.get(slot);
                if (!stack.isEmpty() && ingredient.test(stack)) {
                    stack.shrink(1);
                    consumed = true;
                    break;
                }
            }
            if (!consumed) {
                this.restoreInputsFromSnapshot();
                return false;
            }
        }

        for (WorkbenchRecipe.ExtraIngredient extra : recipe.extras()) {
            if (countMatching(extra, this.items) < extra.count()) {
                this.restoreInputsFromSnapshot();
                return false;
            }
            int remaining = extra.count();
            for (int slot = EXTRA_START; slot < EXTRA_START + EXTRA_COUNT && remaining > 0; slot++) {
                ItemStack stack = this.items.get(slot);
                if (!stack.isEmpty() && extra.ingredient().test(stack)) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                }
            }
            if (remaining > 0) {
                this.restoreInputsFromSnapshot();
                return false;
            }
        }

        this.result = recipe.assemble(this.gridInput(), this.level.registryAccess()).copy();
        ToolPartItems.applyPartsFromInputs(this.result, this.activeInputs);
        this.totalTime = Math.max(1, recipe.time());
        this.progress = 0;
        this.active = true;
        this.activeRecipeId = recipeId;
        this.setChanged();
        return true;
    }

    public boolean cancelCraft(Player player) {
        if (!this.active) {
            return false;
        }
        for (int i = 0; i < ACTIVE_INPUT_COUNT; i++) {
            giveOrDrop(player, this.activeInputs.get(i));
            this.activeInputs.set(i, ItemStack.EMPTY);
        }
        this.resetCraftState();
        this.setChanged();
        return true;
    }

    private void restoreInputsFromSnapshot() {
        for (int i = 0; i < ACTIVE_INPUT_COUNT; i++) {
            this.items.set(i, this.activeInputs.get(i).copy());
            this.activeInputs.set(i, ItemStack.EMPTY);
        }
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack copy = stack.copy();
        if (!player.getInventory().add(copy)) {
            player.drop(copy, false);
        }
    }

    private void finishCraft() {
        ItemStack output = this.result.copy();
        ItemStack existing = this.items.get(OUTPUT_SLOT);
        if (existing.isEmpty()) {
            this.items.set(OUTPUT_SLOT, output);
        } else if (ItemStack.isSameItemSameComponents(existing, output)
                && existing.getCount() + output.getCount() <= existing.getMaxStackSize()) {
            existing.grow(output.getCount());
        } else if (this.level != null) {
            Block.popResource(this.level, this.worldPosition, output);
        }
        this.resetCraftState();
        this.setChanged();
    }

    private void resetCraftState() {
        this.active = false;
        this.progress = 0;
        this.totalTime = 0;
        this.activeRecipeId = null;
        this.result = ItemStack.EMPTY;
        for (int i = 0; i < ACTIVE_INPUT_COUNT; i++) {
            this.activeInputs.set(i, ItemStack.EMPTY);
        }
    }

    public void dropAllContents() {
        if (this.level == null) {
            return;
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty()) {
                Block.popResource(this.level, this.worldPosition, stack.copy());
                this.items.set(i, ItemStack.EMPTY);
            }
        }
        if (this.active) {
            for (int i = 0; i < ACTIVE_INPUT_COUNT; i++) {
                ItemStack stack = this.activeInputs.get(i);
                if (!stack.isEmpty()) {
                    Block.popResource(this.level, this.worldPosition, stack.copy());
                    this.activeInputs.set(i, ItemStack.EMPTY);
                }
            }
        }
        this.resetCraftState();
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        tag.putBoolean("Active", this.active);
        tag.putInt("Progress", this.progress);
        tag.putInt("TotalTime", this.totalTime);
        if (this.activeRecipeId != null) {
            tag.putString("Recipe", this.activeRecipeId.toString());
        }
        if (!this.result.isEmpty()) {
            tag.put("Result", this.result.save(registries));
        }
        if (this.active) {
            CompoundTag inputs = new CompoundTag();
            ContainerHelper.saveAllItems(inputs, this.activeInputs, registries);
            tag.put("ActiveInputs", inputs);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.active = tag.getBoolean("Active");
        this.progress = tag.getInt("Progress");
        this.totalTime = tag.getInt("TotalTime");
        this.activeRecipeId = tag.contains("Recipe", Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        this.result = tag.contains("Result") ? ItemStack.parse(registries, tag.get("Result")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        if (tag.contains("ActiveInputs")) {
            ContainerHelper.loadAllItems(tag.getCompound("ActiveInputs"), this.activeInputs, registries);
        }
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = ContainerHelper.removeItem(this.items, slot, amount);
        if (!stack.isEmpty()) {
            this.setChanged();
        }
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null
                && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(Vec3.atCenterOf(this.worldPosition)) <= 64.0D;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.grittycraft.dirt_workbench");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new WorkbenchMenu(containerId, inventory, this);
    }
}
