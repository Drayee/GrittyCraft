package com.grittycraft.processing;

import com.grittycraft.processing.sieve.SieveDrop;
import com.grittycraft.processing.sieve.SieveLoot;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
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
 * Wooden sieve frame supporting 13 interchangeable mesh layers in 4 tiers (multipart blockstate).
 *
 * <p>Interaction: right-click with one of the GrittyCraft mesh items to install or swap a mesh
 * (the old mesh is returned), right-click with an ingredient (gravel, dirt, ...) to sift it.
 * A mesh of tier N can sift every recipe whose {@code min_mesh_level} is {@code <= N}.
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

    /**
     * 13 meshes in 4 tiers, serialized name matches the mesh item id without the {@code _mesh} suffix.
     */
    public enum MeshType implements StringRepresentable {
        NONE("none", 0),
        SIMPLE("simple", 1),
        // Level 2
        IRON("iron", 2),
        COPPER("copper", 2),
        BRASS("brass", 2),
        TIN_BRONZE("tin_bronze", 2),
        // Level 3
        CUPRONICKEL("cupronickel", 3),
        ALUMINUM_BRONZE("aluminum_bronze", 3),
        HADFIELD_STEEL("hadfield_steel", 3),
        NICKEL("nickel", 3),
        TITANIUM("titanium", 3),
        TUNGSTEN("tungsten", 3),
        // Level 4
        SILICON_CARBIDE("silicon_carbide", 4),
        CHEMICAL("chemical", 4);

        private final String serialized;
        private final int level;

        MeshType(String serialized, int level) {
            this.serialized = serialized;
            this.level = level;
        }

        @Override
        public String getSerializedName() {
            return this.serialized;
        }

        public int level() {
            return this.level;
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

        // 1. Install or swap a mesh item.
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
            if (SieveLoot.hasInputRecipe(level, stack)) {
                if (!level.isClientSide) {
                    MeshType mesh = state.getValue(MESH);
                    Component message = mesh == MeshType.NONE
                            ? Component.translatable("message.grittycraft.sieve.no_mesh")
                            : Component.translatable("message.grittycraft.sieve.mesh_too_low");
                    player.displayClientMessage(message, true);
                }
                return ItemInteractionResult.CONSUME;
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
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
     * Maps a GrittyCraft mesh item to its {@link MeshType}, or {@code null} when the item is not a mesh.
     */
    public static MeshType meshTypeFor(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!"grittycraft".equals(id.getNamespace())) {
            return null;
        }
        String path = id.getPath();
        if (!path.endsWith("_mesh")) {
            return null;
        }
        String name = path.substring(0, path.length() - "_mesh".length());
        for (MeshType type : MeshType.values()) {
            if (type != MeshType.NONE && type.serialized.equals(name)) {
                return type;
            }
        }
        return null;
    }

    /**
     * Returns the mesh item stack for the given mesh type ({@link ItemStack#EMPTY} for {@code NONE}).
     */
    public static ItemStack meshStack(MeshType type) {
        if (type == MeshType.NONE) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(ProcessingCatalog.meshItem(type.serialized + "_mesh"));
    }
}
