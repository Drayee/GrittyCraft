package com.grittycraft.multiblock;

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
 * Registers all multiblock structural blocks, ports, hatches, controllers,
 * and 4 showcase/blueprint blocks referencing assets/grittycraft/models/block/multiblock/*.json.
 */
public final class MultiblockCatalog {
    private static final List<DeferredHolder<Item, Item>> ALL_ITEMS = new ArrayList<>();

    // --- Multiblock assembly / blueprint blocks (placing directly spawns & forms the structure) ---
    public static final DeferredHolder<Block, Block> BRICK_KILN = regAssembly("brick_kiln", "brick_kiln", MapColor.COLOR_RED, SoundType.STONE, 3.5F);
    public static final DeferredHolder<Block, Block> COKE_OVEN = regAssembly("coke_oven", "coke_oven", MapColor.COLOR_RED, SoundType.STONE, 4.0F);
    public static final DeferredHolder<Block, Block> OBSIDIAN_BASALT_FURNACE = regAssembly("obsidian_basalt_furnace", "obsidian_basalt_furnace", MapColor.COLOR_BLACK, SoundType.BASALT, 5.0F);
    public static final DeferredHolder<Block, Block> BLAST_FURNACE_ASSEMBLY = regAssembly("blast_furnace_assembly", "blast_furnace", MapColor.TERRACOTTA_ORANGE, SoundType.STONE, 4.5F);
    public static final DeferredHolder<Block, Block> ADV_BLAST_FURNACE_ASSEMBLY = regAssembly("adv_blast_furnace_assembly", "adv_blast_furnace", MapColor.METAL, SoundType.NETHERITE_BLOCK, 5.5F);

    // --- Casings & structural blocks ---
    public static final DeferredHolder<Block, Block> KILN_BRICK = reg("kiln_brick", MapColor.COLOR_RED, SoundType.STONE, 3.0F, false);
    public static final DeferredHolder<Block, Block> COKE_OVEN_BRICK_BLOCK = reg("coke_oven_brick_block", MapColor.COLOR_BROWN, SoundType.STONE, 3.5F, false);
    public static final DeferredHolder<Block, Block> REFRACTORY_BRICK = reg("refractory_brick", MapColor.TERRACOTTA_ORANGE, SoundType.STONE, 4.0F, false);
    public static final DeferredHolder<Block, Block> ADVANCED_REFRACTORY_LINING = reg("advanced_refractory_lining", MapColor.COLOR_GRAY, SoundType.STONE, 5.0F, false);
    public static final DeferredHolder<Block, Block> OBSIDIAN_WALL = reg("obsidian_wall", MapColor.COLOR_BLACK, SoundType.STONE, 8.0F, false);
    public static final DeferredHolder<Block, Block> BASALT_CROWN = reg("basalt_crown", MapColor.COLOR_BLACK, SoundType.BASALT, 4.5F, false);
    public static final DeferredHolder<Block, Block> STAINLESS_CASING = reg("stainless_casing", MapColor.METAL, SoundType.METAL, 5.0F, false);
    public static final DeferredHolder<Block, Block> DARK_FRAME = reg("dark_frame", MapColor.COLOR_GRAY, SoundType.METAL, 4.5F, false);
    public static final DeferredHolder<Block, Block> IRON_STRAP = reg("iron_strap", MapColor.METAL, SoundType.METAL, 4.0F, false);
    public static final DeferredHolder<Block, Block> IRON_GRATE = reg("iron_grate", MapColor.METAL, SoundType.METAL, 3.5F, true);

    // --- 9 Functional ports, hatches, & advanced controller ---
    public static final DeferredHolder<Block, Block> ADVANCED_BLAST_FURNACE_CONTROLLER = regController("advanced_blast_furnace_controller", MapColor.METAL, SoundType.NETHERITE_BLOCK, 5.5F);
    public static final DeferredHolder<Block, Block> COPPER_PIPE = reg("copper_pipe", MapColor.COLOR_ORANGE, SoundType.COPPER, 3.5F, true);
    public static final DeferredHolder<Block, Block> GRAPHITE_ELECTRODE_MOUNT = reg("graphite_electrode_mount", MapColor.COLOR_BLACK, SoundType.METAL, 4.5F, false);
    public static final DeferredHolder<Block, Block> HV_POWER_PORT = regHatch("hv_power_port", MapColor.COLOR_YELLOW, SoundType.METAL, 5.0F);
    public static final DeferredHolder<Block, Block> ITEM_INPUT_HATCH = regHatch("item_input_hatch", MapColor.METAL, SoundType.METAL, 4.0F);
    public static final DeferredHolder<Block, Block> ITEM_OUTPUT_HATCH = regHatch("item_output_hatch", MapColor.METAL, SoundType.METAL, 4.0F);
    public static final DeferredHolder<Block, Block> TAP_HOLE = reg("tap_hole", MapColor.COLOR_ORANGE, SoundType.STONE, 4.0F, false);
    public static final DeferredHolder<Block, Block> TUYERE_PORT = reg("tuyere_port", MapColor.COLOR_GRAY, SoundType.METAL, 4.0F, false);
    public static final DeferredHolder<Block, Block> FIRE_EMBER = reg("fire_ember", MapColor.COLOR_ORANGE, SoundType.STONE, 2.5F, false);

    // --- Invisible proxy shell used when a multiblock is formed in A2 mode (not in creative tab) ---
    public static final DeferredHolder<Block, Block> MULTIBLOCK_SHELL = GrittyBlocks.BLOCKS.register(
            "multiblock_shell",
            () -> new MultiblockShellBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.NONE)
                            .sound(SoundType.STONE)
                            .strength(3.5F, 6.0F)
                            .noOcclusion()
                            .dynamicShape()
                            .isSuffocating((state, level, pos) -> false)
                            .isViewBlocking((state, level, pos) -> false)
            )
    );

    private MultiblockCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    public static List<DeferredHolder<Item, Item>> allItems() {
        return Collections.unmodifiableList(ALL_ITEMS);
    }

    private static DeferredHolder<Block, Block> regAssembly(String name, String patternId, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new MultiblockAssemblyBlock(
                        patternId,
                        BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength).noOcclusion()
                )
        );
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        ALL_ITEMS.add(item);
        return block;
    }

    private static DeferredHolder<Block, Block> regController(String name, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new MultiblockControllerBlock(
                        BlockBehaviour.Properties.of()
                                .mapColor(color)
                                .sound(sound)
                                .strength(strength)
                                .dynamicShape()
                                .isSuffocating((state, level, pos) -> false)
                                .isViewBlocking((state, level, pos) -> false)
                )
        );
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        ALL_ITEMS.add(item);
        return block;
    }

    private static DeferredHolder<Block, Block> regHatch(String name, MapColor color, SoundType sound, float strength) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> new HatchBlock(
                        BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength)
                )
        );
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        ALL_ITEMS.add(item);
        return block;
    }

    private static DeferredHolder<Block, Block> reg(String name, MapColor color, SoundType sound, float strength, boolean noOcclusion) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                name,
                () -> {
                    BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                            .mapColor(color)
                            .sound(sound)
                            .strength(strength);
                    if (noOcclusion) {
                        props = props.noOcclusion();
                    }
                    return new Block(props);
                }
        );
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        ALL_ITEMS.add(item);
        return block;
    }
}
