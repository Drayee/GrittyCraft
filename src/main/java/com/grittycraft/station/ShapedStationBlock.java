package com.grittycraft.station;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Reusable non-full block for single-block primitive furnaces, chopping block, meat rack, etc.
 */
public class ShapedStationBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ShapedStationBlock> CODEC = simpleCodec(
            props -> new ShapedStationBlock(StationShape.FURNACE, props)
    );

    public enum StationShape {
        FURNACE(Shapes.or(
                Block.box(1, 0, 1, 15, 3, 15),
                Block.box(2, 3, 2, 14, 11, 14),
                Block.box(4, 11, 4, 12, 14, 12)
        )),
        CHOPPING_BLOCK(Block.box(1, 0, 1, 15, 5, 15)),
        MEAT_RACK(Shapes.or(
                Block.box(1, 0, 6, 3, 15, 10),
                Block.box(13, 0, 6, 15, 15, 10),
                Block.box(1, 13, 7, 15, 15, 9)
        )),
        TOOL_RACK_NORTH(Block.box(0.5, 4, 13.2, 15.5, 13.2, 16)),
        TOOL_RACK_SOUTH(Block.box(0.5, 4, 0, 15.5, 13.2, 2.8)),
        TOOL_RACK_WEST(Block.box(13.2, 4, 0.5, 16, 13.2, 15.5)),
        TOOL_RACK_EAST(Block.box(0, 4, 0.5, 2.8, 13.2, 15.5)),
        CONTROLLER(Block.box(0, 0, 0, 16, 16, 16));

        private final VoxelShape shape;

        StationShape(VoxelShape shape) {
            this.shape = shape;
        }

        public VoxelShape shape() {
            return this.shape;
        }
    }

    private final StationShape stationShape;

    public ShapedStationBlock(StationShape stationShape, Properties properties) {
        super(stationShape == StationShape.CONTROLLER ? properties : properties.noOcclusion());
        this.stationShape = stationShape;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (this.stationShape == StationShape.TOOL_RACK_NORTH) {
            Direction face = context.getClickedFace();
            if (face.getAxis().isHorizontal()) {
                return this.defaultBlockState().setValue(FACING, face);
            }
        }
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (this.stationShape == StationShape.TOOL_RACK_NORTH) {
            return switch (state.getValue(FACING)) {
                case SOUTH -> StationShape.TOOL_RACK_SOUTH.shape();
                case WEST -> StationShape.TOOL_RACK_WEST.shape();
                case EAST -> StationShape.TOOL_RACK_EAST.shape();
                default -> StationShape.TOOL_RACK_NORTH.shape();
            };
        }
        return this.stationShape.shape();
    }
}
