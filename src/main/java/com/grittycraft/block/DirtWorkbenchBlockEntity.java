package com.grittycraft.block;

import com.grittycraft.menu.WorkbenchMenu;
import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.recipe.WorkbenchExtra;
import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.registry.GrittyRecipes;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.Handles;
import com.grittycraft.tool.ModularToolItem;
import com.grittycraft.tool.ToolMaterial;
import com.grittycraft.tool.ToolMaterials;
import com.grittycraft.tool.ToolPartsComponent;
import com.grittycraft.workbench.WorkbenchArchetype;
import com.grittycraft.workbench.WorkbenchConfig;
import com.grittycraft.workbench.WorkbenchStationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

public class DirtWorkbenchBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int GRID_SIZE = WorkbenchConfig.GRID_SIZE;
    public static final int AUX_START = GRID_SIZE;
    public static final int MAX_AUX_SLOTS = WorkbenchConfig.MAX_MATERIAL_SLOTS;
    public static final int TOOL_START = AUX_START + MAX_AUX_SLOTS;
    public static final int MAX_TOOL_SLOTS = WorkbenchConfig.MAX_TOOL_SLOTS;
    public static final int OUTPUT_SLOT = TOOL_START + MAX_TOOL_SLOTS;
    public static final int SLOT_COUNT = OUTPUT_SLOT + 1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private boolean active;
    private boolean autoRepeat;
    private int progress;
    private int totalTime;
    private int syncedEnergy;
    private int syncedMaxEnergy;
    private UUID owner;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> DirtWorkbenchBlockEntity.this.active ? 1 : 0;
                case 1 -> DirtWorkbenchBlockEntity.this.progress;
                case 2 -> DirtWorkbenchBlockEntity.this.totalTime;
                case 3 -> DirtWorkbenchBlockEntity.this.getEnergyStoredForSync();
                case 4 -> DirtWorkbenchBlockEntity.this.getMaxEnergyForSync();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> DirtWorkbenchBlockEntity.this.active = value != 0;
                case 1 -> DirtWorkbenchBlockEntity.this.progress = value;
                case 2 -> DirtWorkbenchBlockEntity.this.totalTime = value;
                case 3 -> DirtWorkbenchBlockEntity.this.syncedEnergy = value;
                case 4 -> DirtWorkbenchBlockEntity.this.syncedMaxEnergy = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    public int getEnergyStoredForSync() {
        return this.syncedEnergy;
    }

    public int getMaxEnergyForSync() {
        return this.syncedMaxEnergy;
    }

    public DirtWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        this(GrittyBlockEntities.DIRT_WORKBENCH.get(), pos, state);
    }

    protected DirtWorkbenchBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private record ResolvedRecipe(ItemStack result, int time, java.util.List<TagKey<Item>> toolTags,
                                  double hunger, int tier, java.util.List<WorkbenchExtra> extras) {
    }

    private Optional<ResolvedRecipe> resolveRecipe(Level level, CraftingInput input) {
        Optional<RecipeHolder<WorkbenchCraftingRecipe>> wbHolder =
                level.getRecipeManager().getRecipeFor(GrittyRecipes.WORKBENCH_TYPE.get(), input, level);
        if (wbHolder.isPresent()) {
            WorkbenchCraftingRecipe r = wbHolder.get().value();
            return Optional.of(new ResolvedRecipe(
                    r.getResultItem(level.registryAccess()).copy(),
                    Math.max(1, r.time()),
                    r.toolTags(),
                    r.hunger(),
                    r.tier(),
                    r.extras()
            ));
        }
        // Fallback to non-vanilla mod Crafting recipes (e.g. dirt_workbench, grass_rope, vine_rope, glue).
        Optional<RecipeHolder<CraftingRecipe>> craftHolder =
                level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (craftHolder.isPresent() && !"minecraft".equals(craftHolder.get().id().getNamespace())) {
            CraftingRecipe r = craftHolder.get().value();
            return Optional.of(new ResolvedRecipe(
                    r.getResultItem(level.registryAccess()).copy(),
                    20,
                    java.util.List.of(),
                    0.0,
                    1,
                    java.util.List.of()
            ));
        }
        return Optional.empty();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DirtWorkbenchBlockEntity workbench) {
        if (level.isClientSide || !workbench.active || workbench.isRemoved()) {
            return;
        }
        WorkbenchConfig config = workbench.getConfig();
        CraftingInput input = workbench.craftingInput();
        Optional<ResolvedRecipe> resolvedOpt = workbench.resolveRecipe(level, input);
        if (resolvedOpt.isEmpty()) {
            workbench.stopCrafting();
            return;
        }
        ResolvedRecipe recipe = resolvedOpt.get();
        if (recipe.tier() > workbench.workbenchTier()) {
            workbench.stopCrafting();
            return;
        }
        Player player = workbench.resolvePlayer(level);
        if (player == null && recipe.hunger() > 0) {
            // Owner is temporarily offline; pause instead of wiping crafting progress.
            return;
        }
        if (recipe.hunger() > 0 && player != null && !player.isCreative() && player.getFoodData().getFoodLevel() < recipe.hunger()) {
            workbench.stopCrafting();
            return;
        }
        int[] toolSlots = workbench.findToolSlots(recipe, config);
        if (toolSlots == null) {
            workbench.stopCrafting();
            return;
        }
        if (!workbench.hasExtras(recipe, config) || !workbench.canStoreResult(recipe, level, config)) {
            workbench.stopCrafting();
            return;
        }
        workbench.progress++;
        if (workbench.progress >= workbench.totalTime) {
            workbench.finishCraft(recipe, level, player, config, toolSlots);
            if (workbench.autoRepeat) {
                // Immediately continue if the recipe can still run and output has room
                Optional<ResolvedRecipe> nextOpt = workbench.resolveRecipe(level, workbench.craftingInput());
                if (nextOpt.isPresent()) {
                    ResolvedRecipe next = nextOpt.get();
                    int[] nextTools = workbench.findToolSlots(next, config);
                    boolean hasHunger = next.hunger() <= 0 || (player != null && (player.isCreative()
                            || player.getFoodData().getFoodLevel() >= next.hunger()));
                    boolean hasTools = nextTools != null;
                    if (next.tier() <= workbench.workbenchTier()
                            && hasHunger && hasTools
                            && workbench.hasExtras(next, config)
                            && workbench.canStoreResult(next, level, config)) {
                        workbench.progress = 0;
                        workbench.totalTime = next.time();
                        workbench.setChanged();
                        return;
                    }
                }
            }
            workbench.active = false;
            workbench.autoRepeat = false;
            workbench.progress = 0;
            workbench.totalTime = 0;
            workbench.setChanged();
        }
    }

    /**
     * Triggered explicitly when the player clicks the output slot preview.
     * Shift-click enables autoRepeat to keep crafting until materials run out or output is full.
     */
    public boolean requestCraft(Player player, boolean repeat) {
        if (this.level == null || this.level.isClientSide || this.active || this.isRemoved() || player == null) {
            return false;
        }
        WorkbenchConfig config = this.getConfig();
        CraftingInput input = this.craftingInput();
        Optional<ResolvedRecipe> resolvedOpt = this.resolveRecipe(this.level, input);
        if (resolvedOpt.isEmpty()) {
            return false;
        }
        ResolvedRecipe recipe = resolvedOpt.get();
        if (recipe.tier() > this.workbenchTier()) {
            return false;
        }
        if (recipe.hunger() > 0 && !player.isCreative() && player.getFoodData().getFoodLevel() < recipe.hunger()) {
            return false;
        }
        int[] toolSlots = this.findToolSlots(recipe, config);
        if (toolSlots == null) {
            return false;
        }
        if (!this.hasExtras(recipe, config) || !this.canStoreResult(recipe, this.level, config)) {
            return false;
        }
        this.owner = player.getUUID();
        this.active = true;
        this.autoRepeat = repeat;
        this.progress = 0;
        this.totalTime = recipe.time();
        this.setChanged();
        return true;
    }

    /**
     * Returns the craftable result preview for the current grid/extras/tools without starting crafting.
     */
    public ItemStack getPreviewResult(Level level) {
        if (level == null || this.active) {
            return ItemStack.EMPTY;
        }
        WorkbenchConfig config = this.getConfig();
        CraftingInput input = this.craftingInput();
        Optional<ResolvedRecipe> resolvedOpt = this.resolveRecipe(level, input);
        if (resolvedOpt.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ResolvedRecipe recipe = resolvedOpt.get();
        if (recipe.tier() > this.workbenchTier()) {
            return ItemStack.EMPTY;
        }
        int[] toolSlots = this.findToolSlots(recipe, config);
        if (toolSlots == null) {
            return ItemStack.EMPTY;
        }
        if (!this.hasExtras(recipe, config) || !this.canStoreResult(recipe, level, config)) {
            return ItemStack.EMPTY;
        }
        return this.buildResult(recipe, level, config);
    }

    /** Records the player who last opened this workbench (used for the hunger cost). */
    public void setOwner(Player player) {
        if (player != null) {
            this.owner = player.getUUID();
        }
    }

    private Player resolvePlayer(Level level) {
        if (this.owner == null || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(this.owner);
    }

    /** Workbench tier derived from the block's archetype (dirt workbench is tier 1). */
    public int workbenchTier() {
        Block block = this.getBlockState().getBlock();
        if (block instanceof WorkbenchStationBlock station) {
            return station.archetype().tier();
        }
        return WorkbenchArchetype.MOUND.tier();
    }

    private CraftingInput craftingInput() {
        WorkbenchConfig config = this.getConfig();
        int size = config.gridSize();
        NonNullList<ItemStack> grid = NonNullList.withSize(size * size, ItemStack.EMPTY);
        for (int i = 0; i < size * size; i++) {
            grid.set(i, this.items.get(i));
        }
        return CraftingInput.of(size, size, grid);
    }

    private int[] findToolSlots(ResolvedRecipe recipe, WorkbenchConfig config) {
        return WorkbenchCraftingHelper.findToolSlots(this.items, TOOL_START, recipe.toolTags(), config);
    }

    private boolean hasExtras(ResolvedRecipe recipe, WorkbenchConfig config) {
        return WorkbenchCraftingHelper.hasExtras(this.items, AUX_START, recipe.extras(), config);
    }

    private boolean canStoreResult(ResolvedRecipe recipe, Level level, WorkbenchConfig config) {
        ItemStack result = buildResult(recipe, level, config);
        ItemStack out = this.items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private void finishCraft(ResolvedRecipe recipe, Level level, Player player, WorkbenchConfig config, int[] toolSlots) {
        WorkbenchCraftingHelper.consumeGridAndExtras(this.items, AUX_START, recipe.extras(), config);
        WorkbenchCraftingHelper.damageTools(this.items, TOOL_START, toolSlots);
        WorkbenchCraftingHelper.deductHunger(player, recipe.hunger());
        ItemStack result = buildResult(recipe, level, config);
        ItemStack out = this.items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            this.items.set(OUTPUT_SLOT, result);
        } else {
            out.grow(result.getCount());
        }
    }

    private ItemStack buildResult(ResolvedRecipe recipe, Level level, WorkbenchConfig config) {
        return WorkbenchCraftingHelper.buildResult(this.items, recipe.result(), config);
    }

    public void cancelCrafting() {
        this.stopCrafting();
    }

    private void stopCrafting() {
        if (this.active || this.autoRepeat || this.progress != 0 || this.totalTime != 0) {
            this.active = false;
            this.autoRepeat = false;
            this.progress = 0;
            this.totalTime = 0;
            this.setChanged();
        }
    }

    public WorkbenchConfig getConfig() {
        return WorkbenchConfig.forTier(this.workbenchTier());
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
        this.active = false;
        this.autoRepeat = false;
        this.progress = 0;
        this.totalTime = 0;
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        tag.putBoolean("Active", this.active);
        tag.putBoolean("AutoRepeat", this.autoRepeat);
        tag.putInt("Progress", this.progress);
        tag.putInt("TotalTime", this.totalTime);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.active = tag.getBoolean("Active");
        this.autoRepeat = tag.getBoolean("AutoRepeat");
        this.progress = tag.getInt("Progress");
        this.totalTime = tag.getInt("TotalTime");
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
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
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new WorkbenchMenu(containerId, inventory, this);
    }
}
