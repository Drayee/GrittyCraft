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
 * region grid. A vein's geometry is generated from the region+mineral seed alone and clipped to
 * the current chunk when written, so neighboring chunks share seamless veins with zero
 * cascading chunk generation.
 *
 * <p>Vein structure: outer shell = ore (stone or deepslate depending on host), core = raw ore
 * block when the mineral has one, otherwise ore (gem / non-metallic minerals).
 */
public final class OreVeinDefinitions {
    public static final int REGION_CHUNKS = 4;

    public record VeinType(
            String id,
            String displayName,
            double chance,
            int minY,
            int maxY,
            String stoneOre,
            String deepslateOre,
            String rawBlock,
            int branches,
            int minLength,
            int maxLength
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
    }

    public record PlacedVein(VeinType type, int centerX, int centerY, int centerZ, long seed) {
    }

    private static VeinType modOre(String id, String displayName, double chance, int minY, int maxY,
                                   int branches, int minLength, int maxLength) {
        boolean hasRaw = !ProcessingCatalog.NO_RAW_ORE_IDS.contains(id);
        return new VeinType(
                id, displayName, chance, minY, maxY,
                GrittyCraft.MODID + ":" + id + "_ore",
                GrittyCraft.MODID + ":deepslate_" + id + "_ore",
                hasRaw ? GrittyCraft.MODID + ":raw_" + id + "_block" : null,
                branches, minLength, maxLength
        );
    }

    private static VeinType vanillaOre(String id, String displayName, double chance, int minY, int maxY,
                                       int branches, int minLength, int maxLength, boolean hasRaw) {
        return new VeinType(
                id, displayName, chance, minY, maxY,
                "minecraft:" + id + "_ore",
                "minecraft:deepslate_" + id + "_ore",
                hasRaw ? "minecraft:raw_" + id + "_block" : null,
                branches, minLength, maxLength
        );
    }

    public static final List<VeinType> VEINS = List.of(
            // --- Modded ores: normal (stone) and deepslate distribution mirrors vanilla ---
            modOre("hematite", "赤铁矿脉", 0.70, 8, 88, 4, 5, 11),
            modOre("limonite", "褐铁矿脉", 0.55, 16, 96, 3, 4, 9),
            modOre("magnetite", "磁铁矿脉", 0.60, -60, 20, 4, 5, 11),
            modOre("malachite", "孔雀石矿脉", 0.55, 24, 96, 3, 4, 9),
            modOre("chalcopyrite", "黄铜矿脉", 0.60, -32, 56, 4, 5, 10),
            modOre("chalcocite", "辉铜矿脉", 0.50, -24, 48, 3, 4, 9),
            modOre("cassiterite", "锡石矿脉", 0.48, -56, 32, 3, 4, 9),
            modOre("wolframite", "黑钨矿脉", 0.38, -60, -8, 3, 4, 8),
            modOre("galena", "方铅矿脉", 0.50, -48, 36, 3, 4, 9),
            modOre("sphalerite", "闪锌矿脉", 0.50, -48, 36, 3, 4, 9),
            modOre("argentite", "辉银矿脉", 0.35, -48, 16, 2, 4, 7),
            modOre("bauxite", "铝土矿脉", 0.55, 32, 108, 3, 4, 9),
            modOre("halite", "岩盐矿脉", 0.45, 32, 112, 3, 4, 9),
            modOre("calcite", "方解石矿脉", 0.45, 16, 96, 3, 4, 9),
            modOre("bituminous_coal", "烟煤矿脉", 0.70, 0, 112, 4, 5, 11),
            modOre("native_sulfur", "自然硫矿脉", 0.42, -16, 48, 3, 3, 8),
            modOre("pyrolusite", "软锰矿脉", 0.45, -48, 32, 3, 4, 9),
            modOre("pentlandite", "镍黄铁矿脉", 0.42, -60, -4, 3, 4, 9),
            modOre("chromite", "铬铁矿脉", 0.40, -60, -12, 3, 4, 8),
            modOre("ilmenite", "钛铁矿脉", 0.40, -60, -12, 3, 4, 8),
            // --- Vanilla ores: reduced probability, same willow-branch vein structure ---
            vanillaOre("gold", "金矿脉", 0.30, -64, 32, 3, 4, 9, true),
            vanillaOre("coal", "煤矿脉", 0.35, 0, 112, 3, 4, 9, false),
            vanillaOre("diamond", "钻石矿脉", 0.18, -64, -32, 2, 3, 7, false),
            vanillaOre("lapis", "青金石矿脉", 0.22, -32, 24, 2, 3, 7, false),
            vanillaOre("redstone", "红石矿脉", 0.30, -64, 16, 3, 4, 8, false)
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
