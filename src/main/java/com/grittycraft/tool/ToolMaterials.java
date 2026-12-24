package com.grittycraft.tool;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Code-registered tool materials. Any material supporting {@link ToolPartType#HEAD} can be used
 * for blades (see {@link Blades}) and therefore for modular tools.
 */
public final class ToolMaterials {
    private static final Map<ResourceLocation, ToolMaterial> MATERIALS = new LinkedHashMap<>();

    public static final ResourceLocation FLINT_ID = id("flint");
    public static final ResourceLocation BRANCH_ID = id("branch");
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

    public static final ToolMaterial FLINT = register(headMaterial(
            FLINT_ID, 0xFF5A5F66, 160, 4.5F, 1.5F,
            BlockTags.INCORRECT_FOR_STONE_TOOL, () -> Ingredient.of(Items.FLINT)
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

    public static final ToolMaterial BRANCH = register(new ToolMaterial(
            BRANCH_ID,
            0xFF8A6239,
            Set.of(ToolPartType.HANDLE),
            0,
            1.0F,
            0,
            0.0F,
            1.0F,
            0.0F,
            0.0F,
            null,
            () -> Ingredient.of(GrittyItems.BRANCH.get())
    ));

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

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, path);
    }

    private static ToolMaterial headMaterial(ResourceLocation id, int color, int durability, float miningSpeed,
                                             float attackDamage, net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> incorrect,
                                             java.util.function.Supplier<Ingredient> repair) {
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
            case HANDLE -> BRANCH;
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
