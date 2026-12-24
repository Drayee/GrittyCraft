package com.grittycraft.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Multiblock hatch block (item input/output hatch, HV power port) delegating capabilities to its controller.
 */
public class HatchBlock extends Block implements EntityBlock {
    public HatchBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HatchBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof HatchBlockEntity hatch) {
            MultiblockControllerBlockEntity controller = hatch.getController();
            if (controller != null) {
                serverPlayer.displayClientMessage(
                        Component.literal("§a已连接控制器：§r("
                                + controller.getBlockPos().getX() + ", "
                                + controller.getBlockPos().getY() + ", "
                                + controller.getBlockPos().getZ() + ") | 能量 "
                                + controller.energyStorage().getEnergyStored() + "/"
                                + controller.energyStorage().getMaxEnergyStored() + " FE"),
                        true
                );
            } else {
                serverPlayer.displayClientMessage(Component.literal("§7未连接至已成型的多方块控制器"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
