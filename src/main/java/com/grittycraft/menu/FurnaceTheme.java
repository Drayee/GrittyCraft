package com.grittycraft.menu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * Pure visual themes for GrittyCraft primitive furnaces and multiblock controllers.
 * Contains zero game/container logic so it can be bound to any future FurnaceMenu/Screen.
 */
public record FurnaceTheme(
        String id,
        Style style,
        boolean showTemperatureBar,
        boolean showByproductSlot,
        int panelBg,
        int panelHighlight,
        int panelShadow,
        int panelOutline,
        int headerBg,
        int accentColor,
        int grainLight,
        int grainDark,
        int slotBg,
        int slotDark,
        int slotLight,
        int titleColor,
        int flameEmpty,
        int flameOuter,
        int flameInner,
        int arrowEmpty,
        int arrowBorder,
        int arrowFill,
        int tempLow,
        int tempMid,
        int tempHigh
) {
    public enum Style {
        MUD_BRICK,
        STONE_BRICK,
        SANDSTONE_BRICK,
        BRICK,
        OBSIDIAN,
        BASALT,
        COKE_OVEN,
        BLAST_FURNACE
    }

    public static final FurnaceTheme MUD_BRICK = new FurnaceTheme(
            "mud_brick_furnace", Style.MUD_BRICK, false, false,
            0xFF9E8770, 0xFFC4AF97, 0xFF5E4E3E, 0xFF2E241C,
            0xFF7D6955, 0xFFC98B4B, 0xFFAD967E, 0xFF87725D,
            0xFF756250, 0xFF3D3125, 0xFFD4C1AB, 0xFFF7F0E6,
            0xFF473A2E, 0xFFD96426, 0xFFF5C94C,
            0xFF6B5948, 0xFF382C21, 0xFFE0883D,
            0xFF7A2618, 0xFFE07328, 0xFFFFE57F
    );

    public static final FurnaceTheme STONE_BRICK = new FurnaceTheme(
            "stone_brick_furnace", Style.STONE_BRICK, false, false,
            0xFFA3A7AD, 0xFFD2D6DC, 0xFF5E6269, 0xFF212429,
            0xFF82878F, 0xFFE08B3E, 0xFFB2B6BC, 0xFF8E9299,
            0xFF787C82, 0xFF3C4047, 0xFFD9DDE3, 0xFF262A30,
            0xFF45494F, 0xFFE06624, 0xFFFFD154,
            0xFF70747A, 0xFF363A40, 0xFFE68A39,
            0xFF8A2B1B, 0xFFE67829, 0xFFFFEB8A
    );

    public static final FurnaceTheme SANDSTONE_BRICK = new FurnaceTheme(
            "sandstone_brick_furnace", Style.SANDSTONE_BRICK, false, false,
            0xFFD9C79E, 0xFFF5E8C8, 0xFF948158, 0xFF3B301B,
            0xFFC2AE80, 0xFFD98738, 0xFFE6D5AF, 0xFFC2AF85,
            0xFFAB986E, 0xFF615335, 0xFFF2E5C6, 0xFF382D18,
            0xFF66583B, 0xFFE36B24, 0xFFFFD85E,
            0xFFA18E67, 0xFF574A2E, 0xFFE38B34,
            0xFF8F301B, 0xFFEB8028, 0xFFFFEB8F
    );

    public static final FurnaceTheme BRICK = new FurnaceTheme(
            "brick_furnace", Style.BRICK, true, false,
            0xFFB5725C, 0xFFDEA38E, 0xFF6B3A2B, 0xFF2B150E,
            0xFF945440, 0xFFF09A42, 0xFFC4806A, 0xFF9E5E49,
            0xFF87503E, 0xFF47241A, 0xFFE3B09D, 0xFFFDF2EC,
            0xFF4D291E, 0xFFEB6621, 0xFFFFD452,
            0xFF7D4837, 0xFF3D1E15, 0xFFF08D35,
            0xFF781D15, 0xFFEB6C23, 0xFFFFE77A
    );

    public static final FurnaceTheme OBSIDIAN = new FurnaceTheme(
            "obsidian_furnace", Style.OBSIDIAN, true, false,
            0xFF3C334A, 0xFF64567A, 0xFF1F1929, 0xFF0E0B14,
            0xFF2D2538, 0xFFA66CE0, 0xFF493E59, 0xFF30283B,
            0xFF272030, 0xFF130F1A, 0xFF6F5F87, 0xFFEDE6F7,
            0xFF1B1524, 0xFF9E4CE8, 0xFFE0B3FF,
            0xFF241D2E, 0xFF120E17, 0xFFB86BFF,
            0xFF4B216E, 0xFF9E4CE8, 0xFFE8C7FF
    );

    public static final FurnaceTheme BASALT = new FurnaceTheme(
            "basalt_furnace", Style.BASALT, true, false,
            0xFF4F5259, 0xFF787D87, 0xFF2A2C30, 0xFF121317,
            0xFF3B3E45, 0xFFE67D35, 0xFF5D6069, 0xFF42454C,
            0xFF35383E, 0xFF1B1D21, 0xFF828791, 0xFFF0F2F5,
            0xFF222429, 0xFFEB6421, 0xFFFFCB52,
            0xFF2F3238, 0xFF17191C, 0xFFF08330,
            0xFF6E2216, 0xFFEB6E23, 0xFFFFDF73
    );

    public static final FurnaceTheme COKE_OVEN = new FurnaceTheme(
            "coke_oven_controller", Style.COKE_OVEN, true, true,
            0xFF8F5949, 0xFFBA8473, 0xFF522D22, 0xFF21110C,
            0xFF6E3F31, 0xFFEB9B38, 0xFF9E6655, 0xFF7A493A,
            0xFF633A2E, 0xFF331B14, 0xFFC79585, 0xFFF7ECE6,
            0xFF3B211A, 0xFFE66A20, 0xFFFFCC4D,
            0xFF593328, 0xFF2B1610, 0xFFE68D30,
            0xFF5E2012, 0xFFE07022, 0xFFFFE475
    );

    public static final FurnaceTheme BLAST_FURNACE = new FurnaceTheme(
            "blast_furnace_controller", Style.BLAST_FURNACE, true, true,
            0xFF5C5856, 0xFF8C8682, 0xFF302E2C, 0xFF141312,
            0xFF423E3C, 0xFFFF8C2E, 0xFF6B6663, 0xFF4D4947,
            0xFF3D3A38, 0xFF1E1C1B, 0xFF948E8A, 0xFFF7F2ED,
            0xFF262423, 0xFFFF5E1A, 0xFFFFE066,
            0xFF363331, 0xFF1A1817, 0xFFFF8E2B,
            0xFF7A1C12, 0xFFFF6E1A, 0xFFFFF4B8
    );

    public static FurnaceTheme forBlock(Block block) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null) {
            return STONE_BRICK;
        }
        String path = key.getPath();
        if (path.contains("mud_brick")) return MUD_BRICK;
        if (path.contains("sandstone")) return SANDSTONE_BRICK;
        if (path.contains("obsidian")) return OBSIDIAN;
        if (path.contains("basalt")) return BASALT;
        if (path.contains("coke_oven")) return COKE_OVEN;
        if (path.contains("blast_furnace")) return BLAST_FURNACE;
        if (path.equals("brick_furnace")) return BRICK;
        return STONE_BRICK;
    }
}
