package com.grittycraft.butchery;

import com.grittycraft.GrittyCraft;
import com.grittycraft.registry.GrittyBlockEntities;
import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Registers the built-in lightweight corpse item and butchery table block
 * (automatically superseded &amp; hidden when the external {@code butchery} mod is loaded).
 */
public final class ButcheryCatalog {
    public static final DeferredHolder<Item, Item> CORPSE = GrittyItems.ITEMS.register(
            "corpse",
            () -> new CorpseItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredHolder<Block, Block> BUTCHERY_TABLE = GrittyBlocks.BLOCKS.register(
            "butchery_table",
            () -> new ButcheryTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .sound(SoundType.WOOD)
                    .strength(2.2F)
                    .noOcclusion())
    );

    public static final DeferredHolder<Item, Item> BUTCHERY_TABLE_ITEM = GrittyItems.ITEMS.register(
            "butchery_table",
            () -> new BlockItem(BUTCHERY_TABLE.get(), new Item.Properties())
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ButcheryTableBlockEntity>> BUTCHERY_TABLE_BE =
            GrittyBlockEntities.BLOCK_ENTITIES.register(
                    "butchery_table",
                    () -> BlockEntityType.Builder.of(ButcheryTableBlockEntity::new, BUTCHERY_TABLE.get()).build(null)
            );

    private ButcheryCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }
}
