package com.grittycraft.multiblock;

import com.grittycraft.station.StationCatalog;
import net.minecraft.world.level.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Canonical 3D definitions for all GrittyCraft real multiblock structures (A1 architecture).
 * Each controller maps 1-to-1 to a real 3x3x3 / 3x3x4 / 3x3x5 structure.
 */
public final class MultiblockDefinitions {
    private static final Map<String, MultiblockPattern> BY_ID = new LinkedHashMap<>();

    /** 3x3x3 Brick Kiln / Coke Oven (controller: coke_oven_controller). */
    public static final MultiblockPattern BRICK_KILN = register(new MultiblockPattern(
            "brick_kiln",
            new String[][]{
                    { // y = 0 (base)
                            "SKS",
                            "KKK",
                            "SKS"
                    },
                    { // y = 1 (mid, front is z = 0)
                            "KCK",
                            "KFK",
                            "KKK"
                    },
                    { // y = 2 (top)
                            "SKS",
                            "KGK",
                            "SKS"
                    }
            },
            'C',
            Map.of(
                    'C', StationCatalog.COKE_OVEN_CONTROLLER.get(),
                    'K', MultiblockCatalog.KILN_BRICK.get(),
                    'S', MultiblockCatalog.IRON_STRAP.get(),
                    'F', MultiblockCatalog.FIRE_EMBER.get(),
                    'G', MultiblockCatalog.IRON_GRATE.get()
            ),
            Map.of(
                    'C', "焦炉控制器",
                    'K', "窑砖块",
                    'S', "铁箍加固块",
                    'F', "余烬火床",
                    'G', "铁格栅"
            )
    ));

    /** 3x3x4 Blast Furnace (controller: blast_furnace_controller). */
    public static final MultiblockPattern BLAST_FURNACE = register(new MultiblockPattern(
            "blast_furnace",
            new String[][]{
                    { // y = 0 (hearth base: front tap hole, side tuyeres, ember bed)
                            "RTR",
                            "HFH",
                            "RRR"
                    },
                    { // y = 1 (layer 2: controller at front center, hollow core)
                            "RCR",
                            "R R",
                            "RRR"
                    },
                    { // y = 2 (stack: hollow core)
                            "RRR",
                            "R R",
                            "RRR"
                    },
                    { // y = 3 (crown: hollow center 1-block vent hole)
                            "RRR",
                            "R R",
                            "RRR"
                    }
            },
            'C',
            Map.of(
                    'C', StationCatalog.BLAST_FURNACE_CONTROLLER.get(),
                    'R', MultiblockCatalog.REFRACTORY_BRICK.get(),
                    'T', MultiblockCatalog.TAP_HOLE.get(),
                    'H', MultiblockCatalog.TUYERE_PORT.get(),
                    'F', MultiblockCatalog.FIRE_EMBER.get()
            ),
            Map.of(
                    'C', "高炉控制器",
                    'R', "高岭土耐火砖",
                    'T', "出铁/出渣口",
                    'H', "鼓风口",
                    'F', "余烬火床"
            )
    ));

    /** 3x3x5 Advanced Electric Blast Furnace (controller: advanced_blast_furnace_controller). */
    public static final MultiblockPattern ADV_BLAST_FURNACE = register(new MultiblockPattern(
            "adv_blast_furnace",
            new String[][]{
                    { // y = 0 (stainless pillars, front tap hole, back HV power port)
                            "STS",
                            "AFA",
                            "SPS"
                    },
                    { // y = 1 (layer 2: controller front, I/O hatches on sides, HV power port back)
                            "SCS",
                            "I O",
                            "APA"
                    },
                    { // y = 2 (lower refractory core with stainless corner pillars)
                            "SAS",
                            "A A",
                            "SAS"
                    },
                    { // y = 3 (upper refractory core with stainless corner pillars)
                            "SAS",
                            "A A",
                            "SAS"
                    },
                    { // y = 4 (electrode crown: 3 graphite electrode mounts + center vent)
                            "SES",
                            "E E",
                            "SAS"
                    }
            },
            'C',
            Map.of(
                    'C', MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get(),
                    'S', MultiblockCatalog.STAINLESS_CASING.get(),
                    'A', MultiblockCatalog.ADVANCED_REFRACTORY_LINING.get(),
                    'E', MultiblockCatalog.GRAPHITE_ELECTRODE_MOUNT.get(),
                    'P', MultiblockCatalog.HV_POWER_PORT.get(),
                    'I', MultiblockCatalog.ITEM_INPUT_HATCH.get(),
                    'O', MultiblockCatalog.ITEM_OUTPUT_HATCH.get(),
                    'T', MultiblockCatalog.TAP_HOLE.get(),
                    'F', MultiblockCatalog.FIRE_EMBER.get()
            ),
            Map.of(
                    'C', "高级高炉控制器",
                    'S', "不锈钢工业外壳",
                    'A', "高级耐火内衬砖",
                    'E', "石墨电极座",
                    'P', "高压电力接口",
                    'I', "物料输入仓",
                    'O', "物料输出仓",
                    'T', "出铁/出渣口",
                    'F', "余烬火床"
            )
    ));

    private MultiblockDefinitions() {
    }

    private static MultiblockPattern register(MultiblockPattern pattern) {
        BY_ID.put(pattern.id(), pattern);
        return pattern;
    }

    public static MultiblockPattern get(String id) {
        return BY_ID.get(id);
    }

    public static Map<String, MultiblockPattern> all() {
        return BY_ID;
    }

    public static MultiblockPattern forController(Block block) {
        if (block == StationCatalog.COKE_OVEN_CONTROLLER.get()) {
            return BRICK_KILN;
        }
        if (block == StationCatalog.BLAST_FURNACE_CONTROLLER.get()) {
            return BLAST_FURNACE;
        }
        if (block == MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get()) {
            return ADV_BLAST_FURNACE;
        }
        return null;
    }
}
