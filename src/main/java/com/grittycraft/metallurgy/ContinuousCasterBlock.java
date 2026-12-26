package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Industrial automated continuous caster. Pulls molten metal from adjacent pipes/tanks,
 * casts ingots or plates automatically, and drops/pushes finished items below.
 */
public class ContinuousCasterBlock extends Block implements EntityBlock {
    public ContinuousCasterBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ContinuousCasterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == GrittyBlockEntities.CONTINUOUS_CASTER.get()
                ? (lvl, p, st, be) -> ContinuousCasterBlockEntity.serverTick(lvl, p, st, (ContinuousCasterBlockEntity) be)
                : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ContinuousCasterBlockEntity be) {
            be.toggleMode(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
