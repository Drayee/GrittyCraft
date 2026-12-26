package com.grittycraft.metallurgy;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;

/**
 * Pourable creosote oil bucket: fills fluid handlers or pours out directly onto the ground,
 * returning an empty vanilla bucket.
 */
public class CreosoteBucketItem extends Item {
    public CreosoteBucketItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("内容物: 杂酚油 (1000 mB)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("右键方块即可倒出").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, context.getClickedFace());
        if (handler != null) {
            int filled = handler.fill(new FluidStack(CreosoteFluid.STILL.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) {
                if (player != null && !player.getAbilities().instabuild) {
                    player.setItemInHand(context.getHand(), new ItemStack(Items.BUCKET));
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.85F, 0.9F);
                return InteractionResult.CONSUME;
            }
        }
        BlockPos placePos = pos.relative(context.getClickedFace());
        net.minecraft.world.level.block.state.BlockState target = level.getBlockState(placePos);
        if (!target.canBeReplaced() && !target.isAir()) {
            return InteractionResult.FAIL;
        }
        level.setBlock(placePos, CreosoteFluid.BLOCK.get().defaultBlockState(), 11);
        level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.9F, 0.85F);
        if (player != null && !player.getAbilities().instabuild) {
            player.setItemInHand(context.getHand(), new ItemStack(Items.BUCKET));
        }
        return InteractionResult.CONSUME;
    }
}
