package com.grittycraft.logic;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * Caps default maximum stack sizes:
 * <ul>
 *   <li>All {@link BlockItem}s: {@value #MAX_BLOCK_STACK}</li>
 *   <li>All ingots and ingot-sized bricks: {@value #MAX_INGOT_BRICK_STACK}</li>
 * </ul>
 */
public final class BlockStackLimit {
    public static final int MAX_BLOCK_STACK = 8;
    public static final int MAX_INGOT_BRICK_STACK = 16;

    private static final TagKey<Item> C_INGOTS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots"));

    private BlockStackLimit() {
    }

    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        int blockMod = 0;
        int ingotBrickMod = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof BlockItem) {
                Integer current = item.components().get(DataComponents.MAX_STACK_SIZE);
                if (current == null || current > MAX_BLOCK_STACK) {
                    event.modify(item, builder -> builder.set(DataComponents.MAX_STACK_SIZE, MAX_BLOCK_STACK));
                    blockMod++;
                }
            } else if (isIngotOrBrick(item)) {
                Integer current = item.components().get(DataComponents.MAX_STACK_SIZE);
                if (current == null || current > MAX_INGOT_BRICK_STACK) {
                    event.modify(item, builder -> builder.set(DataComponents.MAX_STACK_SIZE, MAX_INGOT_BRICK_STACK));
                    ingotBrickMod++;
                }
            }
        }
        GrittyCraft.LOGGER.info("Capped max stack size to {} for {} block items and {} for {} ingot/brick items",
                MAX_BLOCK_STACK, blockMod, MAX_INGOT_BRICK_STACK, ingotBrickMod);
    }

    private static boolean isIngotOrBrick(Item item) {
        if (item.getDefaultInstance().is(C_INGOTS)) {
            return true;
        }
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        return path.endsWith("_ingot")
                || path.endsWith("_brick")
                || path.equals("brick")
                || path.equals("nether_brick");
    }
}
