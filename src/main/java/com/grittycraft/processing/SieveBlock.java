package com.grittycraft.processing;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Wooden sieve frame supporting interchangeable mesh layers (multipart blockstate).
 */
public class SieveBlock extends Block {
    public static final MapCodec<SieveBlock> CODEC = simpleCodec(SieveBlock::new);
    public static final EnumProperty<MeshType> MESH = EnumProperty.create("mesh", MeshType.class);

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 3, 10, 3),
            Block.box(13, 0, 1, 15, 10, 3),
            Block.box(1, 0, 13, 3, 10, 15),
            Block.box(13, 0, 13, 15, 10, 15),
            Block.box(0, 10, 0, 16, 13, 16)
    );

    public enum MeshType implements StringRepresentable {
        NONE("none"),
        GRASS("grass"),
        SILK("silk"),
        COPPER("copper"),
        IRON("iron"),
        ALLOY("alloy");

        private final String serialized;

        MeshType(String serialized) {
            this.serialized = serialized;
        }

        @Override
        public String getSerializedName() {
            return this.serialized;
        }
    }

    public SieveBlock(Properties properties) {
        super(properties.noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(MESH, MeshType.NONE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MESH);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
