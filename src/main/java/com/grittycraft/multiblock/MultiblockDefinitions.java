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
                    { // y = 0 (hearth base)
                            "RTR",
                            "RFR",
                            "RHR"
                    },
                    { // y = 1 (controller + hatches)
                            "ICO",
                            "RFR",
                            "RRR"
                    },
                    { // y = 2 (stack)
                            "RRR",
                            "R R",
                            "RRR"
                    },
                    { // y = 3 (crown vent)
                            "SRS",
                            "RGR",
                            "SRS"
                    }
            },
            'C',
            Map.of(
                    'C', StationCatalog.BLAST_FURNACE_CONTROLLER.get(),
                    'R', MultiblockCatalog.REFRACTORY_BRICK.get(),
                    'T', MultiblockCatalog.TAP_HOLE.get(),
                    'H', MultiblockCatalog.TUYERE_PORT.get(),
                    'I', MultiblockCatalog.ITEM_INPUT_HATCH.get(),
                    'O', MultiblockCatalog.ITEM_OUTPUT_HATCH.get(),
                    'S', MultiblockCatalog.IRON_STRAP.get(),
                    'F', MultiblockCatalog.FIRE_EMBER.get(),
                    'G', MultiblockCatalog.IRON_GRATE.get()
            ),
            Map.of(
                    'C', "高温高炉控制器",
                    'R', "耐火砖块",
                    'T', "出铁口",
                    'H', "风口",
                    'I', "物品输入仓",
                    'O', "物品输出仓",
                    'S', "铁箍加固块",
                    'F', "余烬火床",
                    'G', "铁格栅"
            )
    ));

    /** 3x3x5 Advanced Electric Blast Furnace (controller: advanced_blast_furnace_controller). */
    public static final MultiblockPattern ADV_BLAST_FURNACE = register(new MultiblockPattern(
            "adv_blast_furnace",
            new String[][]{
                    { // y = 0 (stainless base)
                            "STS",
                            "AFA",
                            "SPS"
                    },
                    { // y = 1 (controller + hatches + HV port)
                            "ICO",
                            "PFP",
                            "ASA"
                    },
                    { // y = 2 (lower refractory core)
                            "AAA",
                            "A A",
                            "AAA"
                    },
                    { // y = 3 (upper frame + copper piping)
                            "DBD",
                            "D D",
                            "DBD"
                    },
                    { // y = 4 (electrode crown)
                            "SES",
                            "EGE",
                            "SES"
                    }
            },
            'C',
            Map.ofEntries(
                    Map.entry('C', MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get()),
                    Map.entry('S', MultiblockCatalog.STAINLESS_CASING.get()),
                    Map.entry('A', MultiblockCatalog.ADVANCED_REFRACTORY_LINING.get()),
                    Map.entry('D', MultiblockCatalog.DARK_FRAME.get()),
                    Map.entry('B', MultiblockCatalog.COPPER_PIPE.get()),
                    Map.entry('E', MultiblockCatalog.GRAPHITE_ELECTRODE_MOUNT.get()),
                    Map.entry('P', MultiblockCatalog.HV_POWER_PORT.get()),
                    Map.entry('I', MultiblockCatalog.ITEM_INPUT_HATCH.get()),
                    Map.entry('O', MultiblockCatalog.ITEM_OUTPUT_HATCH.get()),
                    Map.entry('T', MultiblockCatalog.TAP_HOLE.get()),
                    Map.entry('F', MultiblockCatalog.FIRE_EMBER.get()),
                    Map.entry('G', MultiblockCatalog.IRON_GRATE.get())
            ),
            Map.ofEntries(
                    Map.entry('C', "高级高炉控制器"),
                    Map.entry('S', "不锈钢外壳"),
                    Map.entry('A', "高级耐火内衬"),
                    Map.entry('D', "深色框架"),
                    Map.entry('B', "铜管"),
                    Map.entry('E', "石墨电极座"),
                    Map.entry('P', "高压电力接口"),
                    Map.entry('I', "物品输入仓"),
                    Map.entry('O', "物品输出仓"),
                    Map.entry('T', "出铁口"),
                    Map.entry('F', "余烬火床"),
                    Map.entry('G', "铁格栅")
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
