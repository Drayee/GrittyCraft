package com.grittycraft.station;

import com.grittycraft.GrittyCraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Pixel-exact layout &amp; smelting specs for all single-block furnaces
 * (6 stone/brick furnaces + 12 metal/alloy furnaces).
 * Coordinates match {@code assets/grittycraft/textures/gui/simple_furnace_*.png}.
 */
public enum SimpleFurnaceType {
    MUD_BRICK(
            "mud_brick_furnace",
            "泥砖炉",
            tex("simple_furnace_mud_brick.png"),
            1,
            new int[][]{{57, 25}},
            47, 61, 69, 61,
            59, 44,
            240, 0xFF40342A
    ),
    SANDSTONE_BRICK(
            "sandstone_brick_furnace",
            "砂岩砖炉",
            tex("simple_furnace_sandstone_brick.png"),
            1,
            new int[][]{{57, 25}},
            47, 61, 69, 61,
            59, 44,
            200, 0xFF4A3E28
    ),
    STONE_BRICK(
            "stone_brick_furnace",
            "石砖炉",
            tex("simple_furnace_stone_brick.png"),
            2,
            new int[][]{{47, 25}, {67, 25}},
            47, 61, 69, 61,
            59, 44,
            180, 0xFF3E3E3E
    ),
    BRICK(
            "brick_furnace",
            "红砖炉",
            tex("simple_furnace_brick.png"),
            2,
            new int[][]{{47, 25}, {67, 25}},
            47, 61, 69, 61,
            59, 44,
            160, 0xFF4A2A24
    ),
    OBSIDIAN(
            "obsidian_furnace",
            "黑曜石炉",
            tex("simple_furnace_obsidian.png"),
            3,
            new int[][]{{37, 25}, {57, 25}, {77, 25}},
            47, 61, 69, 61,
            59, 44,
            120, 0xFFE0D8F0
    ),
    BASALT(
            "basalt_furnace",
            "玄武岩炉",
            tex("simple_furnace_basalt.png"),
            3,
            new int[][]{{37, 25}, {57, 25}, {77, 25}},
            47, 61, 69, 61,
            59, 44,
            130, 0xFFE8E8E8
    ),
    TIN(
            "tin_furnace",
            "锡炉",
            tex("simple_furnace_tin.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            120, 0xFF2B3238
    ),
    LEAD(
            "lead_furnace",
            "铅炉",
            tex("simple_furnace_lead.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            115, 0xFFE8EEF5
    ),
    COPPER(
            "copper_furnace",
            "铜炉",
            tex("simple_furnace_copper.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            110, 0xFF3E2A20
    ),
    BRASS(
            "brass_furnace",
            "黄铜炉",
            tex("simple_furnace_brass.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            105, 0xFF3A2C10
    ),
    BRONZE(
            "bronze_furnace",
            "青铜炉",
            tex("simple_furnace_bronze.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            100, 0xFF3E2A20
    ),
    ALUMINUM(
            "aluminum_furnace",
            "铝炉",
            tex("simple_furnace_aluminum.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            95, 0xFF283038
    ),
    IRON(
            "iron_furnace",
            "铁炉",
            tex("simple_furnace_iron.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            90, 0xFF303030
    ),
    NICKEL(
            "nickel_furnace",
            "镍炉",
            tex("simple_furnace_nickel.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            85, 0xFF363022
    ),
    STEEL(
            "steel_furnace",
            "钢炉",
            tex("simple_furnace_steel.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            70, 0xFFEEF4FC
    ),
    STAINLESS_STEEL(
            "stainless_steel_furnace",
            "不锈钢炉",
            tex("simple_furnace_stainless_steel.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            60, 0xFF222A32
    ),
    TITANIUM(
            "titanium_furnace",
            "钛炉",
            tex("simple_furnace_titanium.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            50, 0xFF2E263A
    ),
    TUNGSTEN_STEEL(
            "tungsten_steel_furnace",
            "钨钢炉",
            tex("simple_furnace_tungsten_steel.png"),
            3,
            new int[][]{{47, 17}, {67, 17}, {47, 37}, {67, 37}},
            47, 60, 69, 60,
            28, 61,
            40, 0xFFEAEFF6
    );

    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 166;
    public static final int OUTPUT_X = 131;
    public static final int OUTPUT_Y = 34;
    public static final int ARROW_X = 98;
    public static final int ARROW_Y = 35;
    public static final int INV_X = 8;
    public static final int INV_Y = 84;
    public static final int HOTBAR_Y = 142;

    public final String id;
    public final String displayName;
    public final ResourceLocation texture;
    public final int tier;
    public final int[][] inputSlots;
    public final int fuelX, fuelY;
    public final int auxX, auxY;
    public final int flameX, flameY;
    public final int cookTicks;
    public final int titleColor;

    SimpleFurnaceType(
            String id, String displayName, ResourceLocation texture,
            int tier,
            int[][] inputSlots,
            int fuelX, int fuelY,
            int auxX, int auxY,
            int flameX, int flameY,
            int cookTicks, int titleColor
    ) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
        this.tier = tier;
        this.inputSlots = inputSlots;
        this.fuelX = fuelX;
        this.fuelY = fuelY;
        this.auxX = auxX;
        this.auxY = auxY;
        this.flameX = flameX;
        this.flameY = flameY;
        this.cookTicks = cookTicks;
        this.titleColor = titleColor;
    }

    public boolean canSmeltMolten() {
        return this.tier >= 3;
    }

    public boolean canSmeltModded() {
        return this.tier >= 3;
    }

    private static ResourceLocation tex(String file) {
        return ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/" + file);
    }
}
