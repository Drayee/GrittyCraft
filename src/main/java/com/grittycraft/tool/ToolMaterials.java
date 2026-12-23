package com.grittycraft.tool;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class ToolMaterials {
    public static final ResourceLocation FLINT_ID = ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "flint");
    public static final ResourceLocation BRANCH_ID = ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "branch");
    public static final ResourceLocation GRASS_ROPE_ID = ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "grass_rope");

    private static final Map<ResourceLocation, ToolMaterial> MATERIALS = new LinkedHashMap<>();

    public static final ToolMaterial FLINT = register(new ToolMaterial(
            FLINT_ID,
            0xFF5A5F66,
            Set.of(ToolPartType.HEAD),
            160,
            1.0F,
            0,
            4.5F,
            1.0F,
            1.5F,
            0.0F,
            BlockTags.INCORRECT_FOR_STONE_TOOL,
            () -> Ingredient.of(Items.FLINT)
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

    public static ToolMaterial register(ToolMaterial material) {
        MATERIALS.put(material.id(), material);
        return material;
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
