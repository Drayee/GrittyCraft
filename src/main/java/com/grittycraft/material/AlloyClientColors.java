package com.grittycraft.material;

import com.grittycraft.metallurgy.FoundryCatalog;
import com.grittycraft.metallurgy.MoltenBucketItem;
import com.grittycraft.metallurgy.MoltenMetal;
import com.grittycraft.registry.AlloyCatalog;
import com.grittycraft.registry.MetalCatalog;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Map;

/**
 * Tints the shared greyscale alloy textures with each alloy's colour.
 */
public final class AlloyClientColors {
    private AlloyClientColors() {
    }

    public static void registerItems(RegisterColorHandlersEvent.Item event) {
        for (AlloyCatalog.Entries entries : AlloyCatalog.all()) {
            int color = entries.material().color();
            event.register(
                    (stack, tintIndex) -> color,
                    entries.ingot().get(),
                    entries.plate().get(),
                    entries.nugget().get(),
                    entries.powder().get(),
                    entries.blockItem().get()
            );
        }
        for (MetalCatalog.BaseMetalEntries entries : MetalCatalog.baseMetals()) {
            int color = entries.color();
            event.register(
                    (stack, tintIndex) -> color,
                    entries.ingot().get(),
                    entries.plate().get(),
                    entries.nugget().get(),
                    entries.powder().get(),
                    entries.blockItem().get()
            );
        }
        for (MetalCatalog.ExtraFormEntry extra : MetalCatalog.vanillaExtras()) {
            int color = extra.color();
            event.register((stack, tintIndex) -> color, extra.item().get());
        }
        for (Map.Entry<String, DeferredHolder<Item, Item>> entry : ByproductCatalog.entries()) {
            int color = ByproductCatalog.color(entry.getKey());
            event.register((stack, tintIndex) -> color, entry.getValue().get());
        }
        event.register((stack, tintIndex) -> {
            if (tintIndex == 1) {
                MoltenMetal metal = MoltenBucketItem.getMetal(stack);
                return metal != null ? (0xFF000000 | metal.color()) : 0xFFFF6A1A;
            }
            return 0xFFFFFFFF;
        }, FoundryCatalog.MOLTEN_METAL_BUCKET.get());
    }

    public static void registerBlocks(RegisterColorHandlersEvent.Block event) {
        for (AlloyCatalog.Entries entries : AlloyCatalog.all()) {
            int color = entries.material().color();
            event.register(
                    (state, level, pos, tintIndex) -> color,
                    entries.block().get()
            );
        }
        for (MetalCatalog.BaseMetalEntries entries : MetalCatalog.baseMetals()) {
            int color = entries.color();
            event.register((state, level, pos, tintIndex) -> color, entries.block().get());
        }
    }
}
