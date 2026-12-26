package com.grittycraft.item;

import com.grittycraft.GrittyCraft;
import com.grittycraft.worldgen.OreVeinDefinitions;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Powered Magnetic Compass that instantaneously locates the nearest deterministic ore vein
 * ({@link OreVeinDefinitions}) without loading extra chunks.
 *
 * <ul>
 *   <li>Energy: 50,000 FE capacity (supports NeoForge {@code Capabilities.EnergyStorage.ITEM}).</li>
 *   <li>Right-click: spends 100 FE to lock onto the nearest ore vein in a 7x7 region (~224 blocks).</li>
 *   <li>While held with a target &amp; power: updates the 32-frame needle in real time and displays
 *       live distance, relative direction arrow, elevation delta, and battery % on the action bar.</li>
 *   <li>Shift + right-click: clears the active lock to stop passive energy drain (5 FE/s).</li>
 * </ul>
 */
public class MagneticCompassItem extends Item {
    public static final int MAX_ENERGY = 50_000;
    public static final int MAX_RECEIVE = 1_000;
    public static final int SCAN_COST_FE = 100;
    public static final int PASSIVE_COST_FE_PER_SEC = 5;
    private static final int SEARCH_REGION_RADIUS = 3; // 7x7 regions (~224 blocks radius)

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY =
            DATA_COMPONENTS.register("compass_energy", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** Encoded target string: {@code "x,y,z,veinId,displayName"}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TARGET =
            DATA_COMPONENTS.register("compass_target", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public record VeinTarget(int x, int y, int z, String veinId, String displayName) {
        public BlockPos pos() {
            return new BlockPos(x, y, z);
        }

        public String encode() {
            return x + "," + y + "," + z + "," + veinId + "," + displayName;
        }

        @Nullable
        public static VeinTarget decode(@Nullable String s) {
            if (s == null || s.isEmpty()) return null;
            String[] parts = s.split(",", 5);
            if (parts.length < 5) return null;
            try {
                return new VeinTarget(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        parts[3],
                        parts[4]
                );
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    public MagneticCompassItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static int getEnergy(ItemStack stack) {
        Integer v = stack.get(ENERGY.get());
        return v == null ? 0 : Mth.clamp(v, 0, MAX_ENERGY);
    }

    public static void setEnergy(ItemStack stack, int energy) {
        stack.set(ENERGY.get(), Mth.clamp(energy, 0, MAX_ENERGY));
    }

    @Nullable
    public static VeinTarget getTarget(ItemStack stack) {
        return VeinTarget.decode(stack.get(TARGET.get()));
    }

    public static void setTarget(ItemStack stack, @Nullable VeinTarget target) {
        if (target == null) {
            stack.remove(TARGET.get());
        } else {
            stack.set(TARGET.get(), target.encode());
        }
    }

    public static IEnergyStorage energyCapability(ItemStack stack) {
        return new ItemEnergyStorage(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        if (player.isShiftKeyDown()) {
            if (getTarget(stack) != null) {
                setTarget(stack, null);
                player.displayClientMessage(Component.literal("§7[磁罗盘] 已清除当前矿脉追踪（停止耗电）"), true);
            } else {
                int e = getEnergy(stack);
                player.displayClientMessage(Component.literal("§b[磁罗盘] 当前电量: §f" + e + " / " + MAX_ENERGY + " FE"), true);
            }
            return InteractionResultHolder.success(stack);
        }

        int energy = getEnergy(stack);
        if (!player.getAbilities().instabuild && energy < SCAN_COST_FE) {
            player.displayClientMessage(Component.literal("§c[磁罗盘] 电量不足！需要 " + SCAN_COST_FE + " FE 才能扫描（当前 " + energy + " FE）"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.7F, 0.6F);
            return InteractionResultHolder.fail(stack);
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.pass(stack);
        }

        VeinTarget found = findNearestVein(serverLevel, player.blockPosition());
        if (!player.getAbilities().instabuild) {
            setEnergy(stack, energy - SCAN_COST_FE);
        }
        if (found == null) {
            setTarget(stack, null);
            player.displayClientMessage(Component.literal("§e[磁罗盘] 附近未检测到矿脉"), true);
            return InteractionResultHolder.success(stack);
        }

        setTarget(stack, found);
        level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.85F, 1.25F);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held) {
            return;
        }
        VeinTarget target = getTarget(stack);
        if (target == null) {
            return;
        }

        // Passive power drain every 20 ticks (1s)
        if (!player.getAbilities().instabuild && level.getGameTime() % 20 == 0) {
            int e = getEnergy(stack);
            if (e <= 0) {
                setTarget(stack, null);
                player.displayClientMessage(Component.literal("§c[磁罗盘] 电量耗尽，已断开追踪"), true);
                return;
            }
            setEnergy(stack, e - PASSIVE_COST_FE_PER_SEC);
        }
    }

    @Nullable
    private static VeinTarget findNearestVein(ServerLevel level, BlockPos pos) {
        int rx = OreVeinDefinitions.toRegionCoord(pos.getX() >> 4);
        int rz = OreVeinDefinitions.toRegionCoord(pos.getZ() >> 4);
        long seed = level.getSeed();

        OreVeinDefinitions.PlacedVein best = null;
        double bestDist2 = Double.MAX_VALUE;
        for (int drx = -SEARCH_REGION_RADIUS; drx <= SEARCH_REGION_RADIUS; drx++) {
            for (int drz = -SEARCH_REGION_RADIUS; drz <= SEARCH_REGION_RADIUS; drz++) {
                for (OreVeinDefinitions.PlacedVein vein : OreVeinDefinitions.getVeinsForRegion(seed, rx + drx, rz + drz)) {
                    double dx = vein.centerX() - pos.getX();
                    double dz = vein.centerZ() - pos.getZ();
                    double d2 = dx * dx + dz * dz;
                    if (d2 < bestDist2) {
                        bestDist2 = d2;
                        best = vein;
                    }
                }
            }
        }
        if (best == null) {
            return null;
        }
        return new VeinTarget(best.centerX(), best.centerY(), best.centerZ(), best.type().id(), best.type().displayName());
    }

    /**
     * Client-side ItemProperty predicate value (0.0 .. 1.0) matching vanilla CompassItem's
     * 32-frame angle convention for {@code models/item/magnetic_compass.json}.
     */
    public static float needleAngle(ItemStack stack, @Nullable Level level, @Nullable Entity entity) {
        VeinTarget target = getTarget(stack);
        if (target == null || getEnergy(stack) <= 0 || entity == null || level == null) {
            // Gentle idle drift when unpowered or unlocked
            return (float) ((level != null ? (level.getGameTime() % 64) : 0) / 64.0);
        }
        double dx = (target.x() + 0.5) - entity.getX();
        double dz = (target.z() + 0.5) - entity.getZ();
        double angleToTarget = Math.atan2(dz, dx) / (Math.PI * 2.0);
        double playerRotation = Mth.positiveModulo(entity.getYRot() / 360.0, 1.0);
        double value = 0.5 - (playerRotation - 0.25 - angleToTarget);
        return (float) Mth.positiveModulo(value, 1.0);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(getEnergy(stack) * 13.0F / MAX_ENERGY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return getEnergy(stack) > MAX_ENERGY * 0.2 ? 0x38C6FF : 0xFF6B35;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int e = getEnergy(stack);
        int pct = Math.round(e * 100.0F / MAX_ENERGY);
        tooltip.add(Component.literal("电量: " + e + " / " + MAX_ENERGY + " FE (" + pct + "%)")
                .withStyle(e > 0 ? ChatFormatting.AQUA : ChatFormatting.RED));
        VeinTarget target = getTarget(stack);
        if (target != null) {
            tooltip.add(Component.literal("已锁定最近矿脉").withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.literal("当前未锁定矿脉").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("右键：快速扫描最近矿脉 (耗 " + SCAN_COST_FE + " FE)").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("潜行右键：清除追踪 (停止耗电)").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static final class ItemEnergyStorage implements IEnergyStorage {
        private final ItemStack stack;

        private ItemEnergyStorage(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            if (toReceive <= 0) return 0;
            int cur = getEnergy(this.stack);
            int accepted = Math.min(Math.min(toReceive, MAX_RECEIVE), MAX_ENERGY - cur);
            if (!simulate && accepted > 0) {
                setEnergy(this.stack, cur + accepted);
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            if (toExtract <= 0) return 0;
            int cur = getEnergy(this.stack);
            int extracted = Math.min(toExtract, cur);
            if (!simulate && extracted > 0) {
                setEnergy(this.stack, cur - extracted);
            }
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            return getEnergy(this.stack);
        }

        @Override
        public int getMaxEnergyStored() {
            return MAX_ENERGY;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
