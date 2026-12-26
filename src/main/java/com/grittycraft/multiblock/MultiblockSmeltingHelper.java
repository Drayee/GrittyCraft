package com.grittycraft.multiblock;

import com.grittycraft.metallurgy.FoundryCatalog;
import com.grittycraft.metallurgy.MetalBucketItem;
import com.grittycraft.metallurgy.MoltenMetal;
import com.grittycraft.metallurgy.MoltenMetalCatalog;
import com.grittycraft.metallurgy.MultiFluidBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.Optional;

/**
 * Pure smelting, fuel, flux, and slot-range helpers extracted from
 * {@link MultiblockControllerBlockEntity}.
 */
final class MultiblockSmeltingHelper {
    private MultiblockSmeltingHelper() {
    }

    static boolean isCokeInput(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return stack.is(Items.COAL) || stack.is(ItemTags.LOGS)
                || ("grittycraft".equals(id.getNamespace())
                && (id.getPath().equals("bituminous_coal_ore") || id.getPath().equals("bituminous_coal_shard")));
    }

    static int fuelValueOf(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(FoundryCatalog.COKE.get())) return 1600;
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) return 800;
        if (stack.is(Items.BLAZE_ROD)) return 2400;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if ("grittycraft".equals(id.getNamespace())) {
            if ("bituminous_coal_shard".equals(id.getPath())) return 400;
            if ("bituminous_coal_ore".equals(id.getPath())) return 1000;
        }
        return 0;
    }

    static int fluxValueOf(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(FoundryCatalog.FLUX_POWDER.get())) return 4;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if ("grittycraft".equals(id.getNamespace())) {
            if ("calcite_shard".equals(id.getPath())) return 2;
            if ("calcite_ore".equals(id.getPath())) return 6;
        }
        return 0;
    }

    static boolean hasAnyInput(ItemStackHandler storage, MultiblockFurnaceType type) {
        for (int i = 0; i < type.oreSlots.length; i++) {
            if (!storage.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static boolean canAcceptOreInput(Level level, ItemStackHandler storage, MultiblockFurnaceType type,
                                     MoltenMetal activeMetal, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (type == MultiblockFurnaceType.COKE_OVEN) {
            if (!isCokeInput(stack)) {
                return false;
            }
            for (int i = 0; i < type.oreSlots.length; i++) {
                ItemStack existing = storage.getStackInSlot(i);
                if (!existing.isEmpty() && !ItemStack.isSameItem(existing, stack)) {
                    return false;
                }
            }
            return true;
        }
        if (type == MultiblockFurnaceType.BRICK_KILN) {
            if (!isBrickKilnInput(level, stack)) {
                return false;
            }
            for (int i = 0; i < type.oreSlots.length; i++) {
                ItemStack existing = storage.getStackInSlot(i);
                if (!existing.isEmpty() && !ItemStack.isSameItem(existing, stack)) {
                    return false;
                }
            }
            return true;
        }
        MoltenMetalCatalog.SmeltResult smelt = MoltenMetalCatalog.resolveSmelting(stack);
        if (smelt == null || smelt.metal().isSlag()) {
            return false;
        }
        return activeMetal == null || activeMetal == smelt.metal();
    }

    private static boolean isBrickKilnInput(Level level, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (level != null) {
            Optional<RecipeHolder<net.minecraft.world.item.crafting.SmeltingRecipe>> match = level.getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level);
            if (match.isPresent()) {
                return true;
            }
        }
        return MoltenMetalCatalog.resolveSmelting(stack) != null;
    }

    static boolean canInsertIntoRange(ItemStackHandler storage, int start, int count, ItemStack stack) {
        for (int i = start; i < start + count; i++) {
            ItemStack cur = storage.getStackInSlot(i);
            if (cur.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(cur, stack)
                    && cur.getCount() + stack.getCount() <= cur.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    static void insertIntoRange(ItemStackHandler storage, int start, int count, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int i = start; i < start + count && !remaining.isEmpty(); i++) {
            ItemStack cur = storage.getStackInSlot(i);
            if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, remaining)) {
                int space = cur.getMaxStackSize() - cur.getCount();
                int move = Math.min(space, remaining.getCount());
                if (move > 0) {
                    cur.grow(move);
                    remaining.shrink(move);
                    storage.setStackInSlot(i, cur);
                }
            }
        }
        for (int i = start; i < start + count && !remaining.isEmpty(); i++) {
            if (storage.getStackInSlot(i).isEmpty()) {
                storage.setStackInSlot(i, remaining.copy());
                remaining = ItemStack.EMPTY;
            }
        }
    }

    static MoltenMetal getTankMetal(MultiFluidBuffer buffer) {
        for (FluidStack fs : buffer.view()) {
            if (!fs.isEmpty()) {
                MoltenMetal m = MoltenMetalCatalog.forFluidStack(fs);
                if (m != null && !m.isSlag()) {
                    return m;
                }
            }
        }
        return null;
    }

    static MoltenMetal getActiveMetal(ItemStackHandler storage, MultiblockFurnaceType type, MultiFluidBuffer buffer) {
        MoltenMetal tankMetal = getTankMetal(buffer);
        if (tankMetal != null) {
            return tankMetal;
        }
        for (int i = 0; i < type.oreSlots.length; i++) {
            ItemStack s = storage.getStackInSlot(i);
            if (!s.isEmpty()) {
                MoltenMetalCatalog.SmeltResult r = MoltenMetalCatalog.resolveSmelting(s);
                if (r != null && !r.metal().isSlag()) {
                    return r.metal();
                }
            }
        }
        return null;
    }

    static int tickCokeOven(Level level, BlockPos pos, MultiblockFurnaceType type,
                            ItemStackHandler storage, int[] slotProgress, int creosoteMb) {
        // Stop working when the creosote tank is full (still allow draining into buckets!)
        if (creosoteMb >= type.tankCapacity) {
            return tryFillCreosoteBucket(level, pos, storage, creosoteMb);
        }
        int needed = type.smeltTicks;
        for (int i = 0; i < type.oreSlots.length; i++) {
            ItemStack in = storage.getStackInSlot(i);
            if (in.isEmpty() || !isCokeInput(in)) {
                slotProgress[i] = 0;
                continue;
            }
            boolean isLog = in.is(ItemTags.LOGS);
            ItemStack out = isLog
                    ? new ItemStack(Items.CHARCOAL)
                    : new ItemStack(FoundryCatalog.COKE.get());
            if (!canInsertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                    MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT, out)) {
                continue;
            }
            slotProgress[i]++;
            if (slotProgress[i] >= needed) {
                slotProgress[i] = 0;
                in.shrink(1);
                storage.setStackInSlot(i, in);
                insertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                        MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT, out);
                // 10 mB creosote per coke, 5 mB per charcoal
                creosoteMb = Math.min(type.tankCapacity, creosoteMb + (isLog ? 5 : 10));
                if (!isLog && level.random.nextFloat() < 0.30F) {
                    insertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                            MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT,
                            new ItemStack(FoundryCatalog.COAL_TAR.get()));
                }
                if (level.random.nextFloat() < 0.25F) {
                    insertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                            MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT,
                            new ItemStack(FoundryCatalog.COKE_ASH.get()));
                }
                level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.9F);
            }
        }
        return tryFillCreosoteBucket(level, pos, storage, creosoteMb);
    }

    static boolean isEmptyBucket(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(Items.BUCKET)) return true;
        return stack.getItem() instanceof MetalBucketItem
                && "empty".equals(MetalBucketItem.getContentKind(stack));
    }

    static int tryFillCreosoteBucket(Level level, BlockPos pos, ItemStackHandler storage, int creosoteMb) {
        if (creosoteMb >= 1000) {
            ItemStack bucketSlot = storage.getStackInSlot(MultiblockControllerBlockEntity.SLOT_SLAG_START);
            if (isEmptyBucket(bucketSlot)) {
                ItemStack filled = bucketSlot.getItem() instanceof MetalBucketItem
                        ? MetalBucketItem.createLiquid(MetalBucketItem.getBucketMetal(bucketSlot), "creosote")
                        : new ItemStack(FoundryCatalog.CREOSOTE_BUCKET.get());
                if (bucketSlot.getCount() == 1) {
                    storage.setStackInSlot(MultiblockControllerBlockEntity.SLOT_SLAG_START, filled);
                    creosoteMb -= 1000;
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.75F, 1.0F);
                } else if (canInsertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                        MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT, filled)) {
                    bucketSlot.shrink(1);
                    storage.setStackInSlot(MultiblockControllerBlockEntity.SLOT_SLAG_START, bucketSlot);
                    insertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                            MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT, filled);
                    creosoteMb -= 1000;
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.75F, 1.0F);
                }
            }
        }
        return creosoteMb;
    }

    static boolean tickBrickKiln(Level level, BlockPos pos, MultiblockFurnaceType type,
                                 ItemStackHandler storage, int[] slotProgress, int heat) {
        boolean changed = false;
        int needed = type.smeltTicks;
        for (int i = 0; i < type.oreSlots.length; i++) {
            ItemStack in = storage.getStackInSlot(i);
            if (in.isEmpty() || heat < 450) {
                slotProgress[i] = 0;
                continue;
            }
            ItemStack out = ItemStack.EMPTY;
            Optional<RecipeHolder<net.minecraft.world.item.crafting.SmeltingRecipe>> match = level.getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(in), level);
            if (match.isPresent()) {
                out = match.get().value().getResultItem(level.registryAccess()).copy();
            }
            if (out.isEmpty() || !canInsertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                    MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT, out)) {
                continue;
            }
            slotProgress[i]++;
            if (slotProgress[i] >= needed) {
                slotProgress[i] = 0;
                in.shrink(1);
                storage.setStackInSlot(i, in);
                insertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_OUTPUT_START,
                        MultiblockControllerBlockEntity.SLOT_OUTPUT_COUNT, out);
                if (level.random.nextFloat() < 0.25F) {
                    insertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_SLAG_START, 1,
                            new ItemStack(FoundryCatalog.SLAG.get()));
                }
                level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.9F);
                changed = true;
            }
        }
        return changed;
    }

    static int tickMoltenFurnace(Level level, BlockPos pos, MultiblockFurnaceType type,
                                 ItemStackHandler storage, MultiFluidBuffer moltenBuffer,
                                 int[] slotProgress, int heat, int fluxCharge, Runnable onChanged) {
        int needed = type.smeltTicks;
        int tankCap = type.tankCapacity;
        MoltenMetal lockedMetal = getTankMetal(moltenBuffer);

        for (int i = 0; i < type.oreSlots.length; i++) {
            ItemStack stack = storage.getStackInSlot(i);
            if (stack.isEmpty()) {
                slotProgress[i] = 0;
                continue;
            }
            MoltenMetalCatalog.SmeltResult result = MoltenMetalCatalog.resolveSmelting(stack);
            if (result == null || result.metal().isSlag() || heat < result.minHeat()) {
                slotProgress[i] = 0;
                continue;
            }
            if (lockedMetal != null && result.metal() != lockedMetal) {
                slotProgress[i] = 0;
                continue;
            }
            boolean boost = result.fluxBoostable() && fluxCharge > 0;
            int yieldMb = boost ? (int) Math.round(result.amountMb() * 1.5) : result.amountMb();
            int freeSpace = Math.max(0, tankCap - moltenBuffer.getTotalAmount());
            if (freeSpace < yieldMb) {
                continue;
            }

            slotProgress[i]++;
            if (slotProgress[i] >= needed) {
                slotProgress[i] = 0;
                stack.shrink(1);
                storage.setStackInSlot(i, stack);
                if (boost) {
                    fluxCharge--;
                }
                moltenBuffer.addMolten(result.metal(), yieldMb, IFluidHandler.FluidAction.EXECUTE);
                lockedMetal = result.metal();
                if (result.slagMb() > 0 && level.random.nextFloat() < (boost ? 0.25F : 0.50F)) {
                    insertIntoRange(storage, MultiblockControllerBlockEntity.SLOT_SLAG_START,
                            type.slagSlots.length, new ItemStack(FoundryCatalog.SLAG.get()));
                }
                level.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.65F, 1.0F);
                onChanged.run();
            }
        }
        return fluxCharge;
    }
}
