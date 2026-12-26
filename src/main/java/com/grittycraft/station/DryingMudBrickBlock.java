package com.grittycraft.station;

import com.grittycraft.registry.BrickCatalog;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Interactive outdoor drying pile for wet mud bricks ({@code bricks=1..4, dry=false|true}).
 * When completely open to the sky (zero non-air blocks straight up to world max build height),
 * dries into finished {@code mud_brick} after 1–2 minutes (1200–2400 ticks).
 */
public class DryingMudBrickBlock extends Block {
    public static final MapCodec<DryingMudBrickBlock> CODEC = simpleCodec(DryingMudBrickBlock::new);
    public static final IntegerProperty BRICKS = IntegerProperty.create("bricks", 1, 4);
    public static final BooleanProperty DRY = BooleanProperty.create("dry");

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 3, 15);

    public DryingMudBrickBlock(Properties properties) {
        super(properties.noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(BRICKS, 1).setValue(DRY, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BRICKS, DRY);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.getValue(DRY)) {
            // 1 to 2 minutes (1200..2400 ticks)
            int delay = 1200 + level.getRandom().nextInt(1201);
            level.scheduleTick(pos, this, delay);
        }
    }

    public static boolean isOpenToSkyTop(Level level, BlockPos pos) {
        int maxY = level.getMaxBuildHeight();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(pos.getX(), pos.getY() + 1, pos.getZ());
        while (cursor.getY() < maxY) {
            if (!level.getBlockState(cursor).isAir()) {
                return false;
            }
            cursor.move(Direction.UP);
        }
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(DRY)) {
            return;
        }
        if (isOpenToSkyTop(level, pos)) {
            level.setBlock(pos, state.setValue(DRY, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 0.5F, 1.2F);
        } else {
            // Covered overhead: check again in 15 seconds
            level.scheduleTick(pos, this, 300);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(DRY) && stack.is(BrickCatalog.WET_MUD_BRICK.get()) && state.getValue(BRICKS) < 4) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(BRICKS, state.getValue(BRICKS) + 1), Block.UPDATE_ALL);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean dry = state.getValue(DRY);
            int count = state.getValue(BRICKS);
            ItemStack drop = new ItemStack(dry ? BrickCatalog.MUD_BRICK.get() : BrickCatalog.WET_MUD_BRICK.get(), count);
            if (!player.getInventory().add(drop)) {
                Block.popResource(level, pos, drop);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, pos, dry ? SoundEvents.STONE_PLACE : SoundEvents.MUD_BREAK,
                    SoundSource.BLOCKS, 0.6F, 1.1F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative()) {
            boolean dry = state.getValue(DRY);
            int count = state.getValue(BRICKS);
            Block.popResource(level, pos, new ItemStack(
                    dry ? BrickCatalog.MUD_BRICK.get() : BrickCatalog.WET_MUD_BRICK.get(), count));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
