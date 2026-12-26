package com.grittycraft.wood;

import com.grittycraft.registry.GrittyBlocks;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Registers the single set of universal dynamic carrier blocks/items used to support
 * unlimited external-mod wood species without registering new IDs at runtime.
 */
public final class ModdedWoodCatalog {
    public static final DeferredHolder<Block, Block> MODDED_STUMP = GrittyBlocks.BLOCKS.register(
            "modded_stump",
            () -> new ModdedStumpBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .sound(SoundType.WOOD)
                            .strength(2.0F, 2.5F)
                            .noOcclusion()
            )
    );

    public static final DeferredHolder<Item, Item> MODDED_ROUGH_PLANK = GrittyItems.ITEMS.register(
            "modded_rough_plank",
            () -> new ModdedWoodItem("粗加工", new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> MODDED_PLANED_PLANK = GrittyItems.ITEMS.register(
            "modded_planed_plank",
            () -> new ModdedWoodItem("刨平", new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> MODDED_MORTISE_PLANK = GrittyItems.ITEMS.register(
            "modded_mortise_plank",
            () -> new ModdedWoodItem("榫卯", new Item.Properties())
    );

    private ModdedWoodCatalog() {
    }

    public static void init() {
        // Trigger static registration.
    }
}
