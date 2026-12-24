package com.grittycraft.processing;

import com.grittycraft.processing.sieve.SieveDrop;
import com.grittycraft.processing.sieve.SieveLoot;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Wooden sieve frame supporting interchangeable mesh layers (multipart blockstate).
 *
 * <p>Interaction: right-click with one of the mesh items to install a mesh,
 * right-click with an ingredient (gravel, dirt, ...) to sift it.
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

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // 1. Install a mesh item.
        MeshType placing = meshTypeFor(stack);
        if (placing != null) {
            if (!level.isClientSide) {
                MeshType old = state.getValue(MESH);
                level.setBlock(pos, state.setValue(MESH, placing), Block.UPDATE_ALL);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (old != MeshType.NONE && old != placing) {
                    Block.popResource(level, pos, meshStack(old));
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F,
                        0.9F + level.random.nextFloat() * 0.2F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // 2. Sift an ingredient.
        List<SieveDrop> drops = SieveLoot.matchingDrops(level, state, stack);
        if (drops.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (state.getValue(MESH) == MeshType.NONE) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.grittycraft.sieve.no_mesh"), true);
            }
            return ItemInteractionResult.CONSUME;
        }

        if (level instanceof ServerLevel serverLevel) {
            List<ItemStack> rolled = SieveLoot.rollDrops(serverLevel, drops);
            for (ItemStack out : rolled) {
                Block.popResource(level, pos.above(), out);
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F,
                    0.8F + level.random.nextFloat() * 0.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Maps a mesh item to its {@link MeshType}, or {@code null} when the item is not a mesh.
     */
    public static MeshType meshTypeFor(ItemStack stack) {
        if (stack.is(ProcessingCatalog.GRASS_MESH.get())) {
            return MeshType.GRASS;
        }
        if (stack.is(ProcessingCatalog.SILK_MESH.get())) {
            return MeshType.SILK;
        }
        if (stack.is(ProcessingCatalog.COPPER_MESH.get())) {
            return MeshType.COPPER;
        }
        if (stack.is(ProcessingCatalog.IRON_MESH.get())) {
            return MeshType.IRON;
        }
        if (stack.is(ProcessingCatalog.ALLOY_MESH.get())) {
            return MeshType.ALLOY;
        }
        return null;
    }

    /**
     * Returns the mesh item stack for the given mesh type ({@link ItemStack#EMPTY} for {@code NONE}).
     */
    public static ItemStack meshStack(MeshType type) {
        return switch (type) {
            case GRASS -> new ItemStack(ProcessingCatalog.GRASS_MESH.get());
            case SILK -> new ItemStack(ProcessingCatalog.SILK_MESH.get());
            case COPPER -> new ItemStack(ProcessingCatalog.COPPER_MESH.get());
            case IRON -> new ItemStack(ProcessingCatalog.IRON_MESH.get());
            case ALLOY -> new ItemStack(ProcessingCatalog.ALLOY_MESH.get());
            case NONE -> ItemStack.EMPTY;
        };
    }
}
