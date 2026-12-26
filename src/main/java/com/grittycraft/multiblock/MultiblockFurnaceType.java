package com.grittycraft.multiblock;

import com.grittycraft.GrittyCraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Pixel-exact layout specification for the 4 multiblock furnace GUIs.
 * All coordinates match the art-side textures in {@code textures/gui/gui_*.png}.
 */
public enum MultiblockFurnaceType {
    BRICK_KILN(
            "brick_kiln",
            "砖窑",
            tex("gui_brick_kiln.png"),
            176, 178,
            new int[][]{{29, 23}, {53, 23}, {29, 43}, {53, 43}},
            63, 65,
            -1, -1,
            new int[][]{{119, 27}, {139, 27}},
            new int[][]{{129, 61}},
            11, 28, 8, 54,
            -1, -1, 0, 0,
            45, 66,
            -1, -1, 0, 0,
            8, 95, 153,
            1100, 0, 80
    ),
    COKE_OVEN(
            "coke_oven",
            "焦炉",
            tex("gui_coke_oven.png"),
            176, 178,
            new int[][]{{17, 23}, {41, 23}, {17, 43}, {41, 43}},
            43, 65,
            -1, -1,
            new int[][]{{91, 25}, {91, 45}},
            new int[][]{{91, 65}},
            -1, -1, 0, 0,
            -1, -1, 0, 0,
            25, 66,
            119, 22, 42, 60,
            8, 95, 153,
            1000, 8_000, 6_000
    ),
    OBSIDIAN(
            "obsidian_basalt_furnace",
            "黑曜石玄武岩炉",
            tex("gui_obsidian_furnace.png"),
            176, 186,
            new int[][]{{27, 23}, {51, 23}, {75, 23}, {27, 43}, {51, 43}, {75, 43}},
            45, 67,
            69, 67,
            new int[][]{},
            new int[][]{{99, 67}},
            10, 28, 8, 60,
            -1, -1, 0, 0,
            29, 68,
            126, 22, 39, 63,
            8, 103, 161,
            1400, 8_000, 90
    ),
    BLAST(
            "blast_furnace",
            "高炉",
            tex("gui_blast_furnace.png"),
            196, 198,
            new int[][]{
                    {29, 23}, {53, 23}, {77, 23},
                    {29, 43}, {53, 43}, {77, 43},
                    {29, 63}, {53, 63}, {77, 63}
            },
            45, 85,
            69, 85,
            new int[][]{},
            new int[][]{{99, 85}, {119, 85}},
            11, 28, 8, 70,
            -1, -1, 0, 0,
            29, 86,
            140, 22, 45, 77,
            18, 115, 173,
            1600, 16_000, 75
    ),
    ADV_BLAST(
            "adv_blast_furnace",
            "高级电弧高炉",
            tex("gui_adv_blast_furnace.png"),
            220, 204,
            new int[][]{
                    {43, 23}, {67, 23}, {91, 23}, {115, 23},
                    {43, 43}, {67, 43}, {91, 43}, {115, 43},
                    {43, 63}, {67, 63}, {91, 63}, {115, 63}
            },
            59, 86,
            83, 86,
            new int[][]{},
            new int[][]{{113, 86}, {133, 86}},
            26, 27, 8, 74,
            10, 27, 10, 74,
            43, 87,
            156, 22, 53, 81,
            30, 121, 179,
            2000, 32_000, 40
    );

    public static final ResourceLocation WIDGETS_TEXTURE = tex("gui_furnace_widgets.png");

    public final String patternId;
    public final String displayName;
    public final ResourceLocation texture;
    public final int width;
    public final int height;
    public final int[][] oreSlots;
    public final int fuelX, fuelY;
    public final int fluxX, fluxY;
    public final int[][] outputSlots;
    public final int[][] slagSlots;
    public final int tempX, tempY, tempW, tempH;
    public final int energyX, energyY, energyW, energyH;
    public final int flameX, flameY;
    public final int tankX, tankY, tankW, tankH;
    public final int invX, invY, hotbarY;
    public final int maxHeat;
    public final int tankCapacity;
    public final int smeltTicks;

    MultiblockFurnaceType(
            String patternId, String displayName, ResourceLocation texture,
            int width, int height,
            int[][] oreSlots,
            int fuelX, int fuelY,
            int fluxX, int fluxY,
            int[][] outputSlots,
            int[][] slagSlots,
            int tempX, int tempY, int tempW, int tempH,
            int energyX, int energyY, int energyW, int energyH,
            int flameX, int flameY,
            int tankX, int tankY, int tankW, int tankH,
            int invX, int invY, int hotbarY,
            int maxHeat, int tankCapacity, int smeltTicks
    ) {
        this.patternId = patternId;
        this.displayName = displayName;
        this.texture = texture;
        this.width = width;
        this.height = height;
        this.oreSlots = oreSlots;
        this.fuelX = fuelX;
        this.fuelY = fuelY;
        this.fluxX = fluxX;
        this.fluxY = fluxY;
        this.outputSlots = outputSlots;
        this.slagSlots = slagSlots;
        this.tempX = tempX;
        this.tempY = tempY;
        this.tempW = tempW;
        this.tempH = tempH;
        this.energyX = energyX;
        this.energyY = energyY;
        this.energyW = energyW;
        this.energyH = energyH;
        this.flameX = flameX;
        this.flameY = flameY;
        this.tankX = tankX;
        this.tankY = tankY;
        this.tankW = tankW;
        this.tankH = tankH;
        this.invX = invX;
        this.invY = invY;
        this.hotbarY = hotbarY;
        this.maxHeat = maxHeat;
        this.tankCapacity = tankCapacity;
        this.smeltTicks = smeltTicks;
    }

    public boolean hasFlux() {
        return this.fluxX >= 0;
    }

    public boolean hasEnergy() {
        return this.energyX >= 0;
    }

    public boolean hasTank() {
        return this.tankX >= 0;
    }

    public static MultiblockFurnaceType fromPatternId(String patternId) {
        if (patternId != null) {
            for (MultiblockFurnaceType type : values()) {
                if (type.patternId.equals(patternId)) {
                    return type;
                }
            }
        }
        return BLAST;
    }

    private static ResourceLocation tex(String file) {
        return ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "textures/gui/" + file);
    }
}
