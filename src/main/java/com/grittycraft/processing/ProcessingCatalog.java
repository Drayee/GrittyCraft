package com.grittycraft.processing;

import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Registers processing stations (mortar, quern, sieve, hand sieve) and all 17 ore vein blocks.
 */
public final class ProcessingCatalog {
    private static final VoxelShape MORTAR_SHAPE = Shapes.or(
            Block.box(4, 0, 4, 12, 2, 12),
            Block.box(3, 2, 3, 13, 7, 13)
    );
    private static final VoxelShape QUERN_SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 5, 15),
            Block.box(2, 5, 2, 14, 10, 14),
            Block.box(11.5, 10, 3, 13, 15.5, 4.5)
    );

    public static final DeferredHolder<Block, Block> MORTAR = registerShaped(
            "mortar", MORTAR_SHAPE, MapColor.STONE, SoundType.STONE, 2.0F
    );
    public static final DeferredHolder<Block, Block> QUERN = registerShaped(
            "quern", QUERN_SHAPE, MapColor.STONE, SoundType.STONE, 3.0F
    );
    public static final DeferredHolder<Block, Block> SIEVE = registerBlock(
            "sieve",
            () -> new SieveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(1.8F))
    );

    public static final DeferredHolder<Item, Item> HAND_SIEVE = GrittyItems.ITEMS.register(
            "hand_sieve",
            () -> new Item(new Item.Properties().stacksTo(1).durability(96))
    );

    /** 5 interchangeable sieve mesh items matching textures/block/mesh/*.png. */
    public static final List<String> MESH_IDS = List.of("grass", "silk", "copper", "iron", "alloy");
    public static final DeferredHolder<Item, Item> GRASS_MESH = registerMesh("grass_mesh");
    public static final DeferredHolder<Item, Item> SILK_MESH = registerMesh("silk_mesh");
    public static final DeferredHolder<Item, Item> COPPER_MESH = registerMesh("copper_mesh");
    public static final DeferredHolder<Item, Item> IRON_MESH = registerMesh("iron_mesh");
    public static final DeferredHolder<Item, Item> ALLOY_MESH = registerMesh("alloy_mesh");

    private static DeferredHolder<Item, Item> registerMesh(String id) {
        return GrittyItems.ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    /** All 20 ore vein texture IDs supplied by the art agent. */
    public static final List<String> ORE_VEIN_IDS = List.of(
            "argentite",
            "bauxite",
            "bituminous_coal",
            "calcite",
            "cassiterite",
            "chalcocite",
            "chalcopyrite",
            "chromite",
            "galena",
            "halite",
            "hematite",
            "ilmenite",
            "limonite",
            "magnetite",
            "malachite",
            "native_sulfur",
            "pentlandite",
            "pyrolusite",
            "sphalerite",
            "wolframite"
    );

    static {
        for (String oreId : ORE_VEIN_IDS) {
            registerBlock(
                    oreId + "_ore",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .sound(SoundType.STONE)
                            .strength(3.0F, 3.0F)
                            .requiresCorrectToolForDrops())
            );
            GrittyItems.ITEMS.register("raw_" + oreId, () -> new Item(new Item.Properties()));
            GrittyItems.ITEMS.register(oreId + "_shard", () -> new Item(new Item.Properties()));
        }
    }

    private ProcessingCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static DeferredHolder<Block, Block> registerShaped(String name, VoxelShape shape, MapColor color, SoundType sound, float strength) {
        return registerBlock(name, () -> new Block(BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength).noOcclusion()) {
            @Override
            public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
                return shape;
            }
        });
    }

    private static DeferredHolder<Block, Block> registerBlock(String name, java.util.function.Supplier<Block> factory) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(name, factory);
        GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
