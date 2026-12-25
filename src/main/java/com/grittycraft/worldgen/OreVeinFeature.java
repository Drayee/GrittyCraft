package com.grittycraft.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;

import java.util.ArrayList;
import java.util.Random;

/**
 * Places willow-branch ("柳条状") ore veins: uneven-length, branching 3D twigs whose outer
 * shell is ore and whose core is the corresponding raw ore block (or ore for gem-like minerals
 * with no raw block). Stone/deepslate variants are chosen from the host block, mirroring vanilla
 * ore distribution. Writes strictly inside the current chunk's 16x16 footprint.
 */
public class OreVeinFeature extends Feature<NoneFeatureConfiguration> {
    private static final TagKey<Block> ORE_BLOCKS = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("grittycraft", "ore_blocks"));

    private static final int[][] SHELL_OFFSETS = {
            {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1},
            {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
            {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}
    };

    public OreVeinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        int chunkMinX = chunkX << 4;
        int chunkMaxX = chunkMinX + 15;
        int chunkMinZ = chunkZ << 4;
        int chunkMaxZ = chunkMinZ + 15;

        long worldSeed = level.getSeed();
        int baseRegionX = OreVeinDefinitions.toRegionCoord(chunkX);
        int baseRegionZ = OreVeinDefinitions.toRegionCoord(chunkZ);
        boolean placedAny = false;

        // Check this region and adjacent regions in case a branch extends across the border.
        for (int drx = -1; drx <= 1; drx++) {
            for (int drz = -1; drz <= 1; drz++) {
                int rx = baseRegionX + drx;
                int rz = baseRegionZ + drz;
                for (OreVeinDefinitions.VeinType type : OreVeinDefinitions.VEINS) {
                    OreVeinDefinitions.PlacedVein vein = OreVeinDefinitions.getVein(worldSeed, rx, rz, type);
                    if (vein == null) {
                        continue;
                    }
                    if (placeWillowSlice(level, vein, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ)) {
                        placedAny = true;
                    }
                }
            }
        }
        return placedAny;
    }

    private boolean placeWillowSlice(WorldGenLevel level, OreVeinDefinitions.PlacedVein vein,
                                     int chunkMinX, int chunkMaxX, int chunkMinZ, int chunkMaxZ) {
        OreVeinDefinitions.VeinType type = vein.type();
        Random rng = new Random(vein.seed());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;

        for (int b = 0; b < type.branches(); b++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double slope = (rng.nextDouble() - 0.5) * 0.55;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            double dy = slope;
            int length = type.minLength() + rng.nextInt(Math.max(1, type.maxLength() - type.minLength() + 1));
            placed |= growBranch(level, vein, rng, pos,
                    vein.centerX(), vein.centerY(), vein.centerZ(),
                    dx, dy, dz, length, 0, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ);
        }
        return placed;
    }

    private boolean growBranch(WorldGenLevel level, OreVeinDefinitions.PlacedVein vein, Random rng,
                               BlockPos.MutableBlockPos pos, double x, double y, double z,
                               double dx, double dy, double dz, int length, int depth,
                               int chunkMinX, int chunkMaxX, int chunkMinZ, int chunkMaxZ) {
        OreVeinDefinitions.VeinType type = vein.type();
        boolean placed = false;
        int minY = level.getMinBuildHeight() + 1;
        int maxY = level.getMaxBuildHeight() - 2;

        java.util.List<int[]> steps = new ArrayList<>();
        for (int step = 0; step < length; step++) {
            steps.add(new int[]{(int) Math.round(x), (int) Math.round(y), (int) Math.round(z)});
            // Slight random drift so branches are crooked like willow twigs.
            x += dx + (rng.nextDouble() - 0.5) * 0.35;
            y += dy + (rng.nextDouble() - 0.5) * 0.25;
            z += dz + (rng.nextDouble() - 0.5) * 0.35;
        }

        // Pass 1: cores (raw ore blocks) so shells never bury them.
        for (int[] stepPos : steps) {
            int bx = stepPos[0], by = stepPos[1], bz = stepPos[2];
            if (by < minY || by > maxY || !inChunk(bx, bz, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ)) {
                continue;
            }
            pos.set(bx, by, bz);
            BlockState existing = level.getBlockState(pos);
            if (!canOverwrite(existing)) {
                continue;
            }
            Block core = type.rawBlockBlock();
            if (core == null) {
                core = oreForHost(existing, type);
            }
            if (core != null && core != Blocks.AIR) {
                level.setBlock(pos, core.defaultBlockState(), Block.UPDATE_CLIENTS);
                placed = true;
            }
        }

        // Pass 2: ore shells around the cores + occasional side branches.
        for (int step = 0; step < steps.size(); step++) {
            int bx = steps.get(step)[0], by = steps.get(step)[1], bz = steps.get(step)[2];
            if (by < minY || by > maxY) {
                continue;
            }
            int shellCount = 4 + rng.nextInt(5);
            for (int i = 0; i < shellCount; i++) {
                int[] off = SHELL_OFFSETS[rng.nextInt(SHELL_OFFSETS.length)];
                int sx = bx + off[0];
                int sy = by + off[1];
                int sz = bz + off[2];
                if (sy < minY || sy > maxY || !inChunk(sx, sz, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ)) {
                    continue;
                }
                pos.set(sx, sy, sz);
                BlockState existing = level.getBlockState(pos);
                if (!canOverwrite(existing)) {
                    continue;
                }
                Block ore = oreForHost(existing, type);
                if (ore != null && ore != Blocks.AIR) {
                    level.setBlock(pos, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
                    placed = true;
                }
            }

            if (depth == 0 && step > 1 && rng.nextDouble() < 0.20) {
                double angle = Math.atan2(dz, dx) + (rng.nextDouble() < 0.5 ? -1 : 1)
                        * (0.55 + rng.nextDouble() * 0.75);
                double branchSlope = (rng.nextDouble() - 0.5) * 0.7;
                int branchLen = 2 + rng.nextInt(Math.max(2, length - step));
                placed |= growBranch(level, vein, rng, pos, x, y, z,
                        Math.cos(angle), branchSlope, Math.sin(angle), branchLen, depth + 1,
                        chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ);
            }
        }
        return placed;
    }

    private static boolean inChunk(int x, int z, int minX, int maxX, int minZ, int maxZ) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    private static boolean canOverwrite(BlockState state) {
        return (state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE))
                && !state.is(ORE_BLOCKS);
    }

    private static Block oreForHost(BlockState host, OreVeinDefinitions.VeinType type) {
        if (host.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            return type.deepslateOreBlock();
        }
        return type.stoneOreBlock();
    }
}
