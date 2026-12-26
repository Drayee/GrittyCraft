package com.grittycraft.cooking;

import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registers the cooking stations (cooking table, cutting board, stone pot, iron pot)
 * and bowl-based cooked foods / tea (apple porridge, seed porridge, vegetable porridge,
 * porridge bowl, flower tea).
 */
public final class CookingCatalog {
    private static final List<DeferredHolder<Item, Item>> STATION_ITEMS = new ArrayList<>();
    private static final List<DeferredHolder<Item, Item>> FOOD_ITEMS = new ArrayList<>();

    // --- 4 Cooking Stations ---
    public static final DeferredHolder<Block, Block> COOKING_TABLE = regStation("cooking_table",
            () -> new CookingTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.2F)));

    public static final DeferredHolder<Block, Block> CUTTING_BOARD = regStation("cutting_board",
            () -> new CuttingBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(1.0F).noOcclusion()));

    public static final DeferredHolder<Block, Block> STONE_POT = regStation("stone_pot",
            () -> new CookingPotBlock(false, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).sound(SoundType.STONE).strength(2.5F).noOcclusion()));

    public static final DeferredHolder<Block, Block> IRON_POT = regStation("iron_pot",
            () -> new CookingPotBlock(true, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).sound(SoundType.METAL).strength(3.5F).noOcclusion()));

    public static final DeferredHolder<Block, Block> POT_STAND = regStation("pot_stand",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).sound(SoundType.METAL).strength(2.5F).noOcclusion()));

    public static final DeferredHolder<Block, Block> UNFIRED_CRUCIBLE = regStation("unfired_crucible",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.CLAY).sound(SoundType.GRAVEL).strength(1.2F).noOcclusion()));

    public static final DeferredHolder<Block, Block> CRUCIBLE = regStation("crucible",
            () -> new CrucibleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).sound(SoundType.STONE).strength(3.0F).noOcclusion()));

    public static final DeferredHolder<Item, Item> PORCELAIN_CLAY = regMaterial("porcelain_clay");

    // --- 5 Cooked Foods / Tea ---
    public static final DeferredHolder<Item, Item> PORRIDGE_BOWL = regFood("porridge_bowl", 4, 0.55F, false);
    public static final DeferredHolder<Item, Item> SEED_PORRIDGE = regFood("seed_porridge", 5, 0.65F, false);
    public static final DeferredHolder<Item, Item> APPLE_PORRIDGE = regFood("apple_porridge", 6, 0.70F, false);
    public static final DeferredHolder<Item, Item> VEGETABLE_PORRIDGE = regFood("vegetable_porridge", 7, 0.80F, false);
    public static final DeferredHolder<Item, Item> FLOWER_TEA = regFood("flower_tea", 3, 0.55F, true);

    private CookingCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    public static List<DeferredHolder<Item, Item>> stationItems() {
        return Collections.unmodifiableList(STATION_ITEMS);
    }

    public static List<DeferredHolder<Item, Item>> foodItems() {
        return Collections.unmodifiableList(FOOD_ITEMS);
    }

    private static DeferredHolder<Block, Block> regStation(String name, java.util.function.Supplier<Block> factory) {
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(name, factory);
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        STATION_ITEMS.add(item);
        return block;
    }

    private static DeferredHolder<Item, Item> regMaterial(String name) {
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new Item(new Item.Properties()));
        FOOD_ITEMS.add(item);
        return item;
    }

    private static DeferredHolder<Item, Item> regFood(String name, int nutrition, float saturation, boolean drink) {
        FoodProperties props = new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation)
                .usingConvertsTo(Items.BOWL)
                .build();
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(name, () -> new Item(
                new Item.Properties().stacksTo(8).food(props)) {
            @Override
            public UseAnim getUseAnimation(ItemStack stack) {
                return drink ? UseAnim.DRINK : UseAnim.EAT;
            }
        });
        FOOD_ITEMS.add(item);
        return item;
    }
}
