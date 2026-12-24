package com.grittycraft.multiblock;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Debug/testing command:
 *   /grittycraft multiblock <brick_kiln|blast_furnace|adv_blast_furnace>
 * Spawns the complete real 3D multiblock directly in front of the player and validates it immediately.
 */
public final class MultiblockCommands {
    private MultiblockCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("grittycraft")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("multiblock")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        MultiblockDefinitions.all().keySet(), builder))
                                .executes(ctx -> {
                                    CommandSourceStack source = ctx.getSource();
                                    ServerPlayer player = source.getPlayerOrException();
                                    ServerLevel level = source.getLevel();
                                    String id = StringArgumentType.getString(ctx, "id");
                                    MultiblockPattern pattern = MultiblockDefinitions.get(id);
                                    if (pattern == null) {
                                        source.sendFailure(Component.literal("未知多方块 ID: " + id));
                                        return 0;
                                    }
                                    Direction playerDir = player.getDirection();
                                    Direction controllerFacing = playerDir.getOpposite();
                                    BlockPos controllerPos = player.blockPosition()
                                            .relative(playerDir, 4)
                                            .above(1);
                                    pattern.place(level, controllerPos, controllerFacing);
                                    if (level.getBlockEntity(controllerPos) instanceof MultiblockControllerBlockEntity controller) {
                                        controller.reportStatus(player);
                                    }
                                    source.sendSuccess(
                                            () -> Component.literal("已生成多方块：" + id + " (" + pattern.dimensionsLabel() + ")，请手持活动扳手右键控制器成型为 A2 整体建筑"),
                                            true
                                    );
                                    return 1;
                                }))));
    }
}
