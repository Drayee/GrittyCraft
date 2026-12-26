package com.grittycraft.registry;

import com.grittycraft.station.DryingMudBrickBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Registers the 5 ingot-sized brick items and the outdoor {@code drying_mud_brick} block.
 */
public final class BrickCatalog {
    public static final DeferredHolder<Block, Block> DRYING_MUD_BRICK = GrittyBlocks.BLOCKS.register(
            "drying_mud_brick",
            () -> new DryingMudBrickBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .sound(SoundType.MUD)
                    .strength(0.5F))
    );

    public static final DeferredHolder<Item, Item> WET_MUD_BRICK = GrittyItems.ITEMS.register(
            "wet_mud_brick",
            () -> new Item(new Item.Properties().stacksTo(16)) {
                @Override
                public InteractionResult useOn(UseOnContext ctx) {
                    Level level = ctx.getLevel();
                    BlockPos placePos = ctx.getClickedPos().relative(ctx.getClickedFace());
                    BlockState existing = level.getBlockState(ctx.getClickedPos());
                    if (existing.is(DRYING_MUD_BRICK.get()) && !existing.getValue(DryingMudBrickBlock.DRY)
                            && existing.getValue(DryingMudBrickBlock.BRICKS) < 4) {
                        if (!level.isClientSide) {
                            level.setBlock(ctx.getClickedPos(),
                                    existing.setValue(DryingMudBrickBlock.BRICKS, existing.getValue(DryingMudBrickBlock.BRICKS) + 1),
                                    Block.UPDATE_ALL);
                            Player p = ctx.getPlayer();
                            if (p != null && !p.getAbilities().instabuild) {
                                ctx.getItemInHand().shrink(1);
                            }
                            level.playSound(null, ctx.getClickedPos(), SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                        }
                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                    BlockState target = DRYING_MUD_BRICK.get().defaultBlockState();
                    if (level.getBlockState(placePos).canBeReplaced() && target.canSurvive(level, placePos)) {
                        if (!level.isClientSide) {
                            level.setBlock(placePos, target, Block.UPDATE_ALL);
                            Player p = ctx.getPlayer();
                            if (p != null && !p.getAbilities().instabuild) {
                                ctx.getItemInHand().shrink(1);
                            }
                            level.playSound(null, placePos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                        }
                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                    return InteractionResult.PASS;
                }
            }
    );

    public static final DeferredHolder<Item, Item> MUD_BRICK = GrittyItems.ITEMS.register(
            "mud_brick", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> WET_RED_BRICK = GrittyItems.ITEMS.register(
            "wet_red_brick", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> SAND_BRICK = GrittyItems.ITEMS.register(
            "sand_brick", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> STONE_BRICK = GrittyItems.ITEMS.register(
            "stone_brick", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> KILN_BRICK_ITEM = GrittyItems.ITEMS.register(
            "kiln_brick_item", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> COKE_OVEN_BRICK = GrittyItems.ITEMS.register(
            "coke_oven_brick", () -> new Item(new Item.Properties().stacksTo(16)));

    private BrickCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    public static List<DeferredHolder<Item, Item>> allItems() {
        return List.of(WET_MUD_BRICK, MUD_BRICK, WET_RED_BRICK, SAND_BRICK, STONE_BRICK, KILN_BRICK_ITEM, COKE_OVEN_BRICK);
    }
}
