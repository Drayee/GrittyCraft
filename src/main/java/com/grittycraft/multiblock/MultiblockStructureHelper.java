package com.grittycraft.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure structure formation, dissolution, and status-reporting helpers extracted from
 * {@link MultiblockControllerBlockEntity} to keep the block entity focused on smelting and sync.
 */
final class MultiblockStructureHelper {
    private MultiblockStructureHelper() {
    }

    static void reportUnformedStatus(Level level, BlockPos controllerPos, Block controllerBlock,
                                     Direction facing, ServerPlayer player) {
        List<MultiblockPattern> patterns = MultiblockDefinitions.patternsForController(controllerBlock);
        if (patterns.isEmpty()) {
            return;
        }
        MultiblockPattern.MatchResult firstFailure = null;
        for (MultiblockPattern pattern : patterns) {
            MultiblockPattern.MatchResult result = pattern.check(level, controllerPos, facing);
            if (result.valid()) {
                player.displayClientMessage(
                        Component.literal("§e结构完整！§r请手持 §b活动扳手§r 右键控制器切换为整体建筑"),
                        true
                );
                return;
            }
            if (firstFailure == null) {
                firstFailure = result;
            }
        }
        if (firstFailure != null && firstFailure.missingPos() != null) {
            BlockPos mp = firstFailure.missingPos();
            player.displayClientMessage(
                    Component.literal("§c未成型：§r坐标 (" + mp.getX() + ", " + mp.getY() + ", " + mp.getZ()
                            + ") 缺少 §e" + firstFailure.expectedHint()),
                    true
            );
        }
    }

    static @Nullable String tryFormWithFeedback(Level level, BlockPos controllerPos, Block controllerBlock,
                                                Direction facing, List<BlockPos> outShellPositions,
                                                @Nullable ServerPlayer feedbackPlayer) {
        return tryFormPreferred(level, controllerPos, controllerBlock, facing, null, outShellPositions, feedbackPlayer);
    }

    static @Nullable String tryFormPreferred(Level level, BlockPos controllerPos, Block controllerBlock,
                                             Direction facing, @Nullable String preferredPatternId,
                                             List<BlockPos> outShellPositions,
                                             @Nullable ServerPlayer feedbackPlayer) {
        List<MultiblockPattern> patterns = new ArrayList<>(MultiblockDefinitions.patternsForController(controllerBlock));
        if (patterns.isEmpty()) {
            return null;
        }
        if (preferredPatternId != null && !preferredPatternId.isEmpty()) {
            patterns.sort((a, b) -> Boolean.compare(
                    !preferredPatternId.equals(a.id()),
                    !preferredPatternId.equals(b.id())
            ));
        }
        MultiblockPattern.MatchResult firstFailure = null;
        for (MultiblockPattern pattern : patterns) {
            MultiblockPattern.MatchResult result = pattern.check(level, controllerPos, facing);
            if (result.valid()) {
                placeShells(level, controllerPos, facing, pattern.id(), result.members(), outShellPositions);
                if (feedbackPlayer != null) {
                    feedbackPlayer.displayClientMessage(
                            Component.literal("§a已成型为冶炼多方块！§r" + pattern.dimensionsLabel()),
                            true
                    );
                }
                return pattern.id();
            }
            if (firstFailure == null) {
                firstFailure = result;
            }
        }
        if (feedbackPlayer != null && firstFailure != null && firstFailure.missingPos() != null) {
            BlockPos mp = firstFailure.missingPos();
            feedbackPlayer.displayClientMessage(
                    Component.literal("§c无法成型：§r坐标 (" + mp.getX() + ", " + mp.getY() + ", " + mp.getZ()
                            + ") 缺少 §e" + firstFailure.expectedHint()),
                    true
            );
        }
        return null;
    }

    private static void placeShells(Level level, BlockPos controllerPos, Direction facing,
                                    String patternId, List<MultiblockPattern.MemberCell> members,
                                    List<BlockPos> shellPositions) {
        MultiblockPattern pattern = MultiblockDefinitions.get(patternId);
        shellPositions.clear();
        Set<BlockPos> placed = new HashSet<>();
        BlockState shellState = MultiblockCatalog.MULTIBLOCK_SHELL.get().defaultBlockState();

        for (MultiblockPattern.MemberCell cell : members) {
            BlockPos memberPos = cell.pos().immutable();
            BlockState original = level.getBlockState(memberPos);
            level.setBlock(memberPos, shellState, Block.UPDATE_ALL);
            if (level.getBlockEntity(memberPos) instanceof MultiblockShellBlockEntity shell) {
                shell.configure(controllerPos, original, patternId, cell.lx(), cell.ly(), cell.lz(), facing);
            }
            shellPositions.add(memberPos);
            placed.add(memberPos);
        }
        if (pattern == null) {
            return;
        }
        // Seal any hollow interior cells containing model geometry so players never fall inside.
        for (int y = 0; y < pattern.height(); y++) {
            for (int z = 0; z < pattern.depth(); z++) {
                for (int x = 0; x < pattern.width(); x++) {
                    if (!MultiblockCollisionShapes.hasCollisionCell(patternId, x, y, z)) {
                        continue;
                    }
                    placeOptionalShell(level, controllerPos, facing, pattern, patternId, shellState,
                            x, y, z, placed, shellPositions);
                }
            }
        }
        // Place exterior zero-clipping ladder shells (Blast Furnace & Advanced Blast Furnace).
        for (int[] lc : MultiblockCollisionShapes.exteriorLadderCells(patternId)) {
            placeOptionalShell(level, controllerPos, facing, pattern, patternId, shellState,
                    lc[0], lc[1], lc[2], placed, shellPositions);
        }
    }

    private static void placeOptionalShell(Level level, BlockPos controllerPos, Direction facing,
                                           MultiblockPattern pattern, String patternId, BlockState shellState,
                                           int x, int y, int z, Set<BlockPos> placed, List<BlockPos> shellPositions) {
        BlockPos p = pattern.worldPosFor(controllerPos, facing, x, y, z).immutable();
        if (p.equals(controllerPos) || placed.contains(p)) {
            return;
        }
        BlockState cur = level.getBlockState(p);
        if (cur.isAir() || cur.canBeReplaced()) {
            level.setBlock(p, shellState, Block.UPDATE_ALL);
            if (level.getBlockEntity(p) instanceof MultiblockShellBlockEntity shell) {
                shell.configure(controllerPos, cur, patternId, x, y, z, facing);
            }
            shellPositions.add(p);
            placed.add(p);
        }
    }

    static void restoreShells(Level level, List<BlockPos> shellPositions, @Nullable BlockPos skipPos) {
        List<BlockPos> toRestore = new ArrayList<>(shellPositions);
        shellPositions.clear();
        for (BlockPos shellPos : toRestore) {
            if (skipPos != null && shellPos.equals(skipPos)) {
                continue;
            }
            if (level.getBlockEntity(shellPos) instanceof MultiblockShellBlockEntity shell) {
                level.setBlock(shellPos, shell.getOriginalState(), Block.UPDATE_ALL);
            }
        }
    }
}
