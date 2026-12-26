package com.grittycraft.registry;

import com.grittycraft.material.AlloyBlockItem;
import com.grittycraft.material.AlloyForm;
import com.grittycraft.material.AlloyItem;
import com.grittycraft.material.AlloyMaterial;
import com.grittycraft.material.AlloyMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers the five forms of every alloy: ingot, plate, nugget, powder and block.
 */
public final class AlloyCatalog {
    public record Entries(
            AlloyMaterial material,
            DeferredHolder<Item, Item> ingot,
            DeferredHolder<Item, Item> plate,
            DeferredHolder<Item, Item> nugget,
            DeferredHolder<Item, Item> powder,
            DeferredHolder<Block, Block> block,
            DeferredHolder<Item, Item> blockItem
    ) {
    }

    private static final Map<String, Entries> BY_ID = new LinkedHashMap<>();

    private AlloyCatalog() {
    }

    public static void init() {
        for (AlloyMaterial material : AlloyMaterials.all()) {
            String path = material.path();
            DeferredHolder<Item, Item> ingot = GrittyItems.ITEMS.register(
                    path + "_ingot", () -> new AlloyItem(material, AlloyForm.INGOT, new Item.Properties()));
            DeferredHolder<Item, Item> plate = GrittyItems.ITEMS.register(
                    path + "_plate", () -> new AlloyItem(material, AlloyForm.PLATE, new Item.Properties()));
            DeferredHolder<Item, Item> nugget = GrittyItems.ITEMS.register(
                    path + "_nugget", () -> new AlloyItem(material, AlloyForm.NUGGET, new Item.Properties()));
            DeferredHolder<Item, Item> powder = GrittyItems.ITEMS.register(
                    path + "_powder", () -> new AlloyItem(material, AlloyForm.POWDER, new Item.Properties()));
            DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                    path + "_block", () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .sound(SoundType.METAL)
                            .strength(5.0F, 6.0F)
                            .requiresCorrectToolForDrops()));
            DeferredHolder<Item, Item> blockItem = GrittyItems.ITEMS.register(
                    path + "_block", () -> new AlloyBlockItem(block.get(), material, new Item.Properties()));
            BY_ID.put(path, new Entries(material, ingot, plate, nugget, powder, block, blockItem));
        }
    }

    public static Entries get(String path) {
        return BY_ID.get(path);
    }

    public static DeferredHolder<Item, Item> ingot(String path) {
        return BY_ID.get(path).ingot();
    }

    public static Collection<Entries> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
