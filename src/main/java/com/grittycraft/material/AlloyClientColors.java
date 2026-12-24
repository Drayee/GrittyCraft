package com.grittycraft.material;

import com.grittycraft.registry.AlloyCatalog;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.registries.RegistryObject;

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
                    entries.powder().get(),
                    entries.blockItem().get()
            );
        }
        for (Map.Entry<String, RegistryObject<Item>> entry : ByproductCatalog.entries()) {
            int color = ByproductCatalog.color(entry.getKey());
            event.register((stack, tintIndex) -> color, entry.getValue().get());
        }
    }

    public static void registerBlocks(RegisterColorHandlersEvent.Block event) {
        for (AlloyCatalog.Entries entries : AlloyCatalog.all()) {
            int color = entries.material().color();
            event.register(
                    (state, level, pos, tintIndex) -> color,
                    entries.block().get()
            );
        }
    }
}
