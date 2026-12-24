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
import net.minecraftforge.registries.RegistryObject;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers the four item forms of every alloy: ingot, plate, powder and block.
 */
public final class AlloyCatalog {
    public record Entries(
            AlloyMaterial material,
            RegistryObject<Item> ingot,
            RegistryObject<Item> plate,
            RegistryObject<Item> powder,
            RegistryObject<Block> block,
            RegistryObject<Item> blockItem
    ) {
    }

    private static final Map<String, Entries> BY_ID = new LinkedHashMap<>();

    private AlloyCatalog() {
    }

    public static void init() {
        for (AlloyMaterial material : AlloyMaterials.all()) {
            String path = material.path();
            RegistryObject<Item> ingot = GrittyItems.ITEMS.register(
                    path + "_ingot", () -> new AlloyItem(material, AlloyForm.INGOT, new Item.Properties()));
            RegistryObject<Item> plate = GrittyItems.ITEMS.register(
                    path + "_plate", () -> new AlloyItem(material, AlloyForm.PLATE, new Item.Properties()));
            RegistryObject<Item> powder = GrittyItems.ITEMS.register(
                    path + "_powder", () -> new AlloyItem(material, AlloyForm.POWDER, new Item.Properties()));
            RegistryObject<Block> block = GrittyBlocks.BLOCKS.register(
                    path + "_block", () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .sound(SoundType.METAL)
                            .strength(5.0F, 6.0F)
                            .requiresCorrectToolForDrops()));
            RegistryObject<Item> blockItem = GrittyItems.ITEMS.register(
                    path + "_block", () -> new AlloyBlockItem(block.get(), material, new Item.Properties()));
            BY_ID.put(path, new Entries(material, ingot, plate, powder, block, blockItem));
        }
    }

    public static Entries get(String path) {
        return BY_ID.get(path);
    }

    public static RegistryObject<Item> ingot(String path) {
        return BY_ID.get(path).ingot();
    }

    public static Collection<Entries> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
