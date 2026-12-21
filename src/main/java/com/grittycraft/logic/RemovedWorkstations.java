package com.grittycraft.logic;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Set;

public final class RemovedWorkstations {
    private static final String MINECRAFT = "minecraft";
    private static final Set<String> DISABLED_BLOCK_IDS = Set.of(
            "crafting_table",
            "furnace",
            "blast_furnace",
            "smoker",
            "anvil",
            "chipped_anvil",
            "damaged_anvil",
            "smithing_table",
            "stonecutter",
            "loom",
            "fletching_table",
            "cartography_table",
            "grindstone",
            "enchanting_table",
            "brewing_stand"
    );

    private RemovedWorkstations() {
    }

    public static boolean isDisabledBlock(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return id != null && MINECRAFT.equals(id.getNamespace()) && DISABLED_BLOCK_IDS.contains(id.getPath());
    }

    public static boolean isDisabledItem(Item item) {
        return item instanceof BlockItem blockItem && isDisabledBlock(blockItem.getBlock());
    }

    public static boolean isDisabledLootTable(ResourceLocation name) {
        return MINECRAFT.equals(name.getNamespace())
                && name.getPath().startsWith("blocks/")
                && DISABLED_BLOCK_IDS.contains(name.getPath().substring("blocks/".length()));
    }
}
