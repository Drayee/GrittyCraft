package com.grittycraft.metallurgy;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers all external Tinkers'-style foundry blocks, pipes/channels, molds/casts,
 * and intermediate metallurgy items (coke, flux powder, slag, casting sand).
 */
public final class FoundryCatalog {
    private static final List<DeferredHolder<Item, Item>> ALL_ITEMS = new ArrayList<>();
    private static final Map<String, DeferredHolder<Item, Item>> CASTS = new LinkedHashMap<>();

    // --- 9 Foundry Devices & Pipes ---
    public static final DeferredHolder<Block, Block> FOUNDRY_FAUCET = regBlock("foundry_faucet",
            () -> new FoundryFaucetBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.STONE).strength(3.0F).noOcclusion()));

    public static final DeferredHolder<Block, Block> MOLTEN_CHANNEL = regBlock("molten_channel",
            () -> new MoltenChannelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.STONE).strength(3.0F).noOcclusion()));

    public static final DeferredHolder<Block, Block> MOLTEN_PIPE = regBlock("molten_pipe",
            () -> new MoltenPipeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).strength(3.2F).noOcclusion()));

    public static final DeferredHolder<Block, Block> MOLTEN_TANK = regBlock("molten_tank",
            () -> new MoltenTankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.GLASS).strength(3.0F).noOcclusion()
                    .lightLevel(state -> state.getValue(MoltenTankBlock.LIT) ? 11 : 0)));

    public static final DeferredHolder<Block, Block> CASTING_TABLE = regBlock("casting_table",
            () -> new CastingBlock(CastingBlock.Mode.TABLE, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.STONE).strength(3.2F).noOcclusion()));

    public static final DeferredHolder<Block, Block> CASTING_BASIN = regBlock("casting_basin",
            () -> new CastingBlock(CastingBlock.Mode.BASIN, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.STONE).strength(3.5F).noOcclusion()));

    public static final DeferredHolder<Block, Block> SAND_CASTING_BOX = regBlock("sand_casting_box",
            () -> new CastingBlock(CastingBlock.Mode.SAND_BOX, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND).sound(SoundType.WOOD).strength(2.0F).noOcclusion()));

    public static final DeferredHolder<Block, Block> QUENCH_TROUGH = regBlock("quench_trough",
            () -> new QuenchTroughBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.2F).noOcclusion()));

    public static final DeferredHolder<Block, Block> CONTINUOUS_CASTER = regBlock("continuous_caster",
            () -> new ContinuousCasterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).sound(SoundType.METAL).strength(4.5F)));

    // --- Slag Brick Building Block ---
    public static final DeferredHolder<Block, Block> SLAG_BRICK_BLOCK = regBlock("slag_brick_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN).sound(SoundType.STONE).strength(3.5F, 5.0F)));

    // --- Metallurgy Intermediate Materials ---
    public static final DeferredHolder<Item, Item> COKE = regItem("coke");
    public static final DeferredHolder<Item, Item> COKE_ASH = regItem("coke_ash");
    public static final DeferredHolder<Item, Item> COAL_TAR = regItem("coal_tar");
    public static final DeferredHolder<Item, Item> CREOSOTE_BUCKET = GrittyItems.ITEMS.register(
            "creosote_bucket",
            () -> new CreosoteBucketItem(new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> METAL_BUCKET = GrittyItems.ITEMS.register(
            "metal_bucket",
            () -> new MetalBucketItem(new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> FLUX_POWDER = regItem("flux_powder");
    public static final DeferredHolder<Item, Item> SLAG = regItem("slag");
    public static final DeferredHolder<Item, Item> SLAG_BRICK = regItem("slag_brick");
    public static final DeferredHolder<Item, Item> CASTING_SAND = regItem("casting_sand");
    // --- 1 Dynamic Molten Metal Bucket (Tier 3 single-block furnaces) ---
    public static final DeferredHolder<Item, Item> MOLTEN_METAL_BUCKET = GrittyItems.ITEMS.register(
            "molten_metal_bucket",
            () -> new MoltenBucketItem(new Item.Properties().stacksTo(1))
    );

    // --- 6 Tiered Blank Casts ---
    public static final DeferredHolder<Item, Item> BLANK_CAST = regItem("blank_cast");
    public static final DeferredHolder<Item, Item> WOOD_BLANK_CAST = regItem("wood_blank_cast");
    public static final DeferredHolder<Item, Item> CLAY_BLANK_CAST = regItem("clay_blank_cast");
    public static final DeferredHolder<Item, Item> STONE_BLANK_CAST = regItem("stone_blank_cast");
    public static final DeferredHolder<Item, Item> BRASS_BLANK_CAST = regItem("brass_blank_cast");
    public static final DeferredHolder<Item, Item> IRON_BLANK_CAST = regItem("iron_blank_cast");
    public static final DeferredHolder<Item, Item> STEEL_BLANK_CAST = regItem("steel_blank_cast");

    // --- 10 Permanent Metal/Blade Casts + 14 Crafting-Tool Head Casts ---
    public static final DeferredHolder<Item, Item> INGOT_CAST = regCast("ingot_cast", "ingot");
    public static final DeferredHolder<Item, Item> PLATE_CAST = regCast("plate_cast", "plate");
    public static final DeferredHolder<Item, Item> NUGGET_CAST = regCast("nugget_cast", "nugget");
    public static final DeferredHolder<Item, Item> AXE_BLADE_CAST = regCast("axe_blade_cast", "axe_blade");
    public static final DeferredHolder<Item, Item> PICKAXE_BLADE_CAST = regCast("pickaxe_blade_cast", "pickaxe_blade");
    public static final DeferredHolder<Item, Item> SHOVEL_BLADE_CAST = regCast("shovel_blade_cast", "shovel_blade");
    public static final DeferredHolder<Item, Item> HOE_BLADE_CAST = regCast("hoe_blade_cast", "hoe_blade");
    public static final DeferredHolder<Item, Item> SPEAR_BLADE_CAST = regCast("spear_blade_cast", "spear_blade");
    public static final DeferredHolder<Item, Item> DAGGER_BLADE_CAST = regCast("dagger_blade_cast", "dagger_blade");
    public static final DeferredHolder<Item, Item> HAMMER_HEAD_CAST = regCast("hammer_head_cast", "hammer_head");

    public static final DeferredHolder<Item, Item> CLAW_HAMMER_HEAD_CAST = regCast("claw_hammer_head_cast", "small_hammer");
    public static final DeferredHolder<Item, Item> FORGED_TONGS_JAW_CAST = regCast("forged_tongs_jaw_cast", "forged_tongs");
    public static final DeferredHolder<Item, Item> TIN_SNIPS_BLADE_CAST = regCast("tin_snips_blade_cast", "tin_snips");
    public static final DeferredHolder<Item, Item> HAND_SAW_BLADE_CAST = regCast("hand_saw_blade_cast", "hand_saw");
    public static final DeferredHolder<Item, Item> METAL_FILE_BLADE_CAST = regCast("metal_file_blade_cast", "metal_file");
    public static final DeferredHolder<Item, Item> METAL_CHISEL_BLADE_CAST = regCast("metal_chisel_blade_cast", "metal_chisel");
    public static final DeferredHolder<Item, Item> ADJUSTABLE_WRENCH_HEAD_CAST = regCast("adjustable_wrench_head_cast", "adjustable_wrench");
    public static final DeferredHolder<Item, Item> SCREWDRIVER_SHAFT_CAST = regCast("screwdriver_shaft_cast", "screwdriver");
    public static final DeferredHolder<Item, Item> COMPASS_SQUARE_ARM_CAST = regCast("compass_square_arm_cast", "compass_square");
    public static final DeferredHolder<Item, Item> VERNIER_CALIPER_BODY_CAST = regCast("vernier_caliper_body_cast", "vernier_caliper");
    public static final DeferredHolder<Item, Item> METAL_DRILL_BIT_CAST = regCast("metal_drill_bit_cast", "metal_drill");
    public static final DeferredHolder<Item, Item> METAL_ADZE_BLADE_CAST = regCast("metal_adze_blade_cast", "metal_adze");
    public static final DeferredHolder<Item, Item> METAL_PLANE_IRON_CAST = regCast("metal_plane_iron_cast", "metal_plane");
    public static final DeferredHolder<Item, Item> WELDING_TORCH_NOZZLE_CAST = regCast("welding_torch_nozzle_cast", "welding_torch");
    public static final DeferredHolder<Item, Item> BUCKET_CAST = regCast("bucket_cast", "bucket");

    private FoundryCatalog() {
    }

    public static void init() {
        ALL_ITEMS.add(CREOSOTE_BUCKET);
        ALL_ITEMS.add(METAL_BUCKET);
        ALL_ITEMS.add(MOLTEN_METAL_BUCKET);
    }

    public static List<DeferredHolder<Item, Item>> allItems() {
        return Collections.unmodifiableList(ALL_ITEMS);
    }

    public static Map<String, DeferredHolder<Item, Item>> casts() {
        return Collections.unmodifiableMap(CASTS);
    }

    private static DeferredHolder<Block, Block> regBlock(String name, java.util.function.Supplier<Block> factory) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(name, factory);
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        ALL_ITEMS.add(item);
        return block;
    }

    private static DeferredHolder<Item, Item> regItem(String name) {
        return regItem(name, new Item.Properties());
    }

    private static DeferredHolder<Item, Item> regItem(String name, Item.Properties props) {
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new Item(props));
        ALL_ITEMS.add(item);
        return item;
    }

    private static DeferredHolder<Item, Item> regCast(String name, String formKey) {
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new CastItem(formKey, new Item.Properties().stacksTo(1)));
        ALL_ITEMS.add(item);
        CASTS.put(formKey, item);
        return item;
    }
}
