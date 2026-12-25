package com.grittycraft.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A 1x1x2 slanted prospecting device. Right-click starts a 10-second scan animation; when it
 * completes, all ores in a 3x3 column down to bedrock are reported to the activating player.
 */
public class ProspectorBlock extends BaseEntityBlock {
    public static final MapCodec<ProspectorBlock> CODEC = simpleCodec(ProspectorBlock::new);
    public static final BooleanProperty SCANNING = BooleanProperty.create("scanning");

    /** Slanted, non-cubic silhouette: wide base + narrowing diagonal upper section. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 8, 16),
            Block.box(1, 8, 1, 15, 18, 15),
            Block.box(2, 18, 2, 14, 26, 14),
            Block.box(3, 26, 3, 13, 32, 13)
    );

    public ProspectorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SCANNING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SCANNING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProspectorBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return startScan(state, level, pos, player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return startScan(state, level, pos, player)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public static boolean startScan(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide) {
            return true;
        }
        if (state.getValue(SCANNING)) {
            player.displayClientMessage(Component.translatable("message.grittycraft.prospector.busy"), true);
            return false;
        }
        level.setBlock(pos, state.setValue(SCANNING, true), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(pos) instanceof ProspectorBlockEntity be) {
            be.startScan(level.getGameTime(), player.getUUID());
        }
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6F, 1.2F);
        player.displayClientMessage(Component.translatable("message.grittycraft.prospector.started"), true);
        level.scheduleTick(pos, state.getBlock(), ProspectorBlockEntity.SCAN_DURATION_TICKS);
        return true;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SCANNING)) {
            return;
        }
        level.setBlock(pos, state.setValue(SCANNING, false), Block.UPDATE_CLIENTS);
        Player player = null;
        java.util.UUID owner = null;
        if (level.getBlockEntity(pos) instanceof ProspectorBlockEntity be) {
            owner = be.getOwner();
            be.finishScan();
        }
        if (owner != null) {
            player = level.getServer().getPlayerList().getPlayer(owner);
        }
        if (player != null) {
            ProspectorScan.scan(level, pos, player);
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.0F);
    }
}
