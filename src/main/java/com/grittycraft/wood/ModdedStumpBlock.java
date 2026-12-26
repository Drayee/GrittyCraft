package com.grittycraft.wood;

import com.grittycraft.GrittyCraft;
import com.grittycraft.station.ChoppingBlock;
import com.grittycraft.station.StationCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
 * Universal stump block for any external mod tree species.
 * Rendered dynamically via {@link ModdedStumpRenderer} using the actual mod log model
 * plus GrittyCraft's root overlay lines at the bottom.
 */
public class ModdedStumpBlock extends Block implements EntityBlock {
    private static final TagKey<Item> AXE_TOOL_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "tools/axe"));

    public ModdedStumpBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ModdedStumpBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(AXE_TOOL_TAG) && level.isEmptyBlock(pos.above())) {
            if (!level.isClientSide) {
                BlockState choppingBlock = StationCatalog.CHOPPING_BLOCK.get().defaultBlockState()
                        .setValue(ChoppingBlock.FACING, player.getDirection().getOpposite());
                level.setBlock(pos, choppingBlock, Block.UPDATE_ALL);
                if (!player.isCreative() && stack.isDamageableItem()) {
                    EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                    stack.hurtAndBreak(1, player, slot);
                }
                level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative() && level.getBlockEntity(pos) instanceof ModdedStumpBlockEntity be) {
            ModWoodRegistry.ModWoodEntry entry = ModWoodRegistry.get(be.getWoodId());
            if (entry != null) {
                Block.popResource(level, pos, new ItemStack(entry.log(), 1));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
