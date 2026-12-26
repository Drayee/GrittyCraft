package com.grittycraft.station;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Interactive single-block primitive furnace keeping the exact non-full {@code FURNACE}
 * shape &amp; {@code FACING} blockstate while opening its dedicated themed GUI.
 * Exposes {@link #LIT} so blockstates can swap unlit/lit models and emit light only while burning.
 */
public class SimpleFurnaceBlock extends ShapedStationBlock implements EntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final SimpleFurnaceType furnaceType;

    public SimpleFurnaceBlock(SimpleFurnaceType furnaceType, Properties properties) {
        super(StationShape.FURNACE, properties);
        this.furnaceType = furnaceType;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY();
        double cz = pos.getZ() + 0.5D;
        if (random.nextDouble() < 0.1D) {
            level.playLocalSound(cx, cy, cz, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
        Direction facing = state.getValue(FACING);
        Direction.Axis axis = facing.getAxis();
        double offset = random.nextDouble() * 0.4D - 0.2D;
        double ox = axis == Direction.Axis.X ? facing.getStepX() * 0.42D : offset;
        double oy = 0.28D + random.nextDouble() * 0.25D;
        double oz = axis == Direction.Axis.Z ? facing.getStepZ() * 0.42D : offset;
        level.addParticle(ParticleTypes.SMOKE, cx + ox, cy + oy, cz + oz, 0.0D, 0.0D, 0.0D);
        level.addParticle(ParticleTypes.FLAME, cx + ox, cy + oy, cz + oz, 0.0D, 0.0D, 0.0D);
        if (random.nextDouble() < 0.45D) {
            level.addParticle(ParticleTypes.SMOKE, cx, cy + 0.96D, cz, 0.0D, 0.03D, 0.0D);
        }
    }

    public SimpleFurnaceType furnaceType() {
        return this.furnaceType;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SimpleFurnaceBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != GrittyBlockEntities.SIMPLE_FURNACE.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof SimpleFurnaceBlockEntity furnace) {
                SimpleFurnaceBlockEntity.serverTick(lvl, pos, st, furnace);
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof SimpleFurnaceBlockEntity furnace) {
            sp.openMenu(furnace, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof SimpleFurnaceBlockEntity furnace) {
            sp.openMenu(furnace, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SimpleFurnaceBlockEntity furnace) {
            furnace.dropContents();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
