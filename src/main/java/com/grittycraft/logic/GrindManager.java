package com.grittycraft.logic;

import com.grittycraft.tool.Blades;
import com.grittycraft.tool.ToolMaterial;
import com.grittycraft.tool.ToolMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GrindManager {
    public static final int GRIND_TICKS = 40;
    private static final double MAX_DISTANCE_SQR = 36.0D;
    private static final Map<UUID, GrindJob> JOBS = new HashMap<>();

    private GrindManager() {
    }

    public static ToolMaterial materialForInput(ItemStack input) {
        if (input.isEmpty() || input.is(Items.FLINT)) {
            return ToolMaterials.FLINT;
        }
        if (input.is(Items.SANDSTONE) || input.is(Items.RED_SANDSTONE)) {
            return ToolMaterials.SANDSTONE;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(input.getItem());
        String path = id.getPath();
        if (path.contains("sandstone")) {
            return ToolMaterials.SANDSTONE;
        }
        if (input.is(Items.COBBLESTONE) || path.equals("stone_chunk") || path.endsWith("_pebble")) {
            return ToolMaterials.STONE;
        }
        return ToolMaterials.FLINT;
    }

    public static ItemStack createBladeStack(Item blade, ItemStack input) {
        return Blades.withMaterial(new ItemStack(blade), materialForInput(input));
    }

    public static boolean start(ServerPlayer player, BlockPos pos, Item blade) {
        return start(player, pos, blade, new ItemStack(Items.FLINT));
    }

    public static boolean start(ServerPlayer player, BlockPos pos, Item blade, ItemStack input) {
        UUID uuid = player.getUUID();
        if (JOBS.containsKey(uuid)) {
            player.displayClientMessage(Component.translatable("message.grittycraft.already_grinding"), true);
            return false;
        }
        ItemStack output = createBladeStack(blade, input);
        ItemStack refund = input.isEmpty() ? new ItemStack(Items.FLINT) : input.copyWithCount(1);
        JOBS.put(uuid, new GrindJob(
                pos.immutable(),
                player.level().dimension(),
                output,
                refund,
                player.level().getGameTime() + GRIND_TICKS
        ));
        return true;
    }

    public static void tick(ServerPlayer player) {
        GrindJob job = JOBS.get(player.getUUID());
        if (job == null) {
            return;
        }
        if (player.level().dimension() != job.dimension || !isStillValid(player, job)) {
            JOBS.remove(player.getUUID());
            refundInput(player, job.refund);
            player.displayClientMessage(Component.translatable("message.grittycraft.grinding_cancelled"), true);
            return;
        }
        long remaining = job.finishTime - player.level().getGameTime();
        if (remaining <= 0) {
            JOBS.remove(player.getUUID());
            ItemStack stack = job.output.copy();
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            player.displayClientMessage(Component.translatable("message.grittycraft.grinding_done", job.output.getHoverName()), true);
        } else if (remaining % 5 == 0) {
            player.displayClientMessage(
                    Component.translatable("message.grittycraft.grinding", String.format("%.1f", remaining / 20.0F)),
                    true
            );
        }
    }

    private static boolean isStillValid(ServerPlayer player, GrindJob job) {
        Level level = player.level();
        if (!(level instanceof ServerLevel serverLevel) || serverLevel.dimension() != job.dimension) {
            return false;
        }
        BlockState state = level.getBlockState(job.pos);
        return state.is(com.grittycraft.registry.GrittyTags.GRINDABLE_BLOCKS)
                && player.distanceToSqr(Vec3.atCenterOf(job.pos)) <= MAX_DISTANCE_SQR;
    }

    private static void refundInput(ServerPlayer player, ItemStack refund) {
        ItemStack copy = refund.copy();
        if (!player.getInventory().add(copy)) {
            player.drop(copy, false);
        }
    }

    public static void clear(ServerPlayer player) {
        GrindJob job = JOBS.remove(player.getUUID());
        if (job != null) {
            refundInput(player, job.refund);
        }
    }

    private record GrindJob(BlockPos pos, ResourceKey<Level> dimension, ItemStack output, ItemStack refund, long finishTime) {
    }
}
