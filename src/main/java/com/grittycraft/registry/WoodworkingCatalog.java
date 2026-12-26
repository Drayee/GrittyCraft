package com.grittycraft.registry;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registers woodworking plank items (rough-hewn, planed, mortise-and-tenon)
 * for all 11 Minecraft wood types.
 */
public final class WoodworkingCatalog {
    public enum Stage {
        ROUGH("rough"),
        PLANED("planed"),
        MORTISE("mortise");

        private final String prefix;

        Stage(String prefix) {
            this.prefix = prefix;
        }

        public String prefix() {
            return this.prefix;
        }
    }

    public static final List<String> WOOD_IDS = List.of(
            "oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
            "mangrove", "cherry", "bamboo", "crimson", "warped"
    );

    private static final List<DeferredHolder<Item, Item>> ALL_ITEMS = new ArrayList<>();

    private WoodworkingCatalog() {
    }

    public static void init() {
        for (String woodId : WOOD_IDS) {
            for (Stage stage : Stage.values()) {
                String regName = stage.prefix() + "_" + woodId + "_plank";
                DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(
                        regName,
                        () -> new Item(new Item.Properties())
                );
                ALL_ITEMS.add(item);
            }
        }
    }

    public static List<DeferredHolder<Item, Item>> allItems() {
        return Collections.unmodifiableList(ALL_ITEMS);
    }
}
