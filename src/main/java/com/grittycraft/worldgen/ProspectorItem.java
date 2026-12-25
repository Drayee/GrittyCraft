package com.grittycraft.worldgen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Prospecting tool: right-click scans a 3x3 vertical column from the player's feet down to
 * bedrock and reports every ore type with its block count. Individual ore positions are not
 * revealed.
 */
public class ProspectorItem extends Item {
    public static final int RADIUS = 1;
    private static final TagKey<Block> PROSPECTABLE_ORES = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("grittycraft", "prospectable_ores"));

    public ProspectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        BlockPos origin = player.blockPosition();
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

        level.playSound(null, origin, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        stack.hurtAndBreak(1, (ServerLevel) level,
                player instanceof ServerPlayer serverPlayer ? serverPlayer : null,
                broken -> player.onEquippedItemBroken(broken,
                        hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                                : net.minecraft.world.entity.EquipmentSlot.OFFHAND));
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.grittycraft.ore_prospector")
                .withStyle(ChatFormatting.GRAY));
    }
}
