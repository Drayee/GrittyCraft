package com.grittycraft.workbench;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Powered workbench block shared by T4 metal machines (BASIC_MACHINE) and T5 alloy bench (ALLOY_MACHINE).
 * Exposes standard Forge Energy (FE) on the physical power-port faces and ITEM_HANDLER for automation.
 * Shift + right-click displays stored FE.
 */
public class AlloyWorkbenchBlock extends WorkbenchStationBlock {
    public AlloyWorkbenchBlock(Properties properties) {
        this(WorkbenchArchetype.ALLOY_MACHINE, properties);
    }

    public AlloyWorkbenchBlock(WorkbenchArchetype archetype, Properties properties) {
        super(archetype, properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlloyWorkbenchBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != GrittyBlockEntities.ALLOY_WORKBENCH.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof AlloyWorkbenchBlockEntity powered) {
                AlloyWorkbenchBlockEntity.serverTick(lvl, pos, st, powered);
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                    && level.getBlockEntity(pos) instanceof AlloyWorkbenchBlockEntity powered) {
                serverPlayer.displayClientMessage(
                        Component.translatable(
                                "message.grittycraft.machine_energy",
                                state.getBlock().getName(),
                                powered.energyStorage().getEnergyStored(),
                                powered.energyStorage().getMaxEnergyStored()
                        ),
                        true
                );
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }
}
