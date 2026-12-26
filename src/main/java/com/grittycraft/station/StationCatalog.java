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
    public static final DeferredHolder<Block, Block> MUD_BRICK_FURNACE = registerFurnace(SimpleFurnaceType.MUD_BRICK, MapColor.TERRACOTTA_LIGHT_GRAY, SoundType.STONE, 2.5F);
    public static final DeferredHolder<Block, Block> STONE_BRICK_FURNACE = registerFurnace(SimpleFurnaceType.STONE_BRICK, MapColor.STONE, SoundType.STONE, 3.0F);
    public static final DeferredHolder<Block, Block> SANDSTONE_BRICK_FURNACE = registerFurnace(SimpleFurnaceType.SANDSTONE_BRICK, MapColor.SAND, SoundType.STONE, 2.5F);
    public static final DeferredHolder<Block, Block> BRICK_FURNACE = registerFurnace(SimpleFurnaceType.BRICK, MapColor.COLOR_RED, SoundType.STONE, 3.0F);
    public static final DeferredHolder<Block, Block> OBSIDIAN_FURNACE = registerFurnace(SimpleFurnaceType.OBSIDIAN, MapColor.COLOR_BLACK, SoundType.STONE, 6.0F);
    public static final DeferredHolder<Block, Block> BASALT_FURNACE = registerFurnace(SimpleFurnaceType.BASALT, MapColor.COLOR_BLACK, SoundType.BASALT, 4.0F);
    public static final DeferredHolder<Block, Block> TIN_FURNACE = registerFurnace(SimpleFurnaceType.TIN, MapColor.TERRACOTTA_WHITE, SoundType.METAL, 3.5F);
    public static final DeferredHolder<Block, Block> LEAD_FURNACE = registerFurnace(SimpleFurnaceType.LEAD, MapColor.COLOR_GRAY, SoundType.METAL, 4.0F);
    public static final DeferredHolder<Block, Block> COPPER_FURNACE = registerFurnace(SimpleFurnaceType.COPPER, MapColor.COLOR_ORANGE, SoundType.COPPER, 4.0F);
    public static final DeferredHolder<Block, Block> BRASS_FURNACE = registerFurnace(SimpleFurnaceType.BRASS, MapColor.GOLD, SoundType.METAL, 4.2F);
    public static final DeferredHolder<Block, Block> BRONZE_FURNACE = registerFurnace(SimpleFurnaceType.BRONZE, MapColor.TERRACOTTA_ORANGE, SoundType.METAL, 4.5F);
    public static final DeferredHolder<Block, Block> ALUMINUM_FURNACE = registerFurnace(SimpleFurnaceType.ALUMINUM, MapColor.SNOW, SoundType.METAL, 4.5F);
    public static final DeferredHolder<Block, Block> IRON_FURNACE = registerFurnace(SimpleFurnaceType.IRON, MapColor.METAL, SoundType.METAL, 5.0F);
    public static final DeferredHolder<Block, Block> NICKEL_FURNACE = registerFurnace(SimpleFurnaceType.NICKEL, MapColor.QUARTZ, SoundType.METAL, 5.0F);
    public static final DeferredHolder<Block, Block> STEEL_FURNACE = registerFurnace(SimpleFurnaceType.STEEL, MapColor.METAL, SoundType.NETHERITE_BLOCK, 5.5F);
    public static final DeferredHolder<Block, Block> STAINLESS_STEEL_FURNACE = registerFurnace(SimpleFurnaceType.STAINLESS_STEEL, MapColor.METAL, SoundType.NETHERITE_BLOCK, 6.0F);
    public static final DeferredHolder<Block, Block> TITANIUM_FURNACE = registerFurnace(SimpleFurnaceType.TITANIUM, MapColor.COLOR_LIGHT_GRAY, SoundType.NETHERITE_BLOCK, 7.0F);
    public static final DeferredHolder<Block, Block> TUNGSTEN_STEEL_FURNACE = registerFurnace(SimpleFurnaceType.TUNGSTEN_STEEL, MapColor.COLOR_BLACK, SoundType.NETHERITE_BLOCK, 8.5F);

    // --- Multiblock controllers (A1 real 3x3x3 / 3x3x4 multiblocks) ---
    public static final DeferredHolder<Block, Block> COKE_OVEN_CONTROLLER = registerController("coke_oven_controller", MapColor.COLOR_RED, SoundType.STONE, 4.0F);
    public static final DeferredHolder<Block, Block> BLAST_FURNACE_CONTROLLER = registerController("blast_furnace_controller", MapColor.TERRACOTTA_ORANGE, SoundType.METAL, 5.0F);

    // --- Utility non-full stations ---
    public static final DeferredHolder<Block, Block> CHOPPING_BLOCK = registerChoppingBlock();
    public static final DeferredHolder<Block, Block> MEAT_RACK = registerMeatRack();
    public static final DeferredHolder<Block, Block> TOOL_RACK = register("tool_rack", ShapedStationBlock.StationShape.TOOL_RACK_NORTH, MapColor.WOOD, SoundType.WOOD, 1.5F);

    private StationCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static DeferredHolder<Block, Block> registerChoppingBlock() {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                "chopping_block",
                () -> new ChoppingBlock(
                        BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.0F)
                )
        );
        GrittyItems.ITEMS.register("chopping_block", () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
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
                        BlockBehaviour.Properties.of()
                                .mapColor(color)
                                .sound(sound)
                                .strength(strength)
                                .dynamicShape()
                                .isSuffocating((state, level, pos) -> false)
                                .isViewBlocking((state, level, pos) -> false)
                )
        );
        GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static DeferredHolder<Block, Block> registerFurnace(SimpleFurnaceType type, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                type.id,
                () -> new SimpleFurnaceBlock(
                        type,
                        BlockBehaviour.Properties.of()
                                .mapColor(color)
                                .sound(sound)
                                .strength(strength)
                                .lightLevel(state -> state.getValue(SimpleFurnaceBlock.LIT) ? 13 : 0)
                )
        );
        GrittyItems.ITEMS.register(type.id, () -> new BlockItem(block.get(), new Item.Properties()));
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
