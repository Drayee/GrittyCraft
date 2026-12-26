package com.grittycraft.processing;

import com.grittycraft.registry.GrittyItems;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers all 23 crafting/hand tools matching assets/grittycraft/models/item/tools/*.json.
 * Old generic {@code chisel} has been replaced by the three-tier chisel progression:
 * {@code bone_chisel}, {@code stone_chisel}, and {@code metal_chisel} (display name: 凿子).
 */
public final class CraftingToolCatalog {
    public static final Map<String, DeferredHolder<Item, Item>> TOOLS = new LinkedHashMap<>();

    // T1 Primitive
    public static final DeferredHolder<Item, Item> FLINT_KNIFE = reg("flint_knife", 120);
    public static final DeferredHolder<Item, Item> BONE_AWL = reg("bone_awl", 120);
    public static final DeferredHolder<Item, Item> BONE_CHISEL = reg("bone_chisel", 110);
    public static final DeferredHolder<Item, Item> STONE_CHISEL = reg("stone_chisel", 150);
    public static final DeferredHolder<Item, Item> STONE_FILE = reg("stone_file", 130);
    public static final DeferredHolder<Item, Item> STONE_DRILL = reg("stone_drill", 140);
    public static final DeferredHolder<Item, Item> STONE_ADZE = reg("stone_adze", 140);
    public static final DeferredHolder<Item, Item> STONE_PLANE = reg("stone_plane", 150);
    public static final DeferredHolder<Item, Item> WOODEN_MALLET = reg("wooden_mallet", 160);
    public static final DeferredHolder<Item, Item> MIXING_PADDLE = reg("mixing_paddle", 160);

    // T2 Artisan
    public static final DeferredHolder<Item, Item> METAL_CHISEL = reg("metal_chisel", 240);
    public static final DeferredHolder<Item, Item> SMALL_HAMMER = reg("small_hammer", 190);
    public static final DeferredHolder<Item, Item> HAND_SAW = reg("hand_saw", 220);
    public static final DeferredHolder<Item, Item> FORGED_TONGS = reg("forged_tongs", 260);
    public static final DeferredHolder<Item, Item> METAL_FILE = reg("metal_file", 240);
    public static final DeferredHolder<Item, Item> METAL_DRILL = reg("metal_drill", 280);
    public static final DeferredHolder<Item, Item> METAL_ADZE = reg("metal_adze", 260);
    public static final DeferredHolder<Item, Item> METAL_PLANE = reg("metal_plane", 300);
    public static final DeferredHolder<Item, Item> TIN_SNIPS = reg("tin_snips", 220);
    public static final DeferredHolder<Item, Item> COMPASS_SQUARE = reg("compass_square", 260);
    public static final DeferredHolder<Item, Item> WHETSTONE = reg("whetstone", 200);
    public static final DeferredHolder<Item, Item> SANDPAPER = reg("sandpaper", 100);
    public static final DeferredHolder<Item, Item> POLISHING_CLOTH = reg("polishing_cloth", 120);
    public static final DeferredHolder<Item, Item> BUFFING_BLOCK = reg("buffing_block", 180);

    // T3 Precision / Industrial & Tier-Gating Tools
    public static final DeferredHolder<Item, Item> ADJUSTABLE_WRENCH = reg("adjustable_wrench", 300);
    public static final DeferredHolder<Item, Item> SCREWDRIVER = reg("screwdriver", 280);
    public static final DeferredHolder<Item, Item> VERNIER_CALIPER = reg("vernier_caliper", 320);
    public static final DeferredHolder<Item, Item> HOT_GLUE_GUN = reg("hot_glue_gun", 320);
    public static final DeferredHolder<Item, Item> WELDING_TORCH = reg("welding_torch", 400);
    public static final DeferredHolder<Item, Item> ARTISAN_TOOL_KIT = reg("artisan_tool_kit", 320);
    public static final DeferredHolder<Item, Item> ARTISAN_RIVETER = reg("artisan_riveter", 340);
    public static final DeferredHolder<Item, Item> PORTABLE_SMELTER = reg("portable_smelter", 360);
    public static final DeferredHolder<Item, Item> POURING_LADLE = reg("pouring_ladle", 360);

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
