package com.grittycraft.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class GrindManager {
    public static final int GRIND_TICKS = 40;
    private static final double MAX_DISTANCE_SQR = 36.0D;
    private static final Map<UUID, GrindJob> JOBS = new HashMap<>();

    private GrindManager() {
    }

    public static boolean start(ServerPlayer player, BlockPos pos, Item blade) {
        UUID uuid = player.getUUID();
        if (JOBS.containsKey(uuid)) {
            player.displayClientMessage(Component.translatable("message.grittycraft.already_grinding"), true);
            return false;
        }
        JOBS.put(uuid, new GrindJob(
                pos.immutable(),
                player.level().dimension(),
                blade,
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
            refundFlint(player);
            player.displayClientMessage(Component.translatable("message.grittycraft.grinding_cancelled"), true);
            return;
        }
        long remaining = job.finishTime - player.level().getGameTime();
        if (remaining <= 0) {
            JOBS.remove(player.getUUID());
            ItemStack stack = new ItemStack(job.blade);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            player.displayClientMessage(Component.translatable("message.grittycraft.grinding_done", new ItemStack(job.blade).getHoverName()), true);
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

    private static void refundFlint(ServerPlayer player) {
        ItemStack flint = new ItemStack(Items.FLINT);
        if (!player.getInventory().add(flint)) {
            player.drop(flint, false);
        }
    }

    public static void clear(ServerPlayer player) {
        JOBS.remove(player.getUUID());
    }

    private record GrindJob(BlockPos pos, ResourceKey<Level> dimension, Item blade, long finishTime) {
    }
}
