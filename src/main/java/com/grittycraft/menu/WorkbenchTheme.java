package com.grittycraft.menu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * Refined Vanilla+ visual themes for all GrittyCraft workbench tiers.
 * Each theme supplies balanced surface tones, readable label contrast,
 * accent trim colors, and a surface {@link Style} for subtle procedural detail.
 */
public record WorkbenchTheme(
        String id,
        Style style,
        int panelBg,
        int panelHighlight,
        int panelShadow,
        int panelOutline,
        int headerBg,
        int accentColor,
        int grainLight,
        int grainDark,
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
    public enum Style {
        EARTH,
        SAND,
        CLAY,
        WOOD,
        STONE,
        BRICK,
        METAL,
        ALLOY
    }

    /** Rich packed-earth theme with mossy grass header trim for Dirt Workbench. */
    public static final WorkbenchTheme DIRT = new WorkbenchTheme(
            "dirt", Style.EARTH,
            0xFF8C694B, 0xFFB08A68, 0xFF543C28, 0xFF2B1D12,
            0xFF6B8A3E, 0xFF8AB34E, 0xFF9C7858, 0xFF75553A,
            0xFF644933, 0xFF5B4A38, 0xFF332316, 0xFFC2A07E,
            0xFFF7F2E8, 0xFFE3D5C0,
            0xFF5A412C, 0xFF2E1F13, 0xFF7CB842,
            0xFF7A5A3E, 0xFF6E8E46, 0xFFA85246, 0xFF5E4632,
            0xFFA6815F, 0xFF3D2A1B,
            0xFF3D2D20, 0xFF5C4430, 0xFF1F160E,
            0xFF6E5138, 0xFF6B8A3E,
            null
    );

    /** Warm sunlit sandstone theme with layered sediment bands. */
    public static final WorkbenchTheme SAND = new WorkbenchTheme(
            "sand", Style.SAND,
            0xFFDDCFA8, 0xFFF5ECD2, 0xFF9E8C62, 0xFF3D321D,
            0xFFCCB98B, 0xFFB59E6B, 0xFFE8DCB9, 0xFFC9B78C,
            0xFFB3A179, 0xFFA89978, 0xFF695B3D, 0xFFF5ECD5,
            0xFF3B301B, 0xFF615133,
            0xFFB3A179, 0xFF594C31, 0xFFD49A35,
            0xFFC2AF84, 0xFF9EA66C, 0xFFBA6552, 0xFF9C8D6B,
            0xFFEDE1C2, 0xFF6E5F40,
            0xFF52462E, 0xFF736343, 0xFF2B2417,
            0xFFB3A179, 0xFF9E8C54,
            null
    );

    /** Warm terracotta red-sand theme. */
    public static final WorkbenchTheme RED_SAND = new WorkbenchTheme(
            "red_sand", Style.SAND,
            0xFFC9875D, 0xFFE8B088, 0xFF824F31, 0xFF331B0E,
            0xFFB36F46, 0xFFD99364, 0xFFD6966C, 0xFFB37249,
            0xFF9C603C, 0xFF915D42, 0xFF57321D, 0xFFEBB691,
            0xFF361C0E, 0xFF5C3520,
            0xFF9C603C, 0xFF4F2C19, 0xFFE6A445,
            0xFFB0724B, 0xFF8F965A, 0xFFAB4941, 0xFF8A593B,
            0xFFE0A47C, 0xFF5E3720,
            0xFF472917, 0xFF663B22, 0xFF26140B,
            0xFF9C603C, 0xFFA36D3E,
            null
    );

    /** Smooth slate-blue potter's clay theme. */
    public static final WorkbenchTheme CLAY = new WorkbenchTheme(
            "clay", Style.CLAY,
            0xFFB2BDC7, 0xFFDFE6EC, 0xFF6A7580, 0xFF23292E,
            0xFF97A4B0, 0xFF788B9E, 0xFFC0CAD4, 0xFF9EA9B5,
            0xFF86929E, 0xFF7E8D99, 0xFF465059, 0xFFE1E8EE,
            0xFF262E36, 0xFF485561,
            0xFF86929E, 0xFF414A52, 0xFF529EB0,
            0xFF96A3B0, 0xFF6E8FA8, 0xFFB5605B, 0xFF78828C,
            0xFFD0D9E0, 0xFF4E5761,
            0xFF3A434A, 0xFF56636E, 0xFF1F2429,
            0xFF86929E, 0xFF5C7E91,
            null
    );

    /** Warm artisan oak wood plank theme. */
    public static final WorkbenchTheme WOOD = new WorkbenchTheme(
            "wood", Style.WOOD,
            0xFFB89265, 0xFFDFC197, 0xFF6E502E, 0xFF2B1D0E,
            0xFF9C764C, 0xFFC9A06B, 0xFFC7A173, 0xFFA37E52,
            0xFF8A6B46, 0xFF7E6648, 0xFF47331D, 0xFFE3C69E,
            0xFF332312, 0xFF543C22,
            0xFF8A6B46, 0xFF45311B, 0xFF73AD42,
            0xFF9E7950, 0xFF769450, 0xFFB35446, 0xFF7A5E3E,
            0xFFD4B285, 0xFF543C22,
            0xFF422F1A, 0xFF614729, 0xFF24190D,
            0xFF8A6B46, 0xFF6E8A48,
            null
    );

    /** Crisp chiseled stone masonry theme. */
    public static final WorkbenchTheme STONE = new WorkbenchTheme(
            "stone", Style.STONE,
            0xFFADAFB3, 0xFFD9DCE0, 0xFF66696E, 0xFF232529,
            0xFF919499, 0xFF787B82, 0xFFBABDC2, 0xFF999CA1,
            0xFF808387, 0xFF7A7F87, 0xFF41444A, 0xFFE1E4E8,
            0xFF282A2E, 0xFF4C4F54,
            0xFF808387, 0xFF3B3E42, 0xFF6DA64B,
            0xFF919499, 0xFF7187A8, 0xFFB05852, 0xFF73767A,
            0xFFCFD2D6, 0xFF494C52,
            0xFF373A3E, 0xFF52565C, 0xFF1D1F21,
            0xFF808387, 0xFF637A6B,
            null
    );

    /** Kiln-fired brick and terracotta theme. */
    public static final WorkbenchTheme TERRACOTTA = new WorkbenchTheme(
            "terracotta", Style.BRICK,
            0xFFBA8168, 0xFFE0B19B, 0xFF704533, 0xFF2E1810,
            0xFF9E664E, 0xFFD19A80, 0xFFC78F75, 0xFFA66E56,
            0xFF8F5F4B, 0xFF825B4B, 0xFF4A2B1F, 0xFFE3B7A2,
            0xFF361C12, 0xFF5C3526,
            0xFF8F5F4B, 0xFF45271C, 0xFFE08843,
            0xFF9E6A54, 0xFF7D915E, 0xFFB54E45, 0xFF7D5544,
            0xFFD6A38C, 0xFF543326,
            0xFF452B20, 0xFF633E2F, 0xFF24150F,
            0xFF8F5F4B, 0xFF9E6542,
            null
    );

    /** Riveted industrial iron/steel plate theme. */
    public static final WorkbenchTheme METAL = new WorkbenchTheme(
            "metal", Style.METAL,
            0xFF9AA3AD, 0xFFCFD6DE, 0xFF555D66, 0xFF1E2226,
            0xFF7B8591, 0xFFC4CCD4, 0xFFA8B1BA, 0xFF88919C,
            0xFF707882, 0xFF697582, 0xFF343A40, 0xFFD5DCE3,
            0xFF1F2429, 0xFF3D454D,
            0xFF707882, 0xFF2E343B, 0xFF5CA6C4,
            0xFF818B96, 0xFF6284A3, 0xFFB0564E, 0xFF666E78,
            0xFFBEC6CE, 0xFF424952,
            0xFF31373D, 0xFF4A535C, 0xFF1A1E21,
            0xFF707882, 0xFF51768F,
            null
    );

    /** Warm brushed copper/bronze industrial plate theme. */
    public static final WorkbenchTheme COPPER = new WorkbenchTheme(
            "copper", Style.METAL,
            0xFFB87F5C, 0xFFE0B090, 0xFF6E432B, 0xFF2E1A0E,
            0xFF996242, 0xFF5FA38E, 0xFFC78E6B, 0xFFA36C4C,
            0xFF87593F, 0xFF687A75, 0xFF45291A, 0xFFE3B698,
            0xFF2B170B, 0xFF54301B,
            0xFF87593F, 0xFF3D2315, 0xFF5EB59C,
            0xFF9C694B, 0xFF5F9986, 0xFFB35045, 0xFF7A533D,
            0xFFD4A081, 0xFF52311E,
            0xFF402617, 0xFF5E3924, 0xFF21130B,
            0xFF87593F, 0xFF568A7B,
            null
    );

    /** Brushed brass/gold industrial plate theme. */
    public static final WorkbenchTheme BRASS = new WorkbenchTheme(
            "brass", Style.METAL,
            0xFFC4A75A, 0xFFE8D190, 0xFF755E29, 0xFF2E240D,
            0xFFA68941, 0xFFE0C87E, 0xFFD1B66B, 0xFFAD9149,
            0xFF91783A, 0xFF827248, 0xFF4A3B17, 0xFFEDD99F,
            0xFF2E230B, 0xFF57441A,
            0xFF91783A, 0xFF423414, 0xFF69B552,
            0xFFA68B46, 0xFF7E9952, 0xFFB55645, 0xFF826D38,
            0xFFDBC37D, 0xFF54431B,
            0xFF423516, 0xFF614E22, 0xFF211A0A,
            0xFF91783A, 0xFF7D9448,
            null
    );

    /** Sleek dark gunmetal alloy bench theme with cyan-steel seam. */
    public static final WorkbenchTheme ALLOY = new WorkbenchTheme(
            "alloy", Style.ALLOY,
            0xFF525864, 0xFF7A8394, 0xFF2B2F36, 0xFF14161A,
            0xFF3A404A, 0xFF5DA9BF, 0xFF5E6573, 0xFF464B57,
            0xFF363B45, 0xFF33404A, 0xFF1B1E24, 0xFF7E8799,
            0xFFE8EFF5, 0xFFB0C0CC,
            0xFF313640, 0xFF171A1F, 0xFF5DA9BF,
            0xFF444A54, 0xFF4B7F94, 0xFF9E4B45, 0xFF363B42,
            0xFF6E7787, 0xFF23272E,
            0xFF262A30, 0xFF3C424D, 0xFF121417,
            0xFF363B45, 0xFF427385,
            null
    );

    public static WorkbenchTheme forBlock(Block block) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null) {
            return DIRT;
        }
        String path = key.getPath();
        if (path.contains("red_sand")) {
            return RED_SAND;
        }
        if (path.contains("sand")) {
            return SAND;
        }
        if (path.contains("clay")) {
            return CLAY;
        }
        if (path.contains("alloy")) {
            return ALLOY;
        }
        if (path.contains("copper") || path.contains("bronze")) {
            return COPPER;
        }
        if (path.contains("brass") || path.contains("gold")) {
            return BRASS;
        }
        if (path.contains("iron") || path.contains("steel") || path.contains("tin")
                || path.contains("silver") || path.contains("lead") || path.contains("nickel")) {
            return METAL;
        }
        if (path.contains("mud_brick") || path.equals("brick_workbench") || path.contains("nether_brick")) {
            return TERRACOTTA;
        }
        if (path.contains("stone") || path.contains("granite") || path.contains("diorite")
                || path.contains("andesite") || path.contains("deepslate") || path.contains("basalt")) {
            return STONE;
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
