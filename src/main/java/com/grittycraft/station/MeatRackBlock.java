package com.grittycraft.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Two-block-tall wooden drying/hanging meat rack with rotation-accurate hitboxes.
 */
public class MeatRackBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<MeatRackBlock> CODEC = simpleCodec(MeatRackBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private static final VoxelShape LOWER_NS = Shapes.or(
            Block.box(1, 0, 4, 3, 2, 12),
            Block.box(13, 0, 4, 15, 2, 12),
            Block.box(1, 2, 6, 3, 16, 10),
            Block.box(13, 2, 6, 15, 16, 10),
            Block.box(3, 2, 7, 13, 4, 9)
    );
    private static final VoxelShape LOWER_EW = Shapes.or(
            Block.box(4, 0, 1, 12, 2, 3),
            Block.box(4, 0, 13, 12, 2, 15),
            Block.box(6, 2, 1, 10, 16, 3),
            Block.box(6, 2, 13, 10, 16, 15),
            Block.box(7, 2, 3, 9, 4, 13)
    );
    private static final VoxelShape UPPER_NS = Shapes.or(
            Block.box(1, 0, 6, 3, 14, 10),
            Block.box(13, 0, 6, 15, 14, 10),
            Block.box(0, 11, 7, 16, 13, 9),
            Block.box(4.5, 7.5, 6.5, 5.5, 11, 8.5),
            Block.box(7.5, 7.5, 6.5, 8.5, 11, 8.5),
            Block.box(10.5, 7.5, 6.5, 11.5, 11, 8.5)
    );
    private static final VoxelShape UPPER_EW = Shapes.or(
            Block.box(6, 0, 1, 10, 14, 3),
            Block.box(6, 0, 13, 10, 14, 15),
            Block.box(7, 11, 0, 9, 13, 16),
            Block.box(6.5, 7.5, 4.5, 8.5, 11, 5.5),
            Block.box(6.5, 7.5, 7.5, 8.5, 11, 8.5),
            Block.box(6.5, 7.5, 10.5, 8.5, 11, 11.5)
    );

    public MeatRackBlock(Properties properties) {
        super(properties.noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(context)) {
            return this.defaultBlockState()
                    .setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(HALF, DoubleBlockHalf.LOWER);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            if (!neighborState.is(this) || neighborState.getValue(HALF) == half) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative()) {
            DoubleBlockHalf half = state.getValue(HALF);
            if (half == DoubleBlockHalf.UPPER) {
                BlockPos below = pos.below();
                BlockState belowState = level.getBlockState(below);
                if (belowState.is(this) && belowState.getValue(HALF) == DoubleBlockHalf.LOWER) {
                    level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean ew = state.getValue(FACING).getAxis() == Direction.Axis.X;
        boolean upper = state.getValue(HALF) == DoubleBlockHalf.UPPER;
        if (upper) {
            return ew ? UPPER_EW : UPPER_NS;
        }
        return ew ? LOWER_EW : LOWER_NS;
    }
}
