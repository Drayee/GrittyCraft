package com.grittycraft.worldgen;

import com.grittycraft.GrittyCraft;
import com.grittycraft.processing.ProcessingCatalog;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Defines one willow-branch vein per mineral (20 modded ores + 5 reduced vanilla ores).
 *
 * <p>Every vein sits on a deterministic {@value #REGION_CHUNKS}x{@value #REGION_CHUNKS} chunk
 * region grid. Vein geometry is generated from the region+mineral seed alone and clipped to
 * the current chunk when written, so neighboring chunks share seamless veins with zero
 * cascading chunk generation.
 *
 * <p>Vein sizes vary by mineral from about 60 to 3025 blocks; rare giant veins (up to
 * {@value #GIANT_MAX_BLOCKS} blocks, up to {@value #GIANT_MAX_BRANCHES} branches) occur when
 * the giant roll succeeds. Outer shell = ore (stone or deepslate depending on host), core =
 * raw ore block when the mineral has one, otherwise ore (gem / non-metallic minerals).
 */
public final class OreVeinDefinitions {
    public static final int REGION_CHUNKS = 4;
    public static final int GIANT_MAX_BLOCKS = 5000;
    public static final int GIANT_MAX_BRANCHES = 50;
    public static final int GIANT_MIN_BLOCKS = 3025;

    public record VeinType(
            String id,
            String displayName,
            double chance,
            int minY,
            int maxY,
            String stoneOre,
            String deepslateOre,
            String rawBlock,
            int minBlocks,
            int maxBlocks,
            int maxBranches,
            double giantChance
    ) {
        public Block stoneOreBlock() {
            return resolve(stoneOre);
        }

        public Block deepslateOreBlock() {
            return resolve(deepslateOre);
        }

        public Block rawBlockBlock() {
            return rawBlock == null ? null : resolve(rawBlock);
        }

        private static Block resolve(String id) {
            return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(Blocks.AIR);
        }

        /** Typical vein volume used for display / auditing. */
        public int typicalBlocks() {
            return (minBlocks + maxBlocks) / 2;
        }
    }

    public record PlacedVein(VeinType type, int centerX, int centerY, int centerZ, long seed) {
    }

    private static VeinType modOre(String id, String displayName, double chance, int minY, int maxY,
                                   int minBlocks, int maxBlocks, int maxBranches, double giantChance) {
        boolean hasRaw = !ProcessingCatalog.NO_RAW_ORE_IDS.contains(id);
        return new VeinType(
                id, displayName, chance, minY, maxY,
                GrittyCraft.MODID + ":" + id + "_ore",
                GrittyCraft.MODID + ":deepslate_" + id + "_ore",
                hasRaw ? GrittyCraft.MODID + ":raw_" + id + "_block" : null,
                minBlocks, maxBlocks, maxBranches, giantChance
        );
    }

    private static VeinType vanillaOre(String id, String displayName, double chance, int minY, int maxY,
                                       int minBlocks, int maxBlocks, int maxBranches, double giantChance,
                                       boolean hasRaw) {
        return new VeinType(
                id, displayName, chance, minY, maxY,
                "minecraft:" + id + "_ore",
                "minecraft:deepslate_" + id + "_ore",
                hasRaw ? "minecraft:raw_" + id + "_block" : null,
                minBlocks, maxBlocks, maxBranches, giantChance
        );
    }

    public static final List<VeinType> VEINS = List.of(
            // --- Modded ores: lower spawn chance, much larger veins (60..3025 typical, rare 5000) ---
            modOre("hematite", "赤铁矿脉", 0.22, 8, 88, 260, 1600, 24, 0.10),
            modOre("limonite", "褐铁矿脉", 0.16, 16, 96, 140, 700, 16, 0.06),
            modOre("magnetite", "磁铁矿脉", 0.20, -60, 20, 260, 1600, 24, 0.10),
            modOre("malachite", "孔雀石矿脉", 0.16, 24, 96, 120, 600, 16, 0.06),
            modOre("chalcopyrite", "黄铜矿脉", 0.20, -32, 56, 120, 900, 50, 0.12),
            modOre("chalcocite", "辉铜矿脉", 0.15, -24, 48, 120, 600, 16, 0.06),
            modOre("cassiterite", "锡石矿脉", 0.14, -56, 32, 100, 500, 14, 0.05),
            modOre("wolframite", "黑钨矿脉", 0.10, -60, -8, 60, 300, 10, 0.04),
            modOre("galena", "方铅矿脉", 0.15, -48, 36, 140, 700, 16, 0.06),
            modOre("sphalerite", "闪锌矿脉", 0.15, -48, 36, 140, 700, 16, 0.06),
            modOre("argentite", "辉银矿脉", 0.10, -48, 16, 60, 280, 10, 0.04),
            modOre("bauxite", "铝土矿脉", 0.16, 32, 108, 140, 700, 16, 0.06),
            modOre("halite", "岩盐矿脉", 0.14, 32, 112, 100, 520, 14, 0.05),
            modOre("calcite", "方解石矿脉", 0.14, 16, 96, 80, 420, 12, 0.05),
            modOre("bituminous_coal", "烟煤矿脉", 0.22, 0, 112, 300, 2200, 30, 0.10),
            modOre("native_sulfur", "自然硫矿脉", 0.12, -16, 48, 80, 360, 12, 0.04),
            modOre("pyrolusite", "软锰矿脉", 0.14, -48, 32, 120, 560, 14, 0.05),
            modOre("pentlandite", "镍黄铁矿脉", 0.13, -60, -4, 120, 560, 14, 0.05),
            modOre("chromite", "铬铁矿脉", 0.12, -60, -12, 80, 400, 12, 0.04),
            modOre("ilmenite", "钛铁矿脉", 0.12, -60, -12, 100, 480, 14, 0.05),
            // --- Vanilla ores: reduced probability, large willow-branch veins ---
            vanillaOre("gold", "金矿脉", 0.10, -64, 32, 100, 480, 14, 0.05, true),
            vanillaOre("coal", "煤矿脉", 0.14, 0, 112, 240, 1600, 24, 0.09, false),
            vanillaOre("diamond", "钻石矿脉", 0.06, -64, -32, 60, 240, 8, 0.03, false),
            vanillaOre("lapis", "青金石矿脉", 0.08, -32, 24, 80, 360, 10, 0.04, false),
            vanillaOre("redstone", "红石矿脉", 0.11, -64, 16, 140, 700, 16, 0.06, false)
    );

    private OreVeinDefinitions() {
    }

    /** Deterministic seed for one mineral vein in one region. */
    public static long veinSeed(long worldSeed, int regionX, int regionZ, String id) {
        return worldSeed
                ^ (regionX * 341873128712L)
                ^ (regionZ * 132897987541L)
                ^ (id.hashCode() * 0x9E3779B97F4A7C15L)
                ^ 0x5EED_6C7F_1234_5678L;
    }

    /** Computes the deterministic willow vein for a given mineral in a region, or {@code null}. */
    public static PlacedVein getVein(long worldSeed, int regionX, int regionZ, VeinType type) {
        Random rng = new Random(veinSeed(worldSeed, regionX, regionZ, type.id()));
        if (rng.nextDouble() > type.chance()) {
            return null;
        }
        int spanBlocks = REGION_CHUNKS * 16;
        int margin = 10;
        int centerX = regionX * spanBlocks + margin + rng.nextInt(spanBlocks - margin * 2);
        int centerZ = regionZ * spanBlocks + margin + rng.nextInt(spanBlocks - margin * 2);
        int yRange = Math.max(1, type.maxY() - type.minY() + 1);
        int centerY = type.minY() + rng.nextInt(yRange);
        return new PlacedVein(type, centerX, centerY, centerZ, rng.nextLong());
    }

    /** All veins that may reach the given region (used by {@code /grittyvein}). */
    public static List<PlacedVein> getVeinsForRegion(long worldSeed, int regionX, int regionZ) {
        List<PlacedVein> out = new ArrayList<>();
        for (VeinType type : VEINS) {
            PlacedVein vein = getVein(worldSeed, regionX, regionZ, type);
            if (vein != null) {
                out.add(vein);
            }
        }
        return out;
    }

    public static int toRegionCoord(int chunkCoord) {
        return Math.floorDiv(chunkCoord, REGION_CHUNKS);
    }
}
