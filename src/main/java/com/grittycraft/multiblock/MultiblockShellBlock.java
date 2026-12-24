package com.grittycraft.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible structural proxy block used while a multiblock is formed in A2 giant-model mode.
 * Forwards right-clicks to the controller and restores the whole structure when broken.
 */
public class MultiblockShellBlock extends Block implements EntityBlock {
    public MultiblockShellBlock(Properties properties) {
        super(properties.noOcclusion());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MultiblockShellBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof MultiblockShellBlockEntity shell) {
            MultiblockControllerBlockEntity controller = shell.getController();
            if (controller != null && !level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                controller.reportStatus(sp);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof MultiblockShellBlockEntity shell) {
            MultiblockControllerBlockEntity controller = shell.getController();
            if (controller != null && stack.is(com.grittycraft.processing.CraftingToolCatalog.ADJUSTABLE_WRENCH.get())) {
                if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    controller.toggleWithWrench(sp);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MultiblockShellBlockEntity shell) {
            BlockState original = shell.getOriginalState();
            BlockPos controllerPos = shell.getControllerPos();
            if (controllerPos != null && level.getBlockEntity(controllerPos) instanceof MultiblockControllerBlockEntity controller) {
                controller.dissolve(pos);
            }
            if (!player.isCreative() && !original.isAir()) {
                Block.dropResources(original, level, pos);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
