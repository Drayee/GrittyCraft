package com.grittycraft.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers all 10 crushed rock blocks ({@code crushed_*}) and their 10 matching
 * pebble items ({@code *_pebble}) supplied by the art assets.
 */
public final class StoneCatalog {
    public record RockEntry(
            String id,
            DeferredHolder<Block, Block> crushedBlock,
            DeferredHolder<Item, Item> crushedItem,
            DeferredHolder<Item, Item> pebbleItem
    ) {
    }

    private static final Map<String, RockEntry> ROCKS = new LinkedHashMap<>();
    private static final List<DeferredHolder<Item, Item>> ALL_ITEMS = new ArrayList<>();

    static {
        reg("stone", MapColor.STONE);
        reg("granite", MapColor.DIRT);
        reg("diorite", MapColor.QUARTZ);
        reg("andesite", MapColor.STONE);
        reg("deepslate", MapColor.DEEPSLATE);
        reg("basalt", MapColor.COLOR_BLACK);
        reg("blackstone", MapColor.COLOR_BLACK);
        reg("sandstone", MapColor.SAND);
        reg("red_sandstone", MapColor.COLOR_ORANGE);
        reg("netherrack", MapColor.NETHER);
    }

    private StoneCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static void reg(String rockId, MapColor color) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                "crushed_" + rockId,
                () -> new Block(BlockBehaviour.Properties.of()
                        .mapColor(color)
                        .sound(SoundType.GRAVEL)
                        .strength(1.2F, 1.5F))
        );
        DeferredHolder<Item, Item> blockItem = GrittyItems.ITEMS.register(
                "crushed_" + rockId,
                () -> new BlockItem(block.get(), new Item.Properties())
        );
        DeferredHolder<Item, Item> pebble = GrittyItems.ITEMS.register(
                rockId + "_pebble",
                () -> new Item(new Item.Properties())
        );
        ROCKS.put(rockId, new RockEntry(rockId, block, blockItem, pebble));
        ALL_ITEMS.add(blockItem);
        ALL_ITEMS.add(pebble);
    }

    public static List<DeferredHolder<Item, Item>> allItems() {
        return Collections.unmodifiableList(ALL_ITEMS);
    }

    public static Map<String, RockEntry> allRocks() {
        return Collections.unmodifiableMap(ROCKS);
    }
}
