package com.grittycraft.material;

import com.grittycraft.GrittyCraft;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The 30 alloys of the mod, grouped by their real-world family. Alloys flagged
 * {@code strong} are also registered as blade tool materials (see ToolMaterials).
 */
public final class AlloyMaterials {
    private static final Map<String, AlloyMaterial> ALLOYS = new LinkedHashMap<>();

    // ---- copper-based alloys ----
    public static final AlloyMaterial TIN_BRONZE = copper("tin_bronze", 0xFFC87F3E, true, 350, 6.5F, 2.5F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial BRASS = copper("brass", 0xFFD4AF37, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial ALUMINUM_BRONZE = copper("aluminum_bronze", 0xFFD2A05A, true, 420, 7.0F, 2.5F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial CUPRONICKEL = copper("cupronickel", 0xFFD8DCE2, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial PHOSPHOR_BRONZE = copper("phosphor_bronze", 0xFFC68A4E, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial SILICON_BRONZE = copper("silicon_bronze", 0xFFB9855A, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);

    // ---- low-melt, bearing and precious alloys ----
    public static final AlloyMaterial TIN_LEAD_SOLDER = solder("tin_lead_solder", 0xFFB8BCC0, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial SAC305 = solder("sac305", 0xFFC9CED3, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial BABBITT = solder("babbitt", 0xFFD0D3D6, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial WOODS_METAL = solder("woods_metal", 0xFFA9AEB4, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial STERLING_SILVER = solder("sterling_silver", 0xFFE3E6EA, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial ELECTRUM = solder("electrum", 0xFFE6D38A, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    // coloured precious alloys (intermetallic colours)
    public static final AlloyMaterial ROSE_GOLD = solder("rose_gold", 0xFFE8A090, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial GREEN_GOLD = solder("green_gold", 0xFFC9C46A, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial WHITE_GOLD = solder("white_gold", 0xFFDDE0E4, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial BLUE_GOLD = solder("blue_gold", 0xFF4A6FD0, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial PURPLE_GOLD = solder("purple_gold", 0xFF7A4AA8, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial BLACK_GOLD = solder("black_gold", 0xFF2E2E32, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);

    // ---- iron and steel family ----
    public static final AlloyMaterial CAST_IRON = steel("cast_iron", 0xFF4E4E52, true, 300, 6.0F, 2.5F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial CARBON_STEEL = steel("carbon_steel", 0xFF7C8087, true, 450, 7.5F, 2.5F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial STAINLESS_STEEL_304 = steel("stainless_steel_304", 0xFFB9C0C7, true, 550, 7.5F, 3.0F, AlloyMaterial.MiningTier.DIAMOND);
    public static final AlloyMaterial HADFIELD_STEEL = steel("hadfield_steel", 0xFF8A8E93, true, 650, 7.0F, 3.5F, AlloyMaterial.MiningTier.DIAMOND);
    public static final AlloyMaterial SILICON_STEEL = steel("silicon_steel", 0xFF6E7277, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial HSS_M2 = steel("hss_m2", 0xFF5C6168, true, 750, 9.0F, 3.5F, AlloyMaterial.MiningTier.DIAMOND);
    public static final AlloyMaterial CHROMOLY_4140 = steel("chromoly_4140", 0xFF858A92, true, 600, 7.5F, 3.0F, AlloyMaterial.MiningTier.DIAMOND);

    // ---- light structural alloys ----
    public static final AlloyMaterial DURALUMIN = light("duralumin", 0xFFC6CBD1, true, 380, 7.0F, 2.5F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial AL7075 = light("al7075", 0xFFCFD4DA, true, 430, 7.5F, 2.5F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial SILUMIN = light("silumin", 0xFFB0B5BB, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial TI6AL4V = light("ti6al4v", 0xFF9EA6AE, true, 620, 8.0F, 3.0F, AlloyMaterial.MiningTier.DIAMOND);

    // ---- electrical, precision and magnetic alloys ----
    public static final AlloyMaterial NICHROME = functional("nichrome", 0xFFA7A39C, true, 450, 7.5F, 2.5F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial CONSTANTAN = functional("constantan", 0xFFC9B39B, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial INVAR = functional("invar", 0xFF9AA0A6, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial ALNICO = functional("alnico", 0xFF7E7A74, false, 0, 0.0F, 0.0F, AlloyMaterial.MiningTier.IRON);
    public static final AlloyMaterial SHAPE_MEMORY_ALLOY = functional("shape_memory_alloy", 0xFFA8B0B8, true, 700, 8.0F, 3.0F, AlloyMaterial.MiningTier.DIAMOND);
    public static final AlloyMaterial MAGNETIC_ALLOY = functional("magnetic_alloy", 0xFF5A6470, true, 520, 7.5F, 2.8F, AlloyMaterial.MiningTier.DIAMOND);

    // ---- high-temperature and special materials ----
    public static final AlloyMaterial INCONEL_718 = superalloy("inconel_718", 0xFF8C9499, true, 700, 8.5F, 3.5F, AlloyMaterial.MiningTier.DIAMOND);
    public static final AlloyMaterial TUNGSTEN_COPPER = superalloy("tungsten_copper", 0xFF8B6B4A, true, 520, 8.0F, 3.0F, AlloyMaterial.MiningTier.DIAMOND);
    public static final AlloyMaterial TUNGSTEN_CARBIDE = superalloy("tungsten_carbide", 0xFF3E4145, true, 950, 10.0F, 4.0F, AlloyMaterial.MiningTier.NETHERITE);
    public static final AlloyMaterial SUPERCONDUCTING_ALLOY = superalloy("superconducting_alloy", 0xFF5F7FCF, true, 650, 8.0F, 3.0F, AlloyMaterial.MiningTier.DIAMOND);

    private AlloyMaterials() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, path);
    }

    private static AlloyMaterial copper(String path, int color, boolean strong, int durability, float speed, float damage, AlloyMaterial.MiningTier tier) {
        return reg(new AlloyMaterial(id(path), color, AlloyMaterial.Category.COPPER, strong, durability, speed, damage, tier));
    }

    private static AlloyMaterial solder(String path, int color, boolean strong, int durability, float speed, float damage, AlloyMaterial.MiningTier tier) {
        return reg(new AlloyMaterial(id(path), color, AlloyMaterial.Category.SOLDER, strong, durability, speed, damage, tier));
    }

    private static AlloyMaterial steel(String path, int color, boolean strong, int durability, float speed, float damage, AlloyMaterial.MiningTier tier) {
        return reg(new AlloyMaterial(id(path), color, AlloyMaterial.Category.STEEL, strong, durability, speed, damage, tier));
    }

    private static AlloyMaterial light(String path, int color, boolean strong, int durability, float speed, float damage, AlloyMaterial.MiningTier tier) {
        return reg(new AlloyMaterial(id(path), color, AlloyMaterial.Category.LIGHT, strong, durability, speed, damage, tier));
    }

    private static AlloyMaterial functional(String path, int color, boolean strong, int durability, float speed, float damage, AlloyMaterial.MiningTier tier) {
        return reg(new AlloyMaterial(id(path), color, AlloyMaterial.Category.FUNCTIONAL, strong, durability, speed, damage, tier));
    }

    private static AlloyMaterial superalloy(String path, int color, boolean strong, int durability, float speed, float damage, AlloyMaterial.MiningTier tier) {
        return reg(new AlloyMaterial(id(path), color, AlloyMaterial.Category.SUPERALLOY, strong, durability, speed, damage, tier));
    }

    private static AlloyMaterial reg(AlloyMaterial material) {
        ALLOYS.put(material.path(), material);
        return material;
    }

    public static AlloyMaterial get(String path) {
        return ALLOYS.get(path);
    }

    public static Collection<AlloyMaterial> all() {
        return Collections.unmodifiableCollection(ALLOYS.values());
    }
}
