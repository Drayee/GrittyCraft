package com.grittycraft.processing;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
            () -> new HandSieveItem(new Item.Properties().stacksTo(1).durability(96))
    );

    /**
     * Sieve mesh tiers: 13 meshes in 4 levels. A recipe declares a minimum mesh level and a
     * sieve with a higher-level mesh can sift every lower-level recipe.
     * <ul>
     *   <li>Level 1: simple mesh</li>
     *   <li>Level 2: iron, copper, brass, tin bronze</li>
     *   <li>Level 3: cupronickel, aluminum bronze, high manganese steel (hadfield), nickel, titanium, tungsten</li>
     *   <li>Level 4: silicon carbide, chemical</li>
     * </ul>
     */
    public static final List<String> MESH_LEVEL_1 = List.of("simple_mesh");
    public static final List<String> MESH_LEVEL_2 = List.of("iron_mesh", "copper_mesh", "brass_mesh", "tin_bronze_mesh");
    public static final List<String> MESH_LEVEL_3 = List.of(
            "cupronickel_mesh", "aluminum_bronze_mesh", "hadfield_steel_mesh",
            "nickel_mesh", "titanium_mesh", "tungsten_mesh");
    public static final List<String> MESH_LEVEL_4 = List.of("silicon_carbide_mesh", "chemical_mesh");
    public static final List<String> MESH_IDS = List.of(
            "simple_mesh",
            "iron_mesh", "copper_mesh", "brass_mesh", "tin_bronze_mesh",
            "cupronickel_mesh", "aluminum_bronze_mesh", "hadfield_steel_mesh",
            "nickel_mesh", "titanium_mesh", "tungsten_mesh",
            "silicon_carbide_mesh", "chemical_mesh");

    private static final Map<String, DeferredHolder<Item, Item>> MESHES = new LinkedHashMap<>();
    private static final Map<String, Integer> MESH_LEVELS = new LinkedHashMap<>();

    static {
        for (String id : MESH_IDS) {
            int level = MESH_LEVEL_1.contains(id) ? 1
                    : MESH_LEVEL_2.contains(id) ? 2
                    : MESH_LEVEL_3.contains(id) ? 3 : 4;
            MESHES.put(id, registerMesh(id));
            MESH_LEVELS.put(id, level);
        }
    }

    private static DeferredHolder<Item, Item> registerMesh(String id) {
        return GrittyItems.ITEMS.register(id, () -> new MeshItem(id, new Item.Properties()));
    }

    public static DeferredHolder<Item, Item> mesh(String meshId) {
        return MESHES.get(meshId);
    }

    public static Item meshItem(String meshId) {
        return MESHES.get(meshId).get();
    }

    /** Mesh tier (1..4) for a GrittyCraft mesh item, otherwise 0. */
    public static int meshLevel(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!GrittyCraft.MODID.equals(id.getNamespace())) {
            return 0;
        }
        return MESH_LEVELS.getOrDefault(id.getPath(), 0);
    }

    public static List<String> meshIdsAtLeast(int minLevel) {
        List<String> ids = new ArrayList<>();
        for (String id : MESH_IDS) {
            if (MESH_LEVELS.get(id) >= minLevel) {
                ids.add(id);
            }
        }
        return ids;
    }

    public static List<Item> meshItemsAtLeast(int minLevel) {
        List<Item> items = new ArrayList<>();
        for (String id : meshIdsAtLeast(minLevel)) {
            items.add(meshItem(id));
        }
        return items;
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

    /** Ore ids that have no raw-ore drop (gems / non-metallic minerals): their veins use ore in the core too. */
    public static final List<String> NO_RAW_ORE_IDS = List.of(
            "bituminous_coal", "calcite", "halite", "native_sulfur"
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
            registerBlock(
                    "deepslate_" + oreId + "_ore",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .sound(SoundType.DEEPSLATE)
                            .strength(4.5F, 6.0F)
                            .requiresCorrectToolForDrops())
            );
            registerBlock(
                    "raw_" + oreId + "_block",
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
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
