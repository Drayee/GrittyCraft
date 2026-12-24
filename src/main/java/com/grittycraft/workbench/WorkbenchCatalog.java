package com.grittycraft.workbench;

import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data-like catalog of all tiered GrittyCraft workbenches.
 * Adding a new wood, stone, brick, or metal workbench is a single line here.
 */
public final class WorkbenchCatalog {
    private static final List<DeferredHolder<Block, Block>> ALL_BLOCKS = new ArrayList<>();
    private static final List<DeferredHolder<Item, Item>> ALL_ITEMS = new ArrayList<>();

    // --- Tier 1: Mound (土堆型，泥土工作台已由 GrittyBlocks.DIRT_WORKBENCH 注册) ---
    public static final DeferredHolder<Block, Block> SAND_WORKBENCH = register("sand_workbench", WorkbenchArchetype.MOUND, MapColor.SAND, SoundType.SAND, 0.7F);
    public static final DeferredHolder<Block, Block> RED_SAND_WORKBENCH = register("red_sand_workbench", WorkbenchArchetype.MOUND, MapColor.COLOR_ORANGE, SoundType.SAND, 0.7F);
    public static final DeferredHolder<Block, Block> CLAY_WORKBENCH = register("clay_workbench", WorkbenchArchetype.MOUND, MapColor.CLAY, SoundType.GRAVEL, 0.9F);

    // --- Tier 2: Wooden Tables (木桌型，按纹理解耦) ---
    public static final DeferredHolder<Block, Block> OAK_WORKBENCH = registerWood("oak_workbench", MapColor.WOOD);
    public static final DeferredHolder<Block, Block> SPRUCE_WORKBENCH = registerWood("spruce_workbench", MapColor.PODZOL);
    public static final DeferredHolder<Block, Block> BIRCH_WORKBENCH = registerWood("birch_workbench", MapColor.SAND);
    public static final DeferredHolder<Block, Block> JUNGLE_WORKBENCH = registerWood("jungle_workbench", MapColor.DIRT);
    public static final DeferredHolder<Block, Block> ACACIA_WORKBENCH = registerWood("acacia_workbench", MapColor.COLOR_ORANGE);
    public static final DeferredHolder<Block, Block> DARK_OAK_WORKBENCH = registerWood("dark_oak_workbench", MapColor.COLOR_BROWN);
    public static final DeferredHolder<Block, Block> MANGROVE_WORKBENCH = registerWood("mangrove_workbench", MapColor.COLOR_RED);
    public static final DeferredHolder<Block, Block> CHERRY_WORKBENCH = registerWood("cherry_workbench", MapColor.TERRACOTTA_WHITE);
    public static final DeferredHolder<Block, Block> BAMBOO_WORKBENCH = registerWood("bamboo_workbench", MapColor.COLOR_YELLOW);
    public static final DeferredHolder<Block, Block> CRIMSON_WORKBENCH = registerWood("crimson_workbench", MapColor.CRIMSON_STEM);
    public static final DeferredHolder<Block, Block> WARPED_WORKBENCH = registerWood("warped_workbench", MapColor.WARPED_STEM);

    // --- Tier 3: Rugged Stone & Brick Smithing Stations ---
    public static final DeferredHolder<Block, Block> STONE_WORKBENCH = registerStone("stone_workbench", MapColor.STONE);
    public static final DeferredHolder<Block, Block> COBBLESTONE_WORKBENCH = registerStone("cobblestone_workbench", MapColor.STONE);
    public static final DeferredHolder<Block, Block> GRANITE_WORKBENCH = registerStone("granite_workbench", MapColor.DIRT);
    public static final DeferredHolder<Block, Block> DIORITE_WORKBENCH = registerStone("diorite_workbench", MapColor.QUARTZ);
    public static final DeferredHolder<Block, Block> ANDESITE_WORKBENCH = registerStone("andesite_workbench", MapColor.STONE);
    public static final DeferredHolder<Block, Block> DEEPSLATE_WORKBENCH = registerStone("deepslate_workbench", MapColor.DEEPSLATE);
    public static final DeferredHolder<Block, Block> BLACKSTONE_WORKBENCH = registerStone("blackstone_workbench", MapColor.COLOR_BLACK);
    public static final DeferredHolder<Block, Block> BASALT_WORKBENCH = registerStone("basalt_workbench", MapColor.COLOR_BLACK);

    public static final DeferredHolder<Block, Block> STONE_BRICK_WORKBENCH = registerStone("stone_brick_workbench", MapColor.STONE);
    public static final DeferredHolder<Block, Block> SANDSTONE_BRICK_WORKBENCH = registerStone("sandstone_brick_workbench", MapColor.SAND);
    public static final DeferredHolder<Block, Block> RED_SANDSTONE_BRICK_WORKBENCH = registerStone("red_sandstone_brick_workbench", MapColor.COLOR_ORANGE);
    public static final DeferredHolder<Block, Block> MUD_BRICK_WORKBENCH = registerStone("mud_brick_workbench", MapColor.TERRACOTTA_LIGHT_GRAY);
    public static final DeferredHolder<Block, Block> BRICK_WORKBENCH = registerStone("brick_workbench", MapColor.COLOR_RED);
    public static final DeferredHolder<Block, Block> NETHER_BRICK_WORKBENCH = registerStone("nether_brick_workbench", MapColor.NETHER);
    public static final DeferredHolder<Block, Block> DEEPSLATE_BRICK_WORKBENCH = registerStone("deepslate_brick_workbench", MapColor.DEEPSLATE);
    public static final DeferredHolder<Block, Block> DIORITE_BRICK_WORKBENCH = registerStone("diorite_brick_workbench", MapColor.QUARTZ);

    // --- Tier 4: Basic Metal Machine Benches (预留电力接口) ---
    public static final DeferredHolder<Block, Block> COPPER_WORKBENCH = registerMetal("copper_workbench", MapColor.COLOR_ORANGE);
    public static final DeferredHolder<Block, Block> TIN_WORKBENCH = registerMetal("tin_workbench", MapColor.METAL);
    public static final DeferredHolder<Block, Block> BRONZE_WORKBENCH = registerMetal("bronze_workbench", MapColor.TERRACOTTA_ORANGE);
    public static final DeferredHolder<Block, Block> IRON_WORKBENCH = registerMetal("iron_workbench", MapColor.METAL);
    public static final DeferredHolder<Block, Block> STEEL_WORKBENCH = registerMetal("steel_workbench", MapColor.COLOR_GRAY);
    public static final DeferredHolder<Block, Block> BRASS_WORKBENCH = registerMetal("brass_workbench", MapColor.GOLD);
    public static final DeferredHolder<Block, Block> SILVER_WORKBENCH = registerMetal("silver_workbench", MapColor.SNOW);
    public static final DeferredHolder<Block, Block> GOLD_WORKBENCH = registerMetal("gold_workbench", MapColor.GOLD);
    public static final DeferredHolder<Block, Block> LEAD_WORKBENCH = registerMetal("lead_workbench", MapColor.COLOR_BLUE);
    public static final DeferredHolder<Block, Block> NICKEL_WORKBENCH = registerMetal("nickel_workbench", MapColor.METAL);

    // --- Tier 5: Alloy Multi-Function Machine Bench (带 FE 电力接口与自动化接口) ---
    public static final DeferredHolder<Block, Block> ALLOY_WORKBENCH = registerAlloy(
            "alloy_workbench", MapColor.COLOR_GRAY, SoundType.NETHERITE_BLOCK, 5.0F
    );

    private WorkbenchCatalog() {
    }

    public static void init() {
        // Trigger static field initialization.
    }

    public static List<DeferredHolder<Block, Block>> allBlocks() {
        return Collections.unmodifiableList(ALL_BLOCKS);
    }

    public static List<DeferredHolder<Item, Item>> allItems() {
        return Collections.unmodifiableList(ALL_ITEMS);
    }

    private static DeferredHolder<Block, Block> registerAlloy(String name, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new AlloyWorkbenchBlock(
                        BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength)
                )
        );
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(
                name,
                () -> new BlockItem(block.get(), new Item.Properties())
        );
        ALL_BLOCKS.add(block);
        ALL_ITEMS.add(item);
        return block;
    }

    private static DeferredHolder<Block, Block> registerWood(String name, MapColor color) {
        return register(name, WorkbenchArchetype.TABLE, color, SoundType.WOOD, 1.8F);
    }

    private static DeferredHolder<Block, Block> registerStone(String name, MapColor color) {
        return register(name, WorkbenchArchetype.SMITH_STATION, color, SoundType.STONE, 2.5F);
    }

    private static DeferredHolder<Block, Block> registerMetal(String name, MapColor color) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new AlloyWorkbenchBlock(
                        WorkbenchArchetype.BASIC_MACHINE,
                        BlockBehaviour.Properties.of().mapColor(color).sound(SoundType.METAL).strength(3.8F)
                )
        );
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(
                name,
                () -> new BlockItem(block.get(), new Item.Properties())
        );
        ALL_BLOCKS.add(block);
        ALL_ITEMS.add(item);
        return block;
    }

    private static DeferredHolder<Block, Block> register(String name, WorkbenchArchetype archetype, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new WorkbenchStationBlock(
                        archetype,
                        BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength)
                )
        );
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(
                name,
                () -> new BlockItem(block.get(), new Item.Properties())
        );
        ALL_BLOCKS.add(block);
        ALL_ITEMS.add(item);
        return block;
    }
}
