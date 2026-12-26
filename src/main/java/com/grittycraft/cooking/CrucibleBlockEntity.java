package com.grittycraft.cooking;

import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Timed melting porcelain crucible BlockEntity.
 * Accepts all crushed stones ({@code crushed_*}), cobblestone, cobbled deepslate,
 * gravel, netherrack (250 mB each), and magma blocks (1000 mB each), melting them
 * over time into liquid lava when a heat source is underneath (directly or via a pot stand).
 */
public class CrucibleBlockEntity extends BlockEntity implements IFluidHandler {
    public static final int CAPACITY_MB = 4000;

    private int solidMb;
    private int lavaMb;

    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(GrittyBlockEntities.CRUCIBLE.get(), pos, state);
    }

    public int solidMb() {
        return this.solidMb;
    }

    public int lavaMb() {
        return this.lavaMb;
    }

    public static int meltableValueMb(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.is(Items.MAGMA_BLOCK)) {
            return 1000;
        }
        if (stack.is(Items.COBBLESTONE) || stack.is(Items.COBBLED_DEEPSLATE)
                || stack.is(Items.NETHERRACK) || stack.is(Items.GRAVEL)
                || stack.is(Items.BASALT) || stack.is(Items.BLACKSTONE)) {
            return 250;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (path.startsWith("crushed_")) {
            return 250;
        }
        return 0;
    }

    public static int heatRateMbPerTick(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(CookingCatalog.POT_STAND.get())) {
            below = level.getBlockState(pos.below(2));
        }
        if (below.is(Blocks.LAVA) || below.is(MultiblockCatalog.FIRE_EMBER.get())) {
            return 8; // ~1.5s per 250 mB stone
        }
        if (below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.SOUL_CAMPFIRE) || below.is(Blocks.SOUL_FIRE)) {
            return 6;
        }
        if (below.is(Blocks.CAMPFIRE) || below.is(Blocks.FIRE)) {
            return 4; // ~3.1s per 250 mB stone
        }
        return 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity be) {
        if (be.solidMb <= 0 || be.lavaMb >= CAPACITY_MB) {
            return;
        }
        int rate = heatRateMbPerTick(level, pos);
        if (rate <= 0) {
            return;
        }
        int melt = Math.min(rate, Math.min(be.solidMb, CAPACITY_MB - be.lavaMb));
        if (melt > 0) {
            be.solidMb -= melt;
            be.lavaMb += melt;
            be.setChanged();
            if (level instanceof ServerLevel sl && level.getGameTime() % 15 == 0) {
                sl.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5,
                        1, 0.15, 0.05, 0.15, 0.01);
            }
        }
    }

    public boolean tryAddSolid(Player player, ItemStack stack) {
        int val = meltableValueMb(stack);
        if (val <= 0) {
            return false;
        }
        if (this.solidMb + this.lavaMb + val > CAPACITY_MB) {
            player.displayClientMessage(Component.literal("§c坩埚已满 (" + (this.solidMb + this.lavaMb) + "/" + CAPACITY_MB + " mB)"), true);
            return true;
        }
        this.solidMb += val;
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        this.setChanged();
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
            int rate = heatRateMbPerTick(this.level, this.worldPosition);
            String heatHint = rate > 0 ? "正在熔炼 (" + (rate * 20) + " mB/s)" : "§c下方缺少热源";
            player.displayClientMessage(Component.literal(
                    "§6坩埚: §f熔岩 " + this.lavaMb + " mB | 待熔 " + this.solidMb + " mB §7(" + heatHint + ")"), true);
        }
        return true;
    }

    public boolean tryScoopLava(Player player, ItemStack bucket) {
        if (!bucket.is(Items.BUCKET) || this.lavaMb < 1000) {
            return false;
        }
        this.lavaMb -= 1000;
        this.setChanged();
        if (!player.getAbilities().instabuild) {
            bucket.shrink(1);
            ItemStack lava = new ItemStack(Items.LAVA_BUCKET);
            if (!player.getInventory().add(lava)) {
                player.drop(lava, false);
            }
        }
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }

    public void reportStatus(Player player) {
        int rate = this.level != null ? heatRateMbPerTick(this.level, this.worldPosition) : 0;
        String heat = rate > 0 ? "§a热源就绪 (" + (rate * 20) + " mB/s)" : "§c无热源";
        player.displayClientMessage(Component.literal(
                "§6坩埚: §f熔岩 " + this.lavaMb + " mB | 待熔 " + this.solidMb + " mB | " + heat), true);
    }

    // --- IFluidHandler (Fluids.LAVA) ---
    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        return this.lavaMb > 0 ? new FluidStack(Fluids.LAVA, this.lavaMb) : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return CAPACITY_MB;
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        return stack.getFluid() == Fluids.LAVA;
    }

    @Override
    public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
        return 0;
    }

    @Override
    public @NotNull FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
        if (resource.isEmpty() || resource.getFluid() != Fluids.LAVA) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, @NotNull FluidAction action) {
        int take = Math.min(this.lavaMb, maxDrain);
        if (take <= 0) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            this.lavaMb -= take;
            this.setChanged();
        }
        return new FluidStack(Fluids.LAVA, take);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("SolidMb", this.solidMb);
        tag.putInt("LavaMb", this.lavaMb);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.solidMb = tag.getInt("SolidMb");
        this.lavaMb = tag.getInt("LavaMb");
    }
}
