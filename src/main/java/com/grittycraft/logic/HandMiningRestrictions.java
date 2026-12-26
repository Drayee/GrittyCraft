package com.grittycraft.logic;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Restricts bare-handed (non-tool) block breaking:
 * <ul>
 *   <li>Logs (vanilla &amp; modded) cannot be broken bare-handed.</li>
 *   <li>Leaves take 3x longer ({@code speed / 3}).</li>
 *   <li>Grass, dirt, and sand take 5x longer ({@code speed / 5}).</li>
 *   <li>Gravel, clay, mud, soul sand/soil, etc. take 6x longer ({@code speed / 6}).</li>
 *   <li>Blocks unsuitable for bare hands (pickaxe/axe-mineable or requiring proper tool) take 10x longer ({@code speed / 10}).</li>
 *   <li>All other blocks take 2x longer ({@code speed / 2}).</li>
 * </ul>
 */
public final class HandMiningRestrictions {
    private HandMiningRestrictions() {
    }

    public static boolean isProperTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof DiggerItem
                || stack.getItem() instanceof SwordItem
                || stack.getItem() instanceof ShearsItem
                || stack.is(ItemTags.PICKAXES)
                || stack.is(ItemTags.AXES)
                || stack.is(ItemTags.SHOVELS)
                || stack.is(ItemTags.HOES);
    }

    public static boolean isLogLike(BlockState state) {
        if (state.is(BlockTags.LOGS)) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id.getPath();
        return path.endsWith("_log")
                || path.endsWith("_wood")
                || path.endsWith("_stem")
                || path.endsWith("_hyphae")
                || path.equals("bamboo_block");
    }

    private static boolean isGrass(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN);
    }

    private static boolean isDirtOrSand(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.PODZOL);
    }

    private static boolean isGravelClayLike(BlockState state) {
        return state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.SUSPICIOUS_GRAVEL)
                || state.is(Blocks.SUSPICIOUS_SAND)
                || state.is(Blocks.SOUL_SAND)
                || state.is(Blocks.SOUL_SOIL)
                || state.is(Blocks.MUD)
                || state.is(Blocks.MUDDY_MANGROVE_ROOTS)
                || state.is(Blocks.SNOW)
                || state.is(Blocks.SNOW_BLOCK);
    }

    private static boolean isUnsuitableForBareHand(BlockState state) {
        return state.requiresCorrectToolForDrops()
                || state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || state.is(BlockTags.MINEABLE_WITH_AXE);
    }

    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player == null || player.isCreative() || isProperTool(player.getMainHandItem())) {
            return;
        }
        BlockState state = event.getState();
        if (isLogLike(state)) {
            event.setNewSpeed(0.0F);
            return;
        }
        float speed = event.getOriginalSpeed();
        if (speed <= 0.0F) {
            return;
        }
        float divisor;
        if (state.is(BlockTags.LEAVES)) {
            divisor = 3.0F;
        } else if (isGrass(state)) {
            divisor = 10.0F;
        } else if (isDirtOrSand(state)) {
            divisor = 5.0F;
        } else if (isGravelClayLike(state)) {
            divisor = 6.0F;
        } else if (isUnsuitableForBareHand(state)) {
            divisor = 10.0F;
        } else {
            divisor = 2.0F;
        }
        event.setNewSpeed(speed / divisor);
    }

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.isCreative() || isProperTool(player.getMainHandItem())) {
            return;
        }
        if (isLogLike(event.getState())) {
            event.setCanceled(true);
            player.displayClientMessage(Component.literal("§c徒手无法破坏原木，请使用斧头"), true);
        }
    }
}
