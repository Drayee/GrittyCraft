package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.jetbrains.annotations.Nullable;

/**
 * Open-top Tinkers'-style refractory channel that auto-connects on all 4 horizontal directions
 * and closes unused sides so molten metal visually flows along the exact connected network.
 */
public class MoltenChannelBlock extends Block implements EntityBlock {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    private static final VoxelShape CORE = Block.box(2, 4, 2, 14, 11, 14);
    private static final VoxelShape ARM_N = Block.box(2, 4, 0, 14, 11, 2);
    private static final VoxelShape ARM_S = Block.box(2, 4, 14, 14, 11, 16);
    private static final VoxelShape ARM_W = Block.box(0, 4, 2, 2, 11, 14);
    private static final VoxelShape ARM_E = Block.box(14, 4, 2, 16, 11, 14);

    public MoltenChannelBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    private boolean connectsTo(LevelAccessor level, BlockPos pos, Direction dir) {
        BlockPos neighbor = pos.relative(dir);
        BlockState ns = level.getBlockState(neighbor);
        if (ns.is(this) || ns.is(FoundryCatalog.FOUNDRY_FAUCET.get())
                || ns.is(FoundryCatalog.MOLTEN_PIPE.get())
                || ns.is(FoundryCatalog.MOLTEN_TANK.get())
                || ns.is(FoundryCatalog.CONTINUOUS_CASTER.get())) {
            return true;
        }
        if (level instanceof Level realLevel) {
            return realLevel.getCapability(Capabilities.FluidHandler.BLOCK, neighbor, dir.getOpposite()) != null;
        }
        return false;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return this.defaultBlockState()
                .setValue(NORTH, connectsTo(level, pos, Direction.NORTH))
                .setValue(EAST, connectsTo(level, pos, Direction.EAST))
                .setValue(SOUTH, connectsTo(level, pos, Direction.SOUTH))
                .setValue(WEST, connectsTo(level, pos, Direction.WEST));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction.getAxis().isHorizontal()) {
            boolean conn = connectsTo(level, pos, direction);
            return switch (direction) {
                case NORTH -> state.setValue(NORTH, conn);
                case EAST -> state.setValue(EAST, conn);
                case SOUTH -> state.setValue(SOUTH, conn);
                case WEST -> state.setValue(WEST, conn);
                default -> state;
            };
        }
        return state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        if (state.getValue(NORTH)) shape = Shapes.or(shape, ARM_N);
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, ARM_S);
        if (state.getValue(WEST)) shape = Shapes.or(shape, ARM_W);
        if (state.getValue(EAST)) shape = Shapes.or(shape, ARM_E);
        return shape;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MoltenChannelBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == GrittyBlockEntities.MOLTEN_CHANNEL.get()
                ? (lvl, p, st, be) -> MoltenChannelBlockEntity.serverTick(lvl, p, st, (MoltenChannelBlockEntity) be)
                : null;
    }
}
