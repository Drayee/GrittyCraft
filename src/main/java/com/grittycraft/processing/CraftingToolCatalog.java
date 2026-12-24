package com.grittycraft.processing;

import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers all 14 crafting tools matching assets/grittycraft/models/item/tools/*.json.
 * These tools are intended to take durability damage inside workbench recipes.
 */
public final class CraftingToolCatalog {
    public static final Map<String, DeferredHolder<Item, Item>> TOOLS = new LinkedHashMap<>();

    public static final DeferredHolder<Item, Item> FLINT_KNIFE = reg("flint_knife", 120);
    public static final DeferredHolder<Item, Item> STONE_HAMMER = reg("stone_hammer", 140);
    public static final DeferredHolder<Item, Item> BONE_AWL = reg("bone_awl", 120);
    public static final DeferredHolder<Item, Item> CHISEL = reg("chisel", 180);
    public static final DeferredHolder<Item, Item> WOODEN_MALLET = reg("wooden_mallet", 160);
    public static final DeferredHolder<Item, Item> HAND_SAW = reg("hand_saw", 220);
    public static final DeferredHolder<Item, Item> FORGED_TONGS = reg("forged_tongs", 260);
    public static final DeferredHolder<Item, Item> METAL_FILE = reg("metal_file", 240);
    public static final DeferredHolder<Item, Item> TIN_SNIPS = reg("tin_snips", 220);
    public static final DeferredHolder<Item, Item> ADJUSTABLE_WRENCH = reg("adjustable_wrench", 300);
    public static final DeferredHolder<Item, Item> SCREWDRIVER = reg("screwdriver", 280);
    public static final DeferredHolder<Item, Item> COMPASS_SQUARE = reg("compass_square", 260);
    public static final DeferredHolder<Item, Item> VERNIER_CALIPER = reg("vernier_caliper", 320);
    public static final DeferredHolder<Item, Item> WELDING_TORCH = reg("welding_torch", 400);

    private CraftingToolCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static DeferredHolder<Item, Item> reg(String id, int durability) {
        DeferredHolder<Item, Item> item = GrittyItems.ITEMS.register(
                id,
                () -> new Item(new Item.Properties().stacksTo(1).durability(durability))
        );
        TOOLS.put(id, item);
        return item;
    }
}
