package com.grittycraft.tool;

import com.grittycraft.GrittyCraft;
import com.grittycraft.material.AlloyMaterial;
import com.grittycraft.material.AlloyMaterials;
import com.grittycraft.registry.AlloyCatalog;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Code-registered tool materials. A material supporting {@link ToolPartType#HEAD} can be used for
 * blades (see {@link Blades}), and a material supporting {@link ToolPartType#HANDLE} can be used
 * for handles (see {@link Handles}).
 */
public final class ToolMaterials {
    private static final Map<ResourceLocation, ToolMaterial> MATERIALS = new LinkedHashMap<>();

    public static final ResourceLocation FLINT_ID = id("flint");
    public static final ResourceLocation STONE_ID = id("stone");
    public static final ResourceLocation SANDSTONE_ID = id("sandstone");
    public static final ResourceLocation GRASS_ROPE_ID = id("grass_rope");
    public static final ResourceLocation COPPER_ID = id("copper");
    public static final ResourceLocation TIN_ID = id("tin");
    public static final ResourceLocation BRONZE_ID = id("bronze");
    public static final ResourceLocation IRON_ID = id("iron");
    public static final ResourceLocation STEEL_ID = id("steel");
    public static final ResourceLocation BRASS_ID = id("brass");
    public static final ResourceLocation SILVER_ID = id("silver");
    public static final ResourceLocation GOLD_ID = id("gold");
    public static final ResourceLocation LEAD_ID = id("lead");
    public static final ResourceLocation NICKEL_ID = id("nickel");
    public static final ResourceLocation ZINC_ID = id("zinc");
    public static final ResourceLocation ALUMINUM_ID = id("aluminum");
    public static final ResourceLocation CHROMIUM_ID = id("chromium");
    public static final ResourceLocation TUNGSTEN_ID = id("tungsten");
    public static final ResourceLocation MANGANESE_ID = id("manganese");
    public static final ResourceLocation TITANIUM_ID = id("titanium");
    public static final ResourceLocation SOFT_BRANCH_ID = id("soft_branch");
    public static final ResourceLocation OAK_ID = id("oak");
    public static final ResourceLocation SPRUCE_ID = id("spruce");
    public static final ResourceLocation BIRCH_ID = id("birch");
    public static final ResourceLocation JUNGLE_ID = id("jungle");
    public static final ResourceLocation ACACIA_ID = id("acacia");
    public static final ResourceLocation DARK_OAK_ID = id("dark_oak");
    public static final ResourceLocation MANGROVE_ID = id("mangrove");
    public static final ResourceLocation CHERRY_ID = id("cherry");
    public static final ResourceLocation BAMBOO_ID = id("bamboo");
    public static final ResourceLocation CRIMSON_ID = id("crimson");
    public static final ResourceLocation WARPED_ID = id("warped");

    public static final ToolMaterial FLINT = register(headMaterial(
            FLINT_ID, 0xFF5A5F66, 40, 4.5F, 1.5F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.of(Items.FLINT)
    ));

    public static final ToolMaterial STONE = register(headMaterial(
            STONE_ID, 0xFF8C8C8C, 20, 3.5F, 1.0F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.of(Items.COBBLESTONE)
    ));

    public static final ToolMaterial SANDSTONE = register(headMaterial(
            SANDSTONE_ID, 0xFFD9C79E, 20, 3.0F, 0.8F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.of(Items.SANDSTONE)
    ));

    public static final ToolMaterial COPPER = register(headMaterial(
            COPPER_ID, 0xFFB87333, 200, 5.0F, 2.0F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.of(Items.COPPER_INGOT)
    ));

    public static final ToolMaterial TIN = register(headMaterial(
            TIN_ID, 0xFF9AA0A6, 170, 4.0F, 1.0F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial BRONZE = register(headMaterial(
            BRONZE_ID, 0xFFCD7F32, 300, 6.0F, 2.5F,
            BlockTags.INCORRECT_FOR_IRON_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial IRON = register(headMaterial(
            IRON_ID, 0xFFD8D8D8, 250, 6.0F, 2.0F,
            BlockTags.INCORRECT_FOR_IRON_TOOL, () -> Ingredient.of(Items.IRON_INGOT)
    ));

    public static final ToolMaterial STEEL = register(headMaterial(
            STEEL_ID, 0xFF7A7F87, 450, 7.0F, 3.0F,
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial BRASS = register(headMaterial(
            BRASS_ID, 0xFFC9A227, 220, 5.5F, 1.5F,
            BlockTags.INCORRECT_FOR_IRON_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial SILVER = register(headMaterial(
            SILVER_ID, 0xFFC0C0C8, 180, 5.0F, 2.0F,
            BlockTags.INCORRECT_FOR_IRON_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial GOLD = register(headMaterial(
            GOLD_ID, 0xFFF2CC50, 60, 9.0F, 1.0F,
            BlockTags.INCORRECT_FOR_GOLD_TOOL, () -> Ingredient.of(Items.GOLD_INGOT)
    ));

    public static final ToolMaterial LEAD = register(headMaterial(
            LEAD_ID, 0xFF6E7B8B, 140, 4.0F, 1.0F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial NICKEL = register(headMaterial(
            NICKEL_ID, 0xFFA8B5A2, 280, 6.5F, 2.5F,
            BlockTags.INCORRECT_FOR_IRON_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial ZINC = register(headMaterial(
            ZINC_ID, 0xFFB6C0C9, 190, 5.0F, 1.5F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial ALUMINUM = register(headMaterial(
            ALUMINUM_ID, 0xFFCFD6DE, 240, 6.5F, 1.8F,
            BlockTags.INCORRECT_FOR_IRON_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial CHROMIUM = register(headMaterial(
            CHROMIUM_ID, 0xFFB5BFC7, 420, 7.2F, 2.8F,
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial TUNGSTEN = register(headMaterial(
            TUNGSTEN_ID, 0xFF4A4E54, 720, 8.5F, 3.5F,
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial MANGANESE = register(headMaterial(
            MANGANESE_ID, 0xFF8C8594, 340, 6.5F, 2.5F,
            BlockTags.INCORRECT_FOR_IRON_TOOL, () -> Ingredient.EMPTY
    ));

    public static final ToolMaterial TITANIUM = register(headMaterial(
            TITANIUM_ID, 0xFFA69CB5, 620, 8.0F, 3.2F,
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, () -> Ingredient.EMPTY
    ));

    // ---- strong alloys registered as blade materials (see AlloyMaterials for the full alloy list) ----
    public static final ToolMaterial TIN_BRONZE = alloyMaterial(AlloyMaterials.TIN_BRONZE);
    public static final ToolMaterial ALUMINUM_BRONZE = alloyMaterial(AlloyMaterials.ALUMINUM_BRONZE);
    public static final ToolMaterial CAST_IRON = alloyMaterial(AlloyMaterials.CAST_IRON);
    public static final ToolMaterial CARBON_STEEL = alloyMaterial(AlloyMaterials.CARBON_STEEL);
    public static final ToolMaterial STAINLESS_STEEL_304 = alloyMaterial(AlloyMaterials.STAINLESS_STEEL_304);
    public static final ToolMaterial HADFIELD_STEEL = alloyMaterial(AlloyMaterials.HADFIELD_STEEL);
    public static final ToolMaterial HSS_M2 = alloyMaterial(AlloyMaterials.HSS_M2);
    public static final ToolMaterial CHROMOLY_4140 = alloyMaterial(AlloyMaterials.CHROMOLY_4140);
    public static final ToolMaterial DURALUMIN = alloyMaterial(AlloyMaterials.DURALUMIN);
    public static final ToolMaterial AL7075 = alloyMaterial(AlloyMaterials.AL7075);
    public static final ToolMaterial TI6AL4V = alloyMaterial(AlloyMaterials.TI6AL4V);
    public static final ToolMaterial NICHROME = alloyMaterial(AlloyMaterials.NICHROME);
    public static final ToolMaterial TUNGSTEN_COPPER = alloyMaterial(AlloyMaterials.TUNGSTEN_COPPER);
    public static final ToolMaterial TUNGSTEN_CARBIDE = alloyMaterial(AlloyMaterials.TUNGSTEN_CARBIDE);
    public static final ToolMaterial INCONEL_718 = alloyMaterial(AlloyMaterials.INCONEL_718);
    public static final ToolMaterial SHAPE_MEMORY_ALLOY = alloyMaterial(AlloyMaterials.SHAPE_MEMORY_ALLOY);
    public static final ToolMaterial MAGNETIC_ALLOY = alloyMaterial(AlloyMaterials.MAGNETIC_ALLOY);
    public static final ToolMaterial SUPERCONDUCTING_ALLOY = alloyMaterial(AlloyMaterials.SUPERCONDUCTING_ALLOY);

    public static final ToolMaterial SOFT_BRANCH = register(handleMaterial(
            SOFT_BRANCH_ID, 0xFF9C8B5A, 0.95F, 1.0F, 0.1F,
            () -> Ingredient.of(GrittyItems.SOFT_BRANCH.get())
    ));

    public static final ToolMaterial OAK = register(handleMaterial(
            OAK_ID, 0xFFB8945F, 1.0F, 1.0F, 0.0F, () -> Ingredient.of(Items.OAK_PLANKS)));

    public static final ToolMaterial SPRUCE = register(handleMaterial(
            SPRUCE_ID, 0xFF6F5337, 1.05F, 1.0F, 0.0F, () -> Ingredient.of(Items.SPRUCE_PLANKS)));

    public static final ToolMaterial BIRCH = register(handleMaterial(
            BIRCH_ID, 0xFFD8C99A, 1.0F, 1.05F, 0.0F, () -> Ingredient.of(Items.BIRCH_PLANKS)));

    public static final ToolMaterial JUNGLE = register(handleMaterial(
            JUNGLE_ID, 0xFF9C6B3E, 1.0F, 1.0F, 0.1F, () -> Ingredient.of(Items.JUNGLE_PLANKS)));

    public static final ToolMaterial ACACIA = register(handleMaterial(
            ACACIA_ID, 0xFFBA6337, 0.95F, 1.05F, 0.1F, () -> Ingredient.of(Items.ACACIA_PLANKS)));

    public static final ToolMaterial DARK_OAK = register(handleMaterial(
            DARK_OAK_ID, 0xFF4A3520, 1.1F, 0.98F, -0.05F, () -> Ingredient.of(Items.DARK_OAK_PLANKS)));

    public static final ToolMaterial MANGROVE = register(handleMaterial(
            MANGROVE_ID, 0xFF7A4B3A, 1.0F, 1.02F, 0.0F, () -> Ingredient.of(Items.MANGROVE_PLANKS)));

    public static final ToolMaterial CHERRY = register(handleMaterial(
            CHERRY_ID, 0xFFD9A0A8, 0.98F, 1.02F, 0.08F, () -> Ingredient.of(Items.CHERRY_PLANKS)));

    public static final ToolMaterial BAMBOO = register(handleMaterial(
            BAMBOO_ID, 0xFFB5C05A, 0.9F, 1.08F, 0.12F, () -> Ingredient.of(Items.BAMBOO_PLANKS)));

    public static final ToolMaterial CRIMSON = register(handleMaterial(
            CRIMSON_ID, 0xFF8A3A5A, 1.05F, 1.0F, 0.0F, () -> Ingredient.of(Items.CRIMSON_PLANKS)));

    public static final ToolMaterial WARPED = register(handleMaterial(
            WARPED_ID, 0xFF2E7A6B, 1.05F, 1.0F, 0.0F, () -> Ingredient.of(Items.WARPED_PLANKS)));

    public static final ToolMaterial GRASS_ROPE = register(new ToolMaterial(
            GRASS_ROPE_ID,
            0xFF8B9B4E,
            Set.of(ToolPartType.BINDING),
            0,
            1.05F,
            12,
            0.0F,
            1.0F,
            0.0F,
            0.0F,
            null,
            () -> Ingredient.of(GrittyItems.GRASS_ROPE.get())
    ));

    private ToolMaterials() {
    }

    private static ToolMaterial alloyMaterial(AlloyMaterial alloy) {
        return register(headMaterial(
                alloy.id(),
                alloy.color(),
                alloy.durability(),
                alloy.miningSpeed(),
                alloy.attackDamage(),
                alloy.incorrectBlocksForDrops(),
                () -> Ingredient.of(AlloyCatalog.ingot(alloy.path()).get())
        ));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, path);
    }

    private static ToolMaterial headMaterial(ResourceLocation id, int color, int durability, float miningSpeed,
                                             float attackDamage, TagKey<Block> incorrect,
                                             Supplier<Ingredient> repair) {
        return new ToolMaterial(
                id,
                color,
                Set.of(ToolPartType.HEAD),
                durability,
                1.0F,
                0,
                miningSpeed,
                1.0F,
                attackDamage,
                0.0F,
                incorrect,
                repair
        );
    }

    private static ToolMaterial handleMaterial(ResourceLocation id, int color, float durabilityMultiplier,
                                               float speedMultiplier, float attackSpeedBonus,
                                               Supplier<Ingredient> repair) {
        return new ToolMaterial(
                id,
                color,
                Set.of(ToolPartType.HANDLE),
                0,
                durabilityMultiplier,
                0,
                0.0F,
                speedMultiplier,
                0.0F,
                attackSpeedBonus,
                null,
                repair
        );
    }

    public static ToolMaterial register(ToolMaterial material) {
        MATERIALS.put(material.id(), material);
        return material;
    }

    public static ToolMaterial get(ResourceLocation id) {
        return id == null ? null : MATERIALS.get(id);
    }

    public static boolean isRegistered(ResourceLocation id) {
        return id != null && MATERIALS.containsKey(id);
    }

    public static Collection<ToolMaterial> all() {
        return Collections.unmodifiableCollection(MATERIALS.values());
    }

    public static ToolMaterial getDefault(ToolPartType partType) {
        return switch (partType) {
            case HEAD -> FLINT;
            case HANDLE -> SOFT_BRANCH;
            case BINDING -> GRASS_ROPE;
        };
    }

    public static ToolMaterial getOrDefault(ResourceLocation id, ToolPartType partType) {
        if (id != null) {
            ToolMaterial material = MATERIALS.get(id);
            if (material != null && material.supports(partType)) {
                return material;
            }
        }
        return getDefault(partType);
    }
}
