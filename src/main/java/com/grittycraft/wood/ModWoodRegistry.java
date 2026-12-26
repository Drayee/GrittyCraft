package com.grittycraft.wood;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dynamically discovers wooden tree species from any installed external mod
 * (matching {@code <ns>:<wood>_log} or {@code <ns>:<wood>_stem} paired with {@code <ns>:<wood>_planks})
 * and extracts a theme color from the planks' {@link net.minecraft.world.level.material.MapColor}.
 */
public final class ModWoodRegistry {
    public record ModWoodEntry(
            ResourceLocation id,
            String woodName,
            Block log,
            Block planks,
            int color
    ) {
        public String strippedId() {
            return this.id.getNamespace() + ":" + this.woodName;
        }
    }

    private static final int DEFAULT_WOOD_COLOR = 0xFF9C7A4C;
    private static boolean scanned;
    private static final Map<ResourceLocation, ModWoodEntry> BY_ID = new LinkedHashMap<>();
    private static final Map<Block, ModWoodEntry> BY_LOG = new LinkedHashMap<>();
    private static final Map<Block, ModWoodEntry> BY_PLANKS = new LinkedHashMap<>();

    private ModWoodRegistry() {
    }

    public static void scan() {
        scanned = true;
        BY_ID.clear();
        BY_LOG.clear();
        BY_PLANKS.clear();

        for (ResourceLocation blockId : BuiltInRegistries.BLOCK.keySet()) {
            String ns = blockId.getNamespace();
            if ("minecraft".equals(ns) || GrittyCraft.MODID.equals(ns)) {
                continue;
            }
            String path = blockId.getPath();
            String woodName = null;
            if (path.endsWith("_log") && !path.startsWith("stripped_")) {
                woodName = path.substring(0, path.length() - "_log".length());
            } else if (path.endsWith("_stem") && !path.startsWith("stripped_")) {
                woodName = path.substring(0, path.length() - "_stem".length());
            }
            if (woodName == null || woodName.isEmpty()) {
                continue;
            }
            Block log = BuiltInRegistries.BLOCK.get(blockId);
            Block planks = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ns, woodName + "_planks"));
            if (log == Blocks.AIR || planks == Blocks.AIR) {
                continue;
            }
            ResourceLocation woodId = ResourceLocation.fromNamespaceAndPath(ns, woodName);
            int mapCol = planks.defaultMapColor().col;
            if (mapCol == 0) {
                mapCol = log.defaultMapColor().col;
            }
            int color = mapCol != 0 ? (0xFF000000 | mapCol) : DEFAULT_WOOD_COLOR;
            ModWoodEntry entry = new ModWoodEntry(woodId, woodName, log, planks, color);
            BY_ID.put(woodId, entry);
            BY_LOG.put(log, entry);
            BY_PLANKS.put(planks, entry);

            // Also map stripped/wood/hyphae variants to the same wood entry
            for (String variant : new String[]{
                    "stripped_" + woodName + "_log",
                    woodName + "_wood",
                    "stripped_" + woodName + "_wood",
                    "stripped_" + woodName + "_stem",
                    woodName + "_hyphae",
                    "stripped_" + woodName + "_hyphae"
            }) {
                Block alt = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ns, variant));
                if (alt != Blocks.AIR) {
                    BY_LOG.put(alt, entry);
                }
            }
        }

        if (!BY_ID.isEmpty()) {
            GrittyCraft.LOGGER.info("Discovered {} external-mod wood species: {}", BY_ID.size(),
                    BY_ID.keySet().stream().limit(12).map(ResourceLocation::toString).toList());
        }
    }

    private static void ensureScanned() {
        if (!scanned) {
            scan();
        }
    }

    public static Collection<ModWoodEntry> all() {
        ensureScanned();
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static ModWoodEntry get(ResourceLocation id) {
        ensureScanned();
        return id != null ? BY_ID.get(id) : null;
    }

    public static ModWoodEntry forLog(BlockState state) {
        ensureScanned();
        return state != null ? BY_LOG.get(state.getBlock()) : null;
    }

    public static ModWoodEntry forPlanks(Block block) {
        ensureScanned();
        return block != null ? BY_PLANKS.get(block) : null;
    }

    public static int colorFor(ResourceLocation id) {
        ensureScanned();
        ModWoodEntry entry = get(id);
        return entry != null ? entry.color() : DEFAULT_WOOD_COLOR;
    }
}
