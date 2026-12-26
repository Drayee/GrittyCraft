package com.grittycraft.station;

import com.grittycraft.workbench.WorkbenchStationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Deterministic BFS discovery for connected workbenches, wooden tables, and work tables.
 * Both server and client call this so linked storage slot indices stay aligned 1:1.
 *
 * <p>Navigation tabs include connected workbench stations and any work block placed directly
 * on top ({@code pos.above()}) of a connected wooden table or work table. Tables themselves
 * are NOT added to the navigation tab bar.
 */
public final class TableClusterHelper {
    public static final int MAX_CLUSTER_BLOCKS = 16;

    private static final Comparator<BlockPos> POS_ORDER =
            Comparator.comparingInt((BlockPos p) -> p.getY())
                    .thenComparingInt(BlockPos::getX)
                    .thenComparingInt(BlockPos::getZ);

    private TableClusterHelper() {
    }

    public record LinkedSlotRef(TableStorageBlockEntity storage, int slotIndex) {
    }

    public record ClusterInfo(List<BlockPos> stations, List<LinkedSlotRef> linkedSlots) {
    }

    public static boolean isWorkBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof FurnitureCatalog.WoodenTableBlock
                || block instanceof FurnitureCatalog.WorkTableBlock) {
            return false;
        }
        if (block instanceof WorkbenchStationBlock || block instanceof SimpleFurnaceBlock) {
            return true;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof TableStorageBlockEntity) {
            return false;
        }
        return be instanceof MenuProvider || state.getMenuProvider(level, pos) != null;
    }

    public static ClusterInfo collectCluster(Level level, BlockPos origin) {
        if (level == null || origin == null) {
            return new ClusterInfo(List.of(), List.of());
        }
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin);
        queue.add(origin);

        while (!queue.isEmpty() && visited.size() < MAX_CLUSTER_BLOCKS) {
            BlockPos cur = queue.poll();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos next = cur.relative(dir);
                if (visited.contains(next)) {
                    continue;
                }
                if (FurnitureCatalog.canConnectTable(level.getBlockState(next))) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }

        List<BlockPos> sorted = new ArrayList<>(visited);
        sorted.sort(POS_ORDER);

        Set<BlockPos> stations = new LinkedHashSet<>();
        List<LinkedSlotRef> linkedSlots = new ArrayList<>();

        for (BlockPos pos : sorted) {
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();

            if (block instanceof WorkbenchStationBlock) {
                stations.add(pos);
            }
            if (level.getBlockEntity(pos) instanceof TableStorageBlockEntity storage) {
                // Only inspect the block directly above tables/work tables for work blocks
                BlockPos above = pos.above();
                if (isWorkBlock(level, above)) {
                    stations.add(above);
                }
                int activeSlots = storage.getActiveSlotCount();
                for (int i = 0; i < activeSlots; i++) {
                    linkedSlots.add(new LinkedSlotRef(storage, i));
                }
            }
        }

        return new ClusterInfo(new ArrayList<>(stations), linkedSlots);
    }
}
