package com.grittycraft.menu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * Reusable visual theme for workbench-style GUIs.
 * Higher-tier or material-specific workbenches (sand, clay, terracotta, wood, etc.)
 * only need to supply a different {@link WorkbenchTheme} and recipe source.
 */
public record WorkbenchTheme(
        String id,
        int panelBg,
        int panelHighlight,
        int panelShadow,
        int panelOutline,
        int slotBg,
        int slotExtraBg,
        int slotDark,
        int slotLight,
        int titleColor,
        int mutedColor,
        int arrowEmpty,
        int arrowBorder,
        int arrowFill,
        int buttonBg,
        int buttonHover,
        int buttonCancelHover,
        int buttonDisabled,
        int buttonLight,
        int buttonDark,
        int bookBg,
        int bookHighlight,
        int bookShadow,
        int bookEntryBg,
        int bookEntrySelected,
        ResourceLocation optionalBackgroundTexture
) {
    /** Classic vanilla crafting table beveled gray panel (used by Dirt Workbench). */
    public static final WorkbenchTheme DIRT = new WorkbenchTheme(
            "dirt",
            0xFFC6C6C6, 0xFFFFFFFF, 0xFF555555, 0xFF000000,
            0xFF8B8B8B, 0xFF85887F, 0xFF373737, 0xFFFFFFFF,
            0xFF404040, 0xFF555555,
            0xFF8B8B8B, 0xFF373737, 0xFF63A83B,
            0xFF8F8F8F, 0xFF7D8EC2, 0xFFB05C54, 0xFF6C6C6C,
            0xFFDCDCDC, 0xFF4A4A4A,
            0xFF3D3D3D, 0xFF5A5A5A, 0xFF1E1E1E,
            0xFF8B8B8B, 0xFF6C804E,
            null
    );

    /** Warm sand beveled panel for future Sand Workbench. */
    public static final WorkbenchTheme SAND = new WorkbenchTheme(
            "sand",
            0xFFDCD1B4, 0xFFF7F1E0, 0xFF8E8264, 0xFF2B2418,
            0xFFA69B80, 0xFF9E9478, 0xFF5B523E, 0xFFF4ECDA,
            0xFF463B28, 0xFF6B5E45,
            0xFFA69B80, 0xFF5B523E, 0xFFC89B3C,
            0xFFB0A282, 0xFF8F9E68, 0xFFB86757, 0xFF8A806A,
            0xFFEBE2CA, 0xFF635943,
            0xFF524837, 0xFF70634D, 0xFF2E271D,
            0xFFA69B80, 0xFF948352,
            null
    );

    /** Cool clay gray-blue beveled panel for future Clay Workbench. */
    public static final WorkbenchTheme CLAY = new WorkbenchTheme(
            "clay",
            0xFFBFC6CC, 0xFFEDF1F4, 0xFF6C747B, 0xFF1E2226,
            0xFF8A9198, 0xFF828A91, 0xFF464C52, 0xFFEDF1F4,
            0xFF353B40, 0xFF545D66,
            0xFF8A9198, 0xFF464C52, 0xFF5A9AA8,
            0xFF8E97A0, 0xFF6E8FAF, 0xFFB0635E, 0xFF70777D,
            0xFFD5DCE2, 0xFF4B5258,
            0xFF3D444A, 0xFF59636B, 0xFF21262A,
            0xFF8A9198, 0xFF5E7C8F,
            null
    );

    /** Warm terracotta beveled panel for future Terracotta Workbench. */
    public static final WorkbenchTheme TERRACOTTA = new WorkbenchTheme(
            "terracotta",
            0xFFC9A48E, 0xFFF2DDD0, 0xFF785846, 0xFF2A1B14,
            0xFF9A7A68, 0xFF917262, 0xFF543C30, 0xFFF0D9CB,
            0xFF452D22, 0xFF69483A,
            0xFF9A7A68, 0xFF543C30, 0xFFD97D45,
            0xFFA47E68, 0xFF7D9062, 0xFFB3534A, 0xFF7E6659,
            0xFFE2C3B1, 0xFF594034,
            0xFF4B352B, 0xFF694B3E, 0xFF2A1B15,
            0xFF9A7A68, 0xFF9C6041,
            null
    );

    /** Warm oak wood beveled panel for future Wood Workbench. */
    public static final WorkbenchTheme WOOD = new WorkbenchTheme(
            "wood",
            0xFFC4A57B, 0xFFECD8BC, 0xFF6F5636, 0xFF24190D,
            0xFF947A58, 0xFF8B7352, 0xFF4E3D26, 0xFFEAD5B5,
            0xFF3D2D19, 0xFF5C4529,
            0xFF947A58, 0xFF4E3D26, 0xFF6FA344,
            0xFF9A7C55, 0xFF769054, 0xFFAE5748, 0xFF786449,
            0xFFDAC29F, 0xFF544127,
            0xFF433320, 0xFF614A30, 0xFF241A0F,
            0xFF947A58, 0xFF6E8A48,
            null
    );

    public static WorkbenchTheme forBlock(Block block) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null) {
            return DIRT;
        }
        String path = key.getPath();
        if (path.contains("sand")) {
            return SAND;
        }
        if (path.contains("clay")) {
            return CLAY;
        }
        if (path.contains("mud_brick") || path.equals("brick_workbench") || path.contains("nether_brick")) {
            return TERRACOTTA;
        }
        if (path.contains("oak") || path.contains("spruce") || path.contains("birch")
                || path.contains("jungle") || path.contains("acacia") || path.contains("mangrove")
                || path.contains("cherry") || path.contains("bamboo") || path.contains("crimson")
                || path.contains("warped")) {
            return WOOD;
        }
        return DIRT;
    }
}
