package com.grittycraft.machine;

import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.station.FurnitureCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Three-stage glue maker block entity aligned to {@code textures/gui/gui_glue_maker.png}:
 * water tank (4000 mB), bucket slot, 2 ingredient slots, stir tool slot, and glue output.
 */
public class GlueMakerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int ING_0 = 0;
    public static final int ING_1 = 1;
    public static final int BUCKET_SLOT = 2;
    public static final int STIR_SLOT = 3;
    public static final int OUTPUT_SLOT = 4;
    public static final int MAX_WATER_MB = 4000;
    public static final int WATER_PER_GLUE = 250;
    public static final int COOK_TIME = 200;

    private static final TagKey<Item> STIR_TOOLS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("grittycraft", "tools/stir"));

    private final ItemStackHandler items = new ItemStackHandler(5) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int waterMb;
    private int progress;
    private int cooking;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> waterMb;
                case 1 -> progress;
                case 2 -> cooking;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> waterMb = value;
                case 1 -> progress = value;
                case 2 -> cooking = value;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public GlueMakerBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.GLUE_MAKER.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public static boolean isGlueIngredient(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(Items.BONE) || stack.is(Items.BONE_MEAL)
                || stack.is(GrittyItems.TREE_RESIN.get())
                || stack.is(Items.SLIME_BALL);
    }

    public static boolean isStirTool(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(Items.STICK) || stack.is(STIR_TOOLS);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GlueMakerBlockEntity be) {
        // Fill tank from water bucket slot
        ItemStack bucket = be.items.getStackInSlot(BUCKET_SLOT);
        if (bucket.is(Items.WATER_BUCKET) && be.waterMb + 1000 <= MAX_WATER_MB) {
            be.waterMb += 1000;
            be.items.setStackInSlot(BUCKET_SLOT, new ItemStack(Items.BUCKET));
            be.setChanged();
        }

        boolean hasIng = isGlueIngredient(be.items.getStackInSlot(ING_0))
                || isGlueIngredient(be.items.getStackInSlot(ING_1));
        boolean hasStir = isStirTool(be.items.getStackInSlot(STIR_SLOT));
        ItemStack out = be.items.getStackInSlot(OUTPUT_SLOT);
        boolean canOut = out.isEmpty() || (out.is(GrittyItems.GLUE.get()) && out.getCount() < out.getMaxStackSize());

        if (hasIng && hasStir && be.waterMb >= WATER_PER_GLUE && canOut) {
            be.cooking = 1;
            be.progress++;
            if (be.progress >= COOK_TIME) {
                be.progress = 0;
                be.waterMb -= WATER_PER_GLUE;
                if (isGlueIngredient(be.items.getStackInSlot(ING_0))) {
                    be.items.extractItem(ING_0, 1, false);
                } else {
                    be.items.extractItem(ING_1, 1, false);
                }
                if (out.isEmpty()) {
                    be.items.setStackInSlot(OUTPUT_SLOT, new ItemStack(GrittyItems.GLUE.get(), 1));
                } else {
                    out.grow(1);
                    be.items.setStackInSlot(OUTPUT_SLOT, out);
                }
                ItemStack stir = be.items.getStackInSlot(STIR_SLOT);
                if (stir.isDamageableItem()) {
                    stir.setDamageValue(stir.getDamageValue() + 1);
                    if (stir.getDamageValue() >= stir.getMaxDamage()) {
                        be.items.setStackInSlot(STIR_SLOT, ItemStack.EMPTY);
                    }
                }
            }
            be.setChanged();
        } else {
            if (be.cooking != 0 || be.progress != 0) {
                be.cooking = 0;
                be.progress = 0;
                be.setChanged();
            }
        }

        int desiredStage = !be.items.getStackInSlot(OUTPUT_SLOT).isEmpty() ? 2 : (be.cooking == 1 ? 1 : 0);
        if (state.hasProperty(FurnitureCatalog.GlueMakerBlock.STAGE)
                && state.getValue(FurnitureCatalog.GlueMakerBlock.STAGE) != desiredStage) {
            level.setBlock(pos, state.setValue(FurnitureCatalog.GlueMakerBlock.STAGE, desiredStage), Block.UPDATE_ALL);
        }
    }

    public void dropContents() {
        if (level == null || level.isClientSide) return;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("WaterMb", waterMb);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        waterMb = tag.getInt("WaterMb");
        progress = tag.getInt("Progress");
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GlueMakerMenu(id, inv, this);
    }
}
