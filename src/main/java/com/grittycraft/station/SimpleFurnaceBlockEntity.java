package com.grittycraft.station;

import com.grittycraft.metallurgy.FoundryCatalog;
import com.grittycraft.metallurgy.MoltenBucketItem;
import com.grittycraft.metallurgy.MoltenMetalCatalog;
import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * BlockEntity backing all 11 single-block furnaces:
 * <ul>
 *   <li><b>Ignition required</b>: lighting a new fuel item requires an ignition item
 *       (flint &amp; steel, fire charge, torch, soul torch) in {@link #SLOT_AUX}, consuming
 *       1 durability or 1 item on each ignition.</li>
 *   <li><b>Parallel same-item smelting</b>: all input slots smelt simultaneously, locked
 *       to the same item type once any input slot is occupied.</li>
 *   <li><b>Tier gating</b>: T1 (basic vanilla), T2 (vanilla + basic modded), T3 (all modded +
 *       ore-to-molten-metal bucket smelting).</li>
 * </ul>
 */
public class SimpleFurnaceBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_INPUT_COUNT = 4;
    public static final int SLOT_FUEL = 4;
    public static final int SLOT_AUX = 5;
    public static final int SLOT_OUTPUT = 6;
    public static final int TOTAL_SLOTS = 7;

    private final ItemStackHandler itemStorage = new ItemStackHandler(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            SimpleFurnaceBlockEntity.this.setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot < SLOT_INPUT_COUNT) {
                return slot < getFurnaceType().inputSlots.length && canAcceptSameInput(stack);
            }
            if (slot == SLOT_FUEL) {
                return fuelBurnTime(stack) > 0;
            }
            if (slot == SLOT_AUX) {
                return isAuxItem(stack);
            }
            if (slot == SLOT_OUTPUT) {
                return getFurnaceType().canSmeltMolten() && stack.is(Items.BUCKET);
            }
            return false;
        }
    };

    private int burnTime;
    private int burnDuration;
    private boolean lit;
    private final int[] slotProgress = new int[SLOT_INPUT_COUNT];
    private int cookTotal = 200;
    private float storedXp;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> burnTime;
                case 1 -> Math.max(1, burnDuration);
                case 2 -> cookTotal > 0 ? cookTotal : 200;
                case 3 -> slotProgress[0];
                case 4 -> slotProgress[1];
                case 5 -> slotProgress[2];
                case 6 -> slotProgress[3];
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> burnTime = value;
                case 1 -> burnDuration = value;
                case 2 -> cookTotal = Math.max(1, value);
                case 3 -> slotProgress[0] = value;
                case 4 -> slotProgress[1] = value;
                case 5 -> slotProgress[2] = value;
                case 6 -> slotProgress[3] = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 7;
        }
    };

    public SimpleFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.SIMPLE_FURNACE.get(), pos, state);
    }

    public SimpleFurnaceType getFurnaceType() {
        if (this.getBlockState().getBlock() instanceof SimpleFurnaceBlock b) {
            return b.furnaceType();
        }
        return SimpleFurnaceType.MUD_BRICK;
    }

    public ItemStackHandler itemStorage() {
        return this.itemStorage;
    }

    public ContainerData getData() {
        return this.data;
    }

    /** Only allow inserting the same item type into all input slots of a multi-slot furnace. */
    public boolean canAcceptSameInput(ItemStack candidate) {
        if (candidate.isEmpty()) return false;
        int slots = getFurnaceType().inputSlots.length;
        for (int i = 0; i < slots; i++) {
            ItemStack existing = this.itemStorage.getStackInSlot(i);
            if (!existing.isEmpty() && !ItemStack.isSameItem(existing, candidate)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isAuxItem(ItemStack stack) {
        return stack.is(Items.FLINT_AND_STEEL)
                || stack.is(Items.FIRE_CHARGE)
                || stack.is(Items.TORCH)
                || stack.is(Items.SOUL_TORCH);
    }

    public static int fuelBurnTime(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(FoundryCatalog.COKE.get())) return 3200;
        return stack.getBurnTime(RecipeType.SMELTING);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SimpleFurnaceBlockEntity be) {
        boolean changed = false;
        SimpleFurnaceType type = be.getFurnaceType();
        int inputCount = type.inputSlots.length;

        if (be.burnTime > 0) {
            be.burnTime--;
            changed = true;
        }

        // Check if at least one slot has a valid smeltable item
        boolean anyWork = false;
        for (int i = 0; i < inputCount; i++) {
            if (be.isSlotSmeltable(level, type, i)) {
                anyWork = true;
                be.cookTotal = be.computeCookTotal(level, type, i);
                break;
            }
        }

        // Auto-continue burning if already lit and fuel remains; otherwise require ignition to light cold furnace!
        if (anyWork && be.burnTime <= 0) {
            ItemStack fuel = be.itemStorage.getStackInSlot(SLOT_FUEL);
            int burn = fuelBurnTime(fuel);
            if (burn > 0) {
                if (be.lit) {
                    // Already lit with remaining fuel -> auto-reignite without consuming ignition item
                    if (fuel.hasCraftingRemainingItem()) {
                        be.itemStorage.setStackInSlot(SLOT_FUEL, fuel.getCraftingRemainingItem());
                    } else {
                        fuel.shrink(1);
                        be.itemStorage.setStackInSlot(SLOT_FUEL, fuel);
                    }
                    be.burnTime = burn;
                    be.burnDuration = burn;
                    changed = true;
                } else {
                    // Cold furnace -> requires ignition item in SLOT_AUX
                    ItemStack aux = be.itemStorage.getStackInSlot(SLOT_AUX);
                    if (isAuxItem(aux)) {
                        if (fuel.hasCraftingRemainingItem()) {
                            be.itemStorage.setStackInSlot(SLOT_FUEL, fuel.getCraftingRemainingItem());
                        } else {
                            fuel.shrink(1);
                            be.itemStorage.setStackInSlot(SLOT_FUEL, fuel);
                        }
                        if (aux.isDamageableItem()) {
                            aux.setDamageValue(aux.getDamageValue() + 1);
                            if (aux.getDamageValue() >= aux.getMaxDamage()) {
                                aux = ItemStack.EMPTY;
                            }
                            be.itemStorage.setStackInSlot(SLOT_AUX, aux);
                        } else {
                            aux.shrink(1);
                            be.itemStorage.setStackInSlot(SLOT_AUX, aux);
                        }
                        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.75F, 1.0F);
                        be.burnTime = burn;
                        be.burnDuration = burn;
                        be.lit = true;
                        changed = true;
                    }
                }
            } else if (be.lit) {
                // Out of fuel and burnTime hit 0 -> fire goes out, next time needs ignition
                be.lit = false;
                changed = true;
            }
        } else if (!anyWork && be.burnTime <= 0 && be.lit) {
            be.lit = false;
            changed = true;
        }

        // Advance EVERY active input slot simultaneously while burning!
        for (int i = 0; i < inputCount; i++) {
            if (be.isSlotSmeltable(level, type, i)) {
                if (be.burnTime > 0) {
                    be.slotProgress[i]++;
                    if (be.slotProgress[i] >= be.cookTotal) {
                        be.slotProgress[i] = 0;
                        be.finishSmelt(level, pos, type, i);
                    }
                    changed = true;
                } else if (be.slotProgress[i] > 0) {
                    be.slotProgress[i] = Math.max(0, be.slotProgress[i] - 2);
                    changed = true;
                }
            } else if (be.slotProgress[i] != 0) {
                be.slotProgress[i] = 0;
                changed = true;
            }
        }

        boolean isLitNow = be.burnTime > 0;
        if (state.hasProperty(SimpleFurnaceBlock.LIT) && state.getValue(SimpleFurnaceBlock.LIT) != isLitNow) {
            level.setBlock(pos, state.setValue(SimpleFurnaceBlock.LIT, isLitNow), 3);
        }

        if (changed) {
            be.setChanged();
        }
    }

    private int computeCookTotal(Level level, SimpleFurnaceType type, int slot) {
        ItemStack in = this.itemStorage.getStackInSlot(slot);
        if (canMoltenSmelt(in, type)) {
            return type.cookTicks;
        }
        Optional<RecipeHolder<SmeltingRecipe>> match = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(in), level);
        if (match.isPresent()) {
            int base = Math.max(20, match.get().value().getCookingTime());
            float mult = switch (type.tier) {
                case 1 -> 1.0F;
                case 2 -> 0.5F;
                default -> 0.25F;
            };
            return Math.max(20, Math.round(base * mult));
        }
        return type.cookTicks;
    }

    private static boolean isAllowedForTier(SimpleFurnaceType type, ResourceLocation recipeId, ItemStack input, ItemStack result) {
        String ns = recipeId.getNamespace();
        if (type.tier >= 3) {
            return true;
        }
        if (!"minecraft".equals(ns) && !"grittycraft".equals(ns)) {
            return false;
        }
        String resPath = BuiltInRegistries.ITEM.getKey(result.getItem()).getPath();
        if (resPath.equals("kiln_brick") || resPath.equals("refractory_brick") || resPath.equals("advanced_refractory_lining")) {
            return false;
        }
        if (type.tier == 2) {
            return true;
        }
        if (result.has(DataComponents.FOOD) || result.is(Items.CHARCOAL)
                || result.is(Items.BRICK) || result.is(Items.STONE)
                || resPath.equals("mud_brick") || resPath.equals("stone_brick")
                || result.is(Items.SMOOTH_STONE) || result.is(Items.CRACKED_STONE_BRICKS)
                || result.is(Items.CRACKED_DEEPSLATE_BRICKS) || result.is(Items.CRACKED_DEEPSLATE_TILES)
                || result.is(Items.CRACKED_NETHER_BRICKS) || result.is(Items.CRACKED_POLISHED_BLACKSTONE_BRICKS)
                || result.is(Items.TERRACOTTA) || result.is(Items.GLASS)
                || result.is(Items.SMOOTH_SANDSTONE) || result.is(Items.SMOOTH_RED_SANDSTONE)
                || result.is(Items.SMOOTH_BASALT) || result.is(Items.SMOOTH_QUARTZ)
                || result.is(Items.SPONGE) || result.is(Items.GREEN_DYE)
                || result.is(Items.LIME_DYE) || result.is(Items.DEEPSLATE)) {
            return true;
        }
        if (resPath.endsWith("_ingot") || resPath.endsWith("_nugget") || resPath.contains("crucible")) {
            return false;
        }
        return "minecraft".equals(ns);
    }

    private boolean canMoltenSmelt(ItemStack in, SimpleFurnaceType type) {
        if (!type.canSmeltMolten()) {
            return false;
        }
        MoltenMetalCatalog.SmeltResult sr = MoltenMetalCatalog.resolveSmelting(in);
        if (sr == null || sr.metal().isSlag()) {
            return false;
        }
        ItemStack out = this.itemStorage.getStackInSlot(SLOT_OUTPUT);
        return out.is(Items.BUCKET) && out.getCount() == 1;
    }

    private boolean isSlotSmeltable(Level level, SimpleFurnaceType type, int slot) {
        ItemStack in = this.itemStorage.getStackInSlot(slot);
        if (in.isEmpty()) return false;
        if (canMoltenSmelt(in, type)) return true;
        Optional<RecipeHolder<SmeltingRecipe>> match = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(in), level);
        if (match.isPresent()) {
            ItemStack result = match.get().value().getResultItem(level.registryAccess());
            return isAllowedForTier(type, match.get().id(), in, result) && canStoreOutput(result);
        }
        return false;
    }

    private boolean canStoreOutput(ItemStack result) {
        if (result.isEmpty()) return false;
        ItemStack out = this.itemStorage.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private void finishSmelt(Level level, BlockPos pos, SimpleFurnaceType type, int inputSlot) {
        ItemStack in = this.itemStorage.getStackInSlot(inputSlot);
        if (canMoltenSmelt(in, type)) {
            MoltenMetalCatalog.SmeltResult sr = MoltenMetalCatalog.resolveSmelting(in);
            if (sr != null) {
                in.shrink(1);
                this.itemStorage.setStackInSlot(inputSlot, in);
                this.itemStorage.setStackInSlot(SLOT_OUTPUT, MoltenBucketItem.create(sr.metal(), sr.amountMb()));
                this.storedXp += 0.5F;
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 0.7F, 1.0F);
                return;
            }
        }

        Optional<RecipeHolder<SmeltingRecipe>> match = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(in), level);
        if (match.isEmpty()) return;
        ItemStack result = match.get().value().assemble(new SingleRecipeInput(in), level.registryAccess());
        if (!isAllowedForTier(type, match.get().id(), in, result) || !canStoreOutput(result)) return;

        in.shrink(1);
        this.itemStorage.setStackInSlot(inputSlot, in);
        ItemStack out = this.itemStorage.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) {
            this.itemStorage.setStackInSlot(SLOT_OUTPUT, result.copy());
        } else {
            out.grow(result.getCount());
            this.itemStorage.setStackInSlot(SLOT_OUTPUT, out);
        }
        this.storedXp += Math.max(0.1F, match.get().value().getExperience());
        level.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.55F, 1.0F);
    }

    public void awardStoredExperience(Player player) {
        if (this.level instanceof ServerLevel sl && this.storedXp >= 0.01F) {
            int orbs = (int) Math.floor(this.storedXp);
            float frac = this.storedXp - orbs;
            if (frac > 0.0F && sl.random.nextFloat() < frac) {
                orbs++;
            }
            if (orbs > 0) {
                ExperienceOrb.award(sl, player.position(), orbs);
            }
            this.storedXp = 0.0F;
            this.setChanged();
        }
    }

    public void dropContents() {
        if (this.level == null) return;
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            ItemStack s = this.itemStorage.getStackInSlot(i);
            if (!s.isEmpty()) {
                Block.popResource(this.level, this.worldPosition, s.copy());
                this.itemStorage.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(getFurnaceType().displayName);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SimpleFurnaceMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", this.itemStorage.serializeNBT(registries));
        tag.putInt("BurnTime", this.burnTime);
        tag.putInt("BurnDuration", this.burnDuration);
        tag.putBoolean("Lit", this.lit);
        tag.putIntArray("SlotProgress", this.slotProgress);
        tag.putInt("CookTotal", this.cookTotal);
        tag.putFloat("StoredXp", this.storedXp);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            this.itemStorage.deserializeNBT(registries, tag.getCompound("Items"));
            if (this.itemStorage.getSlots() < TOTAL_SLOTS) {
                int oldCount = this.itemStorage.getSlots();
                ItemStack[] saved = new ItemStack[oldCount];
                for (int i = 0; i < oldCount; i++) {
                    saved[i] = this.itemStorage.getStackInSlot(i).copy();
                }
                this.itemStorage.setSize(TOTAL_SLOTS);
                for (int i = 0; i < oldCount; i++) {
                    this.itemStorage.setStackInSlot(i, saved[i]);
                }
            }
        }
        this.burnTime = tag.getInt("BurnTime");
        this.burnDuration = tag.getInt("BurnDuration");
        this.lit = tag.getBoolean("Lit");
        if (tag.contains("SlotProgress")) {
            int[] arr = tag.getIntArray("SlotProgress");
            System.arraycopy(arr, 0, this.slotProgress, 0, Math.min(arr.length, SLOT_INPUT_COUNT));
        }
        this.cookTotal = Math.max(1, tag.contains("CookTotal") ? tag.getInt("CookTotal") : 200);
        this.storedXp = tag.getFloat("StoredXp");
    }
}
