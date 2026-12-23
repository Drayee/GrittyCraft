package com.grittycraft.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/**
 * Reusable 3D structure validation primitives for GrittyCraft multiblocks:
 * - Brick Kiln (3x3x3)
 * - Obsidian / Basalt Furnace (3x3x3)
 * - Blast Furnace (3x3x4)
 * - Advanced Blast Furnace (3x3x5)
 */
public final class MultiblockValidator {
    private MultiblockValidator() {
    }

    /**
     * Checks a rectangular shell starting from {@code origin} relative to {@code facing}
     * (width along right vector, height along UP, depth along backward vector).
     */
    public static boolean checkShell(Level level, BlockPos origin, Direction facing,
                                     int width, int height, int depth,
                                     Predicate<BlockState> wallPredicate) {
        Direction back = facing.getOpposite();
        Direction right = facing.getClockWise();
        for (int dy = 0; dy < height; dy++) {
            for (int dz = 0; dz < depth; dz++) {
                for (int dx = 0; dx < width; dx++) {
                    boolean isBoundary = dx == 0 || dx == width - 1
                            || dy == 0 || dy == height - 1
                            || dz == 0 || dz == depth - 1;
                    if (!isBoundary) {
                        continue;
                    }
                    BlockPos pos = origin.relative(right, dx).relative(back, dz).above(dy);
                    if (!wallPredicate.test(level.getBlockState(pos))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public static boolean isAnyBlock(BlockState state, Block... blocks) {
        for (Block block : blocks) {
            if (state.is(block)) {
                return true;
            }
        }
        return false;
    }
}
