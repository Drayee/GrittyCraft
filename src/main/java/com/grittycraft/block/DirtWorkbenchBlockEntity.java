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
import net.minecraft.world.item.crafting.RecipeHolder;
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, DirtWorkbenchBlockEntity workbench) {
        if (level.isClientSide) {
            return;
        }
        WorkbenchConfig config = workbench.getConfig();
        CraftingInput input = workbench.craftingInput();
        Optional<RecipeHolder<WorkbenchCraftingRecipe>> holder =
                level.getRecipeManager().getRecipeFor(GrittyRecipes.WORKBENCH_TYPE.get(), input, level);
        if (holder.isEmpty()) {
            workbench.stopCrafting();
            return;
        }
        WorkbenchCraftingRecipe recipe = holder.get().value();
        if (recipe.tier() > workbench.workbenchTier()) {
            workbench.stopCrafting();
            return;
        }
        Player player = workbench.resolvePlayer(level);
        if (player == null) {
            workbench.stopCrafting();
            return;
        }
        if (recipe.hunger() > 0 && !player.isCreative() && player.getFoodData().getFoodLevel() < recipe.hunger()) {
            workbench.stopCrafting();
            return;
        }
        int toolSlot = workbench.findToolSlot(recipe, config);
        if (recipe.toolTagId().isPresent() && toolSlot < 0) {
            workbench.stopCrafting();
            return;
        }
        if (!workbench.hasExtras(recipe, config) || !workbench.canStoreResult(recipe, level, config)) {
            workbench.stopCrafting();
            return;
        }
        if (!workbench.active) {
            workbench.active = true;
            workbench.progress = 0;
            workbench.totalTime = Math.max(1, recipe.time());
            workbench.setChanged();
        }
        workbench.progress++;
        if (workbench.progress >= workbench.totalTime) {
            workbench.finishCraft(recipe, level, player, config, toolSlot);
            workbench.active = false;
            workbench.progress = 0;
            workbench.totalTime = 0;
            workbench.setChanged();
        }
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

    private int findToolSlot(WorkbenchCraftingRecipe recipe, WorkbenchConfig config) {
        if (recipe.toolTagId().isEmpty()) {
            return -2;
        }
        TagKey<Item> tag = recipe.toolTag().orElse(null);
        if (tag == null) {
            return -1;
        }
        for (int i = 0; i < config.toolSlots(); i++) {
            ItemStack stack = this.items.get(TOOL_START + i);
            if (!stack.isEmpty() && stack.is(tag)) {
                return i;
            }
        }
        return -1;
    }

    private boolean hasExtras(WorkbenchCraftingRecipe recipe, WorkbenchConfig config) {
        for (WorkbenchExtra extra : recipe.extras()) {
            int available = 0;
            for (int i = 0; i < config.materialSlots(); i++) {
                ItemStack stack = this.items.get(AUX_START + i);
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

    private boolean canStoreResult(WorkbenchCraftingRecipe recipe, Level level, WorkbenchConfig config) {
        ItemStack result = buildResult(recipe, level, config);
        ItemStack out = this.items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private void finishCraft(WorkbenchCraftingRecipe recipe, Level level, Player player, WorkbenchConfig config, int toolSlot) {
        // 1. consume one item from each non-empty grid slot
        int gridSlots = config.gridSlots();
        for (int i = 0; i < gridSlots; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty()) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    this.items.set(i, ItemStack.EMPTY);
                }
            }
        }
        // 2. consume auxiliary extras from the material slots
        for (WorkbenchExtra extra : recipe.extras()) {
            int remaining = extra.count();
            for (int i = 0; i < config.materialSlots() && remaining > 0; i++) {
                ItemStack stack = this.items.get(AUX_START + i);
                if (!stack.isEmpty() && extra.ingredient().test(stack)) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                    if (stack.isEmpty()) {
                        this.items.set(AUX_START + i, ItemStack.EMPTY);
                    }
                }
            }
        }
        // 3. damage the tool by 1 durability
        if (toolSlot >= 0) {
            ItemStack tool = this.items.get(TOOL_START + toolSlot);
            if (!tool.isEmpty() && tool.isDamageableItem()) {
                tool.setDamageValue(tool.getDamageValue() + 1);
                if (tool.getDamageValue() >= tool.getMaxDamage()) {
                    this.items.set(TOOL_START + toolSlot, ItemStack.EMPTY);
                }
            }
        }
        // 4. deduct hunger from the crafter (whole points from foodLevel, fractional part via exhaustion)
        if (recipe.hunger() > 0 && !player.isCreative()) {
            FoodData food = player.getFoodData();
            int whole = (int) Math.floor(recipe.hunger());
            double frac = recipe.hunger() - whole;
            if (whole > 0) {
                food.setFoodLevel(Math.max(0, food.getFoodLevel() - whole));
            }
            if (frac > 0.0) {
                // vanilla: 4.0 exhaustion consumes 1 hunger/saturation point
                food.addExhaustion((float) (frac * 4.0));
            }
        }
        // 5. store the result in the output slot (assembling modular tool parts from the grid)
        ItemStack result = buildResult(recipe, level, config);
        ItemStack out = this.items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            this.items.set(OUTPUT_SLOT, result);
        } else {
            out.grow(result.getCount());
        }
    }

    /**
     * Builds the recipe result. For modular tools the head/handle/binding materials are taken from
     * the blade, the handle item (a vanilla stick counts as an oak wooden handle) and the rope in
     * the crafting grid.
     */
    private ItemStack buildResult(WorkbenchCraftingRecipe recipe, Level level, WorkbenchConfig config) {
        ItemStack result = recipe.getResultItem(level.registryAccess()).copy();
        if (!(result.getItem() instanceof ModularToolItem)) {
            return result;
        }
        ToolMaterial head = null;
        ToolMaterial handle = null;
        ToolMaterial binding = null;
        int gridSlots = config.gridSlots();
        for (int i = 0; i < gridSlots; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (Blades.isBlade(stack)) {
                head = Blades.getMaterial(stack);
            } else if (stack.is(Items.STICK)) {
                handle = ToolMaterials.OAK;
            } else if (Handles.isHandle(stack)) {
                handle = Handles.getMaterial(stack);
            }
            if (stack.is(GrittyItems.GRASS_ROPE.get()) || stack.is(GrittyItems.VINE_ROPE.get())) {
                binding = ToolMaterials.GRASS_ROPE;
            }
        }
        ToolPartsComponent defaults = ToolPartsComponent.DEFAULT;
        ToolPartsComponent parts = new ToolPartsComponent(
                head != null ? head.id() : defaults.head(),
                handle != null ? handle.id() : defaults.handle(),
                binding != null ? binding.id() : defaults.binding()
        );
        return ModularToolItem.createWithParts(result.getItem(), parts);
    }

    private void stopCrafting() {
        if (this.active || this.progress != 0 || this.totalTime != 0) {
            this.active = false;
            this.progress = 0;
            this.totalTime = 0;
            this.setChanged();
        }
    }

    public WorkbenchConfig getConfig() {
        return WorkbenchConfig.forBlock(this.getBlockState().getBlock());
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
        this.progress = 0;
        this.totalTime = 0;
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        tag.putBoolean("Active", this.active);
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
