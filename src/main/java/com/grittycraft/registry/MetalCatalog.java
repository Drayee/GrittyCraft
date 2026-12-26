package com.grittycraft.registry;

import com.grittycraft.material.AlloyForm;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Registers all pure mod base metals (tin, lead, zinc, silver, aluminum, nickel,
 * chromium, tungsten, manganese, titanium) in all five forms (ingot, plate, nugget,
 * powder, block), plus missing forms for vanilla iron, copper, and gold.
 */
public final class MetalCatalog {
    public record BaseMetalEntries(
            String id,
            int color,
            DeferredHolder<Item, Item> ingot,
            DeferredHolder<Item, Item> plate,
            DeferredHolder<Item, Item> nugget,
            DeferredHolder<Item, Item> powder,
            DeferredHolder<Block, Block> block,
            DeferredHolder<Item, Item> blockItem
    ) {
    }

    public record ExtraFormEntry(
            String metalId,
            int color,
            AlloyForm form,
            DeferredHolder<Item, Item> item
    ) {
    }

    private static final Map<String, BaseMetalEntries> BASE_METALS = new LinkedHashMap<>();
    private static final Map<String, ExtraFormEntry> VANILLA_EXTRAS = new LinkedHashMap<>();

    private MetalCatalog() {
    }

    public static void init() {
        // 10 mod pure base metals: ingot + plate + nugget + powder + block
        registerBase("tin", 0xFFC8CFD6);
        registerBase("lead", 0xFF6F7682);
        registerBase("zinc", 0xFFB6C0C9);
        registerBase("silver", 0xFFDCE2E8);
        registerBase("aluminum", 0xFFCFD6DE);
        registerBase("nickel", 0xFFC4BD9F);
        registerBase("chromium", 0xFFB5BFC7);
        registerBase("tungsten", 0xFF4A4E54);
        registerBase("manganese", 0xFF8C8594);
        registerBase("titanium", 0xFFA69CB5);

        // Missing forms for vanilla metals
        registerExtra("iron", 0xFFD8D8D8, AlloyForm.PLATE);
        registerExtra("iron", 0xFFD8D8D8, AlloyForm.POWDER);

        registerExtra("copper", 0xFFD97E54, AlloyForm.NUGGET);
        registerExtra("copper", 0xFFD97E54, AlloyForm.PLATE);
        registerExtra("copper", 0xFFD97E54, AlloyForm.POWDER);

        registerExtra("gold", 0xFFF5C942, AlloyForm.PLATE);
        registerExtra("gold", 0xFFF5C942, AlloyForm.POWDER);
    }

    private static void registerBase(String id, int color) {
        DeferredHolder<Item, Item> ingot = GrittyItems.ITEMS.register(
                id + "_ingot", () -> new MetalItem(id, AlloyForm.INGOT, new Item.Properties()));
        DeferredHolder<Item, Item> plate = GrittyItems.ITEMS.register(
                id + "_plate", () -> new MetalItem(id, AlloyForm.PLATE, new Item.Properties()));
        DeferredHolder<Item, Item> nugget = GrittyItems.ITEMS.register(
                id + "_nugget", () -> new MetalItem(id, AlloyForm.NUGGET, new Item.Properties()));
        DeferredHolder<Item, Item> powder = GrittyItems.ITEMS.register(
                id + "_powder", () -> new MetalItem(id, AlloyForm.POWDER, new Item.Properties()));
        DeferredHolder<Block, Block> block = GrittyBlocks.BLOCKS.register(
                id + "_block", () -> new Block(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL)
                        .sound(SoundType.METAL)
                        .strength(4.5F, 6.0F)
                        .requiresCorrectToolForDrops()));
        DeferredHolder<Item, Item> blockItem = GrittyItems.ITEMS.register(
                id + "_block", () -> new MetalBlockItem(block.get(), id, new Item.Properties()));
        BASE_METALS.put(id, new BaseMetalEntries(id, color, ingot, plate, nugget, powder, block, blockItem));
    }

    private static void registerExtra(String metalId, int color, AlloyForm form) {
        String key = metalId + "_" + form.key();
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(
                key, () -> new MetalItem(metalId, form, new Item.Properties()));
        VANILLA_EXTRAS.put(key, new ExtraFormEntry(metalId, color, form, item));
    }

    public static Collection<BaseMetalEntries> baseMetals() {
        return Collections.unmodifiableCollection(BASE_METALS.values());
    }

    public static Collection<ExtraFormEntry> vanillaExtras() {
        return Collections.unmodifiableCollection(VANILLA_EXTRAS.values());
    }

    public static BaseMetalEntries getBase(String id) {
        return BASE_METALS.get(id);
    }

    private static final class MetalItem extends Item {
        private final String metalId;
        private final AlloyForm form;

        private MetalItem(String metalId, AlloyForm form, Properties properties) {
            super(properties);
            this.metalId = metalId;
            this.form = form;
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.translatable(this.form.itemNameKey(),
                    Component.translatable("metal.grittycraft." + this.metalId));
        }
    }

    private static final class MetalBlockItem extends BlockItem {
        private final String metalId;

        private MetalBlockItem(Block block, String metalId, Properties properties) {
            super(block, properties);
            this.metalId = metalId;
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.translatable("item.grittycraft.alloy_block",
                    Component.translatable("metal.grittycraft." + this.metalId));
        }
    }
}
