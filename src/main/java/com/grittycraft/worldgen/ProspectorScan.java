package com.grittycraft.worldgen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared 3x3-to-bedrock ore survey used by the Prospector Block and the debug command.
 * Reports ore types and block counts in chat; exact deposit positions are not revealed.
 */
public final class ProspectorScan {
    public static final int RADIUS = 1;
    private static final TagKey<Block> PROSPECTABLE_ORES = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("grittycraft", "prospectable_ores"));

    private ProspectorScan() {
    }

    /** Runs the survey centered on {@code origin} and prints the result to {@code player}. */
    public static void scan(Level level, BlockPos origin, Player player) {
        int topY = origin.getY();
        int bottomY = level.getMinBuildHeight() + 1;

        Map<String, Integer> counts = new LinkedHashMap<>();
        int total = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = origin.getX() - RADIUS; x <= origin.getX() + RADIUS; x++) {
            for (int z = origin.getZ() - RADIUS; z <= origin.getZ() + RADIUS; z++) {
                for (int y = topY; y >= bottomY; y--) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.is(PROSPECTABLE_ORES)) {
                        continue;
                    }
                    String name = state.getBlock().getName().getString();
                    counts.merge(name, 1, Integer::sum);
                    total++;
                }
            }
        }

        int width = 2 * RADIUS + 1;
        player.displayClientMessage(Component.translatable(
                "message.grittycraft.prospector.header", width, width, topY, bottomY), false);
        if (counts.isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.grittycraft.prospector.empty").withStyle(ChatFormatting.GRAY),
                    false);
        } else {
            List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
            sorted.sort(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                    .thenComparing(Map.Entry::getKey));
            int shown = 0;
            for (Map.Entry<String, Integer> e : sorted) {
                if (shown++ >= 10) {
                    break;
                }
                player.displayClientMessage(Component.literal("  " + e.getKey() + " ×" + e.getValue())
                        .withStyle(ChatFormatting.GOLD), false);
            }
            if (sorted.size() > 10) {
                player.displayClientMessage(Component.translatable(
                        "message.grittycraft.prospector.more", sorted.size() - 10, total)
                        .withStyle(ChatFormatting.GRAY), false);
            }
        }
        level.playSound(null, origin, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
    }
}
