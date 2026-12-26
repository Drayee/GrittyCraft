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

    /** 3x3x3 Brick Kiln (smelting kiln, NO iron required, controller: coke_oven_controller). */
    public static final MultiblockPattern BRICK_KILN = register(new MultiblockPattern(
            "brick_kiln",
            new String[][]{
                    { // y = 0 (base)
                            "KKK",
                            "KKK",
                            "KKK"
                    },
                    { // y = 1 (mid, front is z = 0)
                            "KCK",
                            "KFK",
                            "KKK"
                    },
                    { // y = 2 (top)
                            "KKK",
                            "K K",
                            "KKK"
                    }
            },
            'C',
            Map.of(
                    'C', StationCatalog.COKE_OVEN_CONTROLLER.get(),
                    'K', MultiblockCatalog.KILN_BRICK.get(),
                    'F', MultiblockCatalog.FIRE_EMBER.get()
            ),
            Map.of(
                    'C', "窑炉控制器",
                    'K', "窑砖块",
                    'F', "余烬火床"
            )
    ));

    /** 3x3x3 Coke Oven (coke-only oven using coke_oven_brick_block, NO iron required). */
    public static final MultiblockPattern COKE_OVEN = register(new MultiblockPattern(
            "coke_oven",
            new String[][]{
                    {
                            "BBB",
                            "BBB",
                            "BBB"
                    },
                    {
                            "BCB",
                            "BFB",
                            "BBB"
                    },
                    {
                            "BBB",
                            "B B",
                            "BBB"
                    }
            },
            'C',
            Map.of(
                    'C', StationCatalog.COKE_OVEN_CONTROLLER.get(),
                    'B', MultiblockCatalog.COKE_OVEN_BRICK_BLOCK.get(),
                    'F', MultiblockCatalog.FIRE_EMBER.get()
            ),
            Map.of(
                    'C', "焦炉控制器",
                    'B', "焦炉砖块",
                    'F', "余烬火床"
            )
    ));

    /** 3x3x4 Blast Furnace (controller: blast_furnace_controller; front/west/east tap ports, south tuyere). */
    public static final MultiblockPattern BLAST_FURNACE = register(new MultiblockPattern(
            "blast_furnace",
            new String[][]{
                    { // y = 0 (hearth base: front/west/east tap ports, south tuyere, ember bed)
                            "RTR",
                            "TFT",
                            "RHR"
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

    /** 5x5x6 Advanced Electric Blast Furnace (controller: advanced_blast_furnace_controller). */
    public static final MultiblockPattern ADV_BLAST_FURNACE = register(new MultiblockPattern(
            "adv_blast_furnace",
            new String[][]{
                    { // y = 0 (5x5 hearth: 4-way tap port sockets N/W/E/S, ember bed center)
                            "SSTSS",
                            "SAAAS",
                            "TAFAT",
                            "SAAAS",
                            "SSTSS"
                    },
                    { // y = 1 (5x5 control & I/O layer: controller front, I/O hatches sides, HV power port back)
                            "SSCSS",
                            "S   S",
                            "I   O",
                            "S   S",
                            "SSPSS"
                    },
                    { // y = 2 (lower refractory shaft with stainless corner pillars)
                            "SAAAS",
                            "A   A",
                            "A   A",
                            "A   A",
                            "SAAAS"
                    },
                    { // y = 3 (mid refractory shaft)
                            "SAAAS",
                            "A   A",
                            "A   A",
                            "A   A",
                            "SAAAS"
                    },
                    { // y = 4 (upper refractory shaft)
                            "SAAAS",
                            "A   A",
                            "A   A",
                            "A   A",
                            "SAAAS"
                    },
                    { // y = 5 (electrode crown: 3 graphite electrode mounts + center vent)
                            "SSESS",
                            "S   S",
                            "E   E",
                            "S   S",
                            "SSASS"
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

    /** 3x3x3 Obsidian-Basalt High-Temp Furnace (uses blast_furnace_controller if formed). */
    public static final MultiblockPattern OBSIDIAN_BASALT_FURNACE = register(new MultiblockPattern(
            "obsidian_basalt_furnace",
            new String[][]{
                    { // y = 0 (obsidian base with front/west/east tap ports)
                            "OTO",
                            "TFT",
                            "OOO"
                    },
                    { // y = 1 (obsidian walls + controller front)
                            "OCO",
                            "O O",
                            "OOO"
                    },
                    { // y = 2 (basalt crown with center vent)
                            "BBB",
                            "B B",
                            "BBB"
                    }
            },
            'C',
            Map.of(
                    'C', StationCatalog.BLAST_FURNACE_CONTROLLER.get(),
                    'O', MultiblockCatalog.OBSIDIAN_WALL.get(),
                    'B', MultiblockCatalog.BASALT_CROWN.get(),
                    'T', MultiblockCatalog.TAP_HOLE.get(),
                    'F', MultiblockCatalog.FIRE_EMBER.get()
            ),
            Map.of(
                    'C', "高炉控制器",
                    'O', "黑曜石耐火墙",
                    'B', "玄武岩炉顶",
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
        java.util.List<MultiblockPattern> patterns = patternsForController(block);
        return patterns.isEmpty() ? null : patterns.get(0);
    }

    public static java.util.List<MultiblockPattern> patternsForController(Block block) {
        if (block == StationCatalog.COKE_OVEN_CONTROLLER.get()) {
            return java.util.List.of(COKE_OVEN, BRICK_KILN);
        }
        if (block == StationCatalog.BLAST_FURNACE_CONTROLLER.get()) {
            return java.util.List.of(BLAST_FURNACE, OBSIDIAN_BASALT_FURNACE);
        }
        if (block == MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get()) {
            return java.util.List.of(ADV_BLAST_FURNACE);
        }
        return java.util.List.of();
    }
}
