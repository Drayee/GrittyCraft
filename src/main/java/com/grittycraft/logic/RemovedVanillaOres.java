package com.grittycraft.logic;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Set;

/**
 * Disables vanilla iron and copper ore generation, drops, and creative tab entries
 * so players progress through GrittyCraft's realistic ore veins (hematite, magnetite,
 * limonite, chalcopyrite, chalcocite, malachite, etc.).
 *
 * Note: Vanilla Minecraft 1.21.1 has no silver ore; gold ore is left intact unless
 * explicitly requested.
 */
public final class RemovedVanillaOres {
    private static final String MINECRAFT = "minecraft";

    private static final Set<String> DISABLED_BLOCK_IDS = Set.of(
            "iron_ore",
            "deepslate_iron_ore",
            "copper_ore",
            "deepslate_copper_ore",
            "raw_iron_block",
            "raw_copper_block"
    );

    private static final Set<String> DISABLED_ITEM_IDS = Set.of(
            "iron_ore",
            "deepslate_iron_ore",
            "copper_ore",
            "deepslate_copper_ore",
            "raw_iron",
            "raw_iron_block",
            "raw_copper",
            "raw_copper_block"
    );

    private RemovedVanillaOres() {
    }

    public static boolean isDisabledBlock(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return id != null && MINECRAFT.equals(id.getNamespace()) && DISABLED_BLOCK_IDS.contains(id.getPath());
    }

    public static boolean isDisabledItem(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id != null && MINECRAFT.equals(id.getNamespace()) && DISABLED_ITEM_IDS.contains(id.getPath());
    }

    public static boolean isDisabledLootTable(ResourceLocation name) {
        return MINECRAFT.equals(name.getNamespace())
                && name.getPath().startsWith("blocks/")
                && DISABLED_BLOCK_IDS.contains(name.getPath().substring("blocks/".length()));
    }
}
