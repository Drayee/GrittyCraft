package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class GrittyTags {
    public static final TagKey<Block> GRINDABLE_BLOCKS = TagKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "grindable")
    );

    public static final TagKey<Item> GRINDING_MATERIALS = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "grinding_materials")
    );

    public static final TagKey<Item> FLINT_LIKE = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "flint_like")
    );

    private GrittyTags() {
    }
}
