package com.grittycraft.station;

import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Catalog for primitive non-full furnaces, utility stations, and multiblock controllers.
 */
public final class StationCatalog {
    // --- Single-block non-full primitive furnaces ---
    public static final DeferredHolder<Block, Block> MUD_BRICK_FURNACE = register("mud_brick_furnace", ShapedStationBlock.StationShape.FURNACE, MapColor.TERRACOTTA_LIGHT_GRAY, SoundType.STONE, 2.5F);
    public static final DeferredHolder<Block, Block> STONE_BRICK_FURNACE = register("stone_brick_furnace", ShapedStationBlock.StationShape.FURNACE, MapColor.STONE, SoundType.STONE, 3.0F);
    public static final DeferredHolder<Block, Block> SANDSTONE_BRICK_FURNACE = register("sandstone_brick_furnace", ShapedStationBlock.StationShape.FURNACE, MapColor.SAND, SoundType.STONE, 2.5F);
    public static final DeferredHolder<Block, Block> BRICK_FURNACE = register("brick_furnace", ShapedStationBlock.StationShape.FURNACE, MapColor.COLOR_RED, SoundType.STONE, 3.0F);
    public static final DeferredHolder<Block, Block> OBSIDIAN_FURNACE = register("obsidian_furnace", ShapedStationBlock.StationShape.FURNACE, MapColor.COLOR_BLACK, SoundType.STONE, 6.0F);
    public static final DeferredHolder<Block, Block> BASALT_FURNACE = register("basalt_furnace", ShapedStationBlock.StationShape.FURNACE, MapColor.COLOR_BLACK, SoundType.BASALT, 4.0F);

    // --- Multiblock controllers (A1 real 3x3x3 / 3x3x4 multiblocks) ---
    public static final DeferredHolder<Block, Block> COKE_OVEN_CONTROLLER = registerController("coke_oven_controller", MapColor.COLOR_RED, SoundType.STONE, 4.0F);
    public static final DeferredHolder<Block, Block> BLAST_FURNACE_CONTROLLER = registerController("blast_furnace_controller", MapColor.TERRACOTTA_ORANGE, SoundType.METAL, 5.0F);

    // --- Utility non-full stations ---
    public static final DeferredHolder<Block, Block> CHOPPING_BLOCK = register("chopping_block", ShapedStationBlock.StationShape.CHOPPING_BLOCK, MapColor.WOOD, SoundType.WOOD, 2.0F);
    public static final DeferredHolder<Block, Block> MEAT_RACK = registerMeatRack();
    public static final DeferredHolder<Block, Block> TOOL_RACK = register("tool_rack", ShapedStationBlock.StationShape.TOOL_RACK_NORTH, MapColor.WOOD, SoundType.WOOD, 1.5F);

    private StationCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static DeferredHolder<Block, Block> registerMeatRack() {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                "meat_rack",
                () -> new MeatRackBlock(
                        BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(1.5F)
                )
        );
        GrittyItems.ITEMS.register("meat_rack", () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static DeferredHolder<Block, Block> registerController(String name, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new com.grittycraft.multiblock.MultiblockControllerBlock(
                        BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength)
                )
        );
        GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static DeferredHolder<Block, Block> register(String name, ShapedStationBlock.StationShape shape, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new ShapedStationBlock(
                        shape,
                        BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength)
                )
        );
        GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
