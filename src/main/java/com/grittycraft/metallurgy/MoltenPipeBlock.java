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
 * Enclosed 6-way refractory metal pipe that visually connects up, down, north, south, east,
 * and west to adjacent pipes, channels, molten tanks, furnace tap holes, and casting devices.
 */
public class MoltenPipeBlock extends Block implements EntityBlock {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    private static final VoxelShape CORE = Block.box(4, 4, 4, 12, 12, 12);
    private static final VoxelShape ARM_N = Block.box(5, 5, 0, 11, 11, 4);
    private static final VoxelShape ARM_S = Block.box(5, 5, 12, 11, 11, 16);
    private static final VoxelShape ARM_W = Block.box(0, 5, 5, 4, 11, 11);
    private static final VoxelShape ARM_E = Block.box(12, 5, 5, 16, 11, 11);
    private static final VoxelShape ARM_U = Block.box(5, 12, 5, 11, 16, 11);
    private static final VoxelShape ARM_D = Block.box(5, 0, 5, 11, 4, 11);

    public MoltenPipeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    private boolean connectsTo(LevelAccessor level, BlockPos pos, Direction dir) {
        BlockPos neighbor = pos.relative(dir);
        BlockState ns = level.getBlockState(neighbor);
        if (ns.is(this)
                || ns.is(FoundryCatalog.MOLTEN_CHANNEL.get())
                || ns.is(FoundryCatalog.MOLTEN_TANK.get())
                || ns.is(FoundryCatalog.CASTING_TABLE.get())
                || ns.is(FoundryCatalog.CASTING_BASIN.get())
                || ns.is(FoundryCatalog.SAND_CASTING_BOX.get())
                || ns.is(FoundryCatalog.CONTINUOUS_CASTER.get())
                || ns.is(com.grittycraft.multiblock.MultiblockCatalog.TAP_HOLE.get())) {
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
                .setValue(WEST, connectsTo(level, pos, Direction.WEST))
                .setValue(UP, connectsTo(level, pos, Direction.UP))
                .setValue(DOWN, connectsTo(level, pos, Direction.DOWN));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean conn = connectsTo(level, pos, direction);
        return switch (direction) {
            case NORTH -> state.setValue(NORTH, conn);
            case EAST -> state.setValue(EAST, conn);
            case SOUTH -> state.setValue(SOUTH, conn);
            case WEST -> state.setValue(WEST, conn);
            case UP -> state.setValue(UP, conn);
            case DOWN -> state.setValue(DOWN, conn);
        };
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        if (state.getValue(NORTH)) shape = Shapes.or(shape, ARM_N);
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, ARM_S);
        if (state.getValue(WEST)) shape = Shapes.or(shape, ARM_W);
        if (state.getValue(EAST)) shape = Shapes.or(shape, ARM_E);
        if (state.getValue(UP)) shape = Shapes.or(shape, ARM_U);
        if (state.getValue(DOWN)) shape = Shapes.or(shape, ARM_D);
        return shape;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MoltenPipeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == GrittyBlockEntities.MOLTEN_PIPE.get()
                ? (lvl, p, st, be) -> MoltenPipeBlockEntity.serverTick(lvl, p, st, (MoltenPipeBlockEntity) be)
                : null;
    }
}
