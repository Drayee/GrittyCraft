package com.grittycraft.multiblock;

import com.grittycraft.processing.CraftingToolCatalog;
import com.grittycraft.registry.GrittyBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Controller block for real 3x3x3 / 3x3x4 / 3x3x5 multiblocks.
 * Right-click with the Adjustable Wrench to form/dissolve A2 unified rendering.
 */
public class MultiblockControllerBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<MultiblockControllerBlock> CODEC = simpleCodec(MultiblockControllerBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public MultiblockControllerBlock(Properties properties) {
        super(properties.noOcclusion().lightLevel(state -> state.getValue(LIT) ? 13 : 0));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(FORMED, false)
                .setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        // Hide the single controller cube when rendered as the giant A2 multiblock model.
        return state.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(FORMED) && level.getBlockEntity(pos) instanceof MultiblockControllerBlockEntity ctrl) {
            MultiblockPattern p = !ctrl.getFormedPatternId().isEmpty()
                    ? MultiblockDefinitions.get(ctrl.getFormedPatternId())
                    : MultiblockDefinitions.forController(state.getBlock());
            if (p != null) {
                return MultiblockCollisionShapes.getCollisionShape(
                        p.id(), p.controllerX(), p.controllerY(), p.controllerZ(), state.getValue(FACING));
            }
        }
        return Shapes.block();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(FORMED) && level.getBlockEntity(pos) instanceof MultiblockControllerBlockEntity ctrl) {
            MultiblockPattern p = !ctrl.getFormedPatternId().isEmpty()
                    ? MultiblockDefinitions.get(ctrl.getFormedPatternId())
                    : MultiblockDefinitions.forController(state.getBlock());
            if (p != null) {
                return MultiblockCollisionShapes.getOutlineShape(
                        p.id(), p.controllerX(), p.controllerY(), p.controllerZ(), state.getValue(FACING));
            }
        }
        return Shapes.block();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(FORMED, false)
                .setValue(LIT, false);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MultiblockControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != GrittyBlockEntities.MULTIBLOCK_CONTROLLER.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof MultiblockControllerBlockEntity controller) {
                MultiblockControllerBlockEntity.serverTick(lvl, pos, st, controller);
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(CraftingToolCatalog.ADJUSTABLE_WRENCH.get())) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                    && level.getBlockEntity(pos) instanceof MultiblockControllerBlockEntity controller) {
                controller.toggleWithWrench(serverPlayer);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (state.getValue(FORMED)) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                    && level.getBlockEntity(pos) instanceof MultiblockControllerBlockEntity controller) {
                controller.openFurnaceGui(serverPlayer);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof MultiblockControllerBlockEntity controller) {
            if (controller.isFormed()) {
                controller.openFurnaceGui(serverPlayer);
            } else {
                controller.reportStatus(serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MultiblockControllerBlockEntity controller) {
            controller.dissolve(null);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
