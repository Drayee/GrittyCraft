package com.grittycraft.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * 3D character-layer multiblock pattern supporting automatic 4-way horizontal rotation matching.
 * Layers are indexed [y][z][x], bottom-to-top, north-to-south, west-to-east in canonical NORTH facing.
 * Space (' ') means "ignore / any block".
 */
public final class MultiblockPattern {
    private final String id;
    private final String[][] layers; // [y][z], each string length = width
    private final Map<Character, Predicate<BlockState>> predicates;
    private final Map<Character, String> expectedNames;
    private final Map<Character, Block> canonicalBlocks;
    private final int controllerX;
    private final int controllerY;
    private final int controllerZ;
    private final int width;
    private final int height;
    private final int depth;

    public MultiblockPattern(
            String id,
            String[][] layers,
            char controllerChar,
            Map<Character, Block> canonicalBlocks,
            Map<Character, String> expectedNames
    ) {
        this.id = id;
        this.layers = layers;
        this.canonicalBlocks = Map.copyOf(canonicalBlocks);
        this.expectedNames = Map.copyOf(expectedNames);
        this.height = layers.length;
        this.depth = layers[0].length;
        this.width = layers[0][0].length();

        Map<Character, Predicate<BlockState>> preds = new java.util.HashMap<>();
        canonicalBlocks.forEach((ch, block) -> preds.put(ch, state -> state.is(block)));
        this.predicates = Map.copyOf(preds);

        int cx = -1, cy = -1, cz = -1;
        for (int y = 0; y < this.height; y++) {
            for (int z = 0; z < this.depth; z++) {
                String row = layers[y][z];
                int idx = row.indexOf(controllerChar);
                if (idx >= 0) {
                    cx = idx;
                    cy = y;
                    cz = z;
                }
            }
        }
        if (cx < 0) {
            throw new IllegalArgumentException("Multiblock pattern " + id + " missing controller char '" + controllerChar + "'");
        }
        this.controllerX = cx;
        this.controllerY = cy;
        this.controllerZ = cz;
    }

    public String id() {
        return this.id;
    }

    public int width() {
        return this.width;
    }

    public int depth() {
        return this.depth;
    }

    public int height() {
        return this.height;
    }

    public int controllerX() {
        return this.controllerX;
    }

    public int controllerY() {
        return this.controllerY;
    }

    public int controllerZ() {
        return this.controllerZ;
    }

    public BlockPos worldPosFor(BlockPos controllerPos, Direction facing, int lx, int ly, int lz) {
        Direction right = facing.getClockWise();
        Direction back = facing.getOpposite();
        int dx = lx - this.controllerX;
        int dy = ly - this.controllerY;
        int dz = lz - this.controllerZ;
        return controllerPos.relative(right, dx).relative(back, dz).above(dy);
    }

    public String dimensionsLabel() {
        return this.width + "×" + this.depth + "×" + this.height;
    }

    public record MemberCell(BlockPos pos, int lx, int ly, int lz) {
    }

    public record MatchResult(
            boolean valid,
            Direction facing,
            BlockPos missingPos,
            String expectedHint,
            List<MemberCell> members
    ) {
    }

    /**
     * Checks the structure assuming the controller faces {@code facing}.
     */
    public MatchResult check(Level level, BlockPos controllerPos, Direction facing) {
        List<MemberCell> members = new ArrayList<>();
        Direction right = facing.getClockWise();
        Direction back = facing.getOpposite();

        for (int y = 0; y < this.height; y++) {
            for (int z = 0; z < this.depth; z++) {
                String row = this.layers[y][z];
                for (int x = 0; x < this.width; x++) {
                    char ch = row.charAt(x);
                    if (ch == ' ') {
                        continue;
                    }
                    int dx = x - this.controllerX;
                    int dy = y - this.controllerY;
                    int dz = z - this.controllerZ;
                    BlockPos worldPos = controllerPos.relative(right, dx).relative(back, dz).above(dy);
                    Predicate<BlockState> pred = this.predicates.get(ch);
                    if (pred != null && !pred.test(level.getBlockState(worldPos))) {
                        return new MatchResult(false, facing, worldPos, this.expectedNames.getOrDefault(ch, "?"), List.of());
                    }
                    if (!worldPos.equals(controllerPos)) {
                        members.add(new MemberCell(worldPos, x, y, z));
                    }
                }
            }
        }
        return new MatchResult(true, facing, null, null, members);
    }

    /**
     * Places the complete real multiblock in the world (for debug/command testing).
     */
    public BlockPos place(ServerLevel level, BlockPos controllerPos, Direction facing) {
        Direction right = facing.getClockWise();
        Direction back = facing.getOpposite();
        for (int y = 0; y < this.height; y++) {
            for (int z = 0; z < this.depth; z++) {
                String row = this.layers[y][z];
                for (int x = 0; x < this.width; x++) {
                    char ch = row.charAt(x);
                    if (ch == ' ') {
                        continue;
                    }
                    Block block = this.canonicalBlocks.get(ch);
                    if (block == null) {
                        continue;
                    }
                    int dx = x - this.controllerX;
                    int dy = y - this.controllerY;
                    int dz = z - this.controllerZ;
                    BlockPos worldPos = controllerPos.relative(right, dx).relative(back, dz).above(dy);
                    BlockState state = block.defaultBlockState();
                    if (state.hasProperty(MultiblockControllerBlock.FACING)) {
                        state = state.setValue(MultiblockControllerBlock.FACING, facing);
                    }
                    level.setBlock(worldPos, state, Block.UPDATE_ALL);
                }
            }
        }
        return controllerPos;
    }
}
