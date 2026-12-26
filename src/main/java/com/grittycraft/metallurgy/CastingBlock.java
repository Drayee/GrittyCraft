package com.grittycraft.metallurgy;

import com.grittycraft.registry.GrittyBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Shared block class for the 3 manual casting stations:
 * <ul>
 *   <li>{@link Mode#TABLE}: holds a reusable brass cast ({@link CastItem}).</li>
 *   <li>{@link Mode#BASIN}: casts solid metal blocks (1296 mB) or slag brick blocks (576 mB).</li>
 *   <li>{@link Mode#SAND_BOX}: cheap single-use green-sand mold stamped from a pattern item.</li>
 * </ul>
 */
public class CastingBlock extends Block implements EntityBlock {
    public enum Mode {
        TABLE,
        BASIN,
        SAND_BOX
    }

    private static final VoxelShape TABLE_SHAPE = Shapes.or(
            Block.box(0, 12, 0, 16, 16, 16),
            Block.box(1, 0, 1, 4, 12, 4),
            Block.box(12, 0, 1, 15, 12, 4),
            Block.box(1, 0, 12, 4, 12, 15),
            Block.box(12, 0, 12, 15, 12, 15)
    );
    private static final VoxelShape BASIN_SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 3, 16),
            Block.box(0, 3, 0, 2, 14, 16),
            Block.box(14, 3, 0, 16, 14, 16),
            Block.box(2, 3, 0, 14, 14, 2),
            Block.box(2, 3, 14, 14, 14, 16)
    );
    private static final VoxelShape SAND_SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    private final Mode mode;

    public CastingBlock(Mode mode, Properties properties) {
        super(properties);
        this.mode = mode;
    }

    public Mode mode() {
        return this.mode;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (this.mode) {
            case BASIN -> BASIN_SHAPE;
            case SAND_BOX -> SAND_SHAPE;
            default -> TABLE_SHAPE;
        };
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CastingBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == GrittyBlockEntities.CASTING_BLOCK.get()
                ? (lvl, p, st, be) -> CastingBlockEntity.serverTick(lvl, p, st, (CastingBlockEntity) be)
                : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CastingBlockEntity be) {
            if (be.interactWithItem(player, stack, hand)) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CastingBlockEntity be) {
            be.interactEmpty(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
