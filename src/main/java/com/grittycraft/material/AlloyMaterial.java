package com.grittycraft.material;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * A registered alloy material. Every alloy gets ingot / plate / powder / block items
 * (see {@link com.grittycraft.registry.AlloyCatalog}). Strong alloys are also registered
 * as blade tool materials in {@link com.grittycraft.tool.ToolMaterials}.
 */
public record AlloyMaterial(
        ResourceLocation id,
        int color,
        Category category,
        boolean strong,
        int durability,
        float miningSpeed,
        float attackDamage,
        MiningTier tier
) {
    public enum Category {
        COPPER("copper"),
        SOLDER("solder"),
        STEEL("steel"),
        LIGHT("light"),
        FUNCTIONAL("functional"),
        SUPERALLOY("superalloy");

        private final String key;

        Category(String key) {
            this.key = key;
        }

        public String key() {
            return this.key;
        }
    }

    public enum MiningTier {
        IRON,
        DIAMOND,
        NETHERITE
    }

    public String path() {
        return this.id.getPath();
    }

    public String translationKey() {
        return "alloy.grittycraft." + path();
    }

    public String fieldKey(String field) {
        return translationKey() + "." + field;
    }

    public Component name() {
        return Component.translatable(translationKey());
    }

    public Component categoryName() {
        return Component.translatable("alloy_category.grittycraft." + this.category.key());
    }

    public TagKey<Block> incorrectBlocksForDrops() {
        return switch (this.tier) {
            case IRON -> BlockTags.INCORRECT_FOR_IRON_TOOL;
            case DIAMOND -> BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
            case NETHERITE -> BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        };
    }
}
