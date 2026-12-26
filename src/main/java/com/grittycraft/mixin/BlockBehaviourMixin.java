package com.grittycraft.mixin;

import com.grittycraft.logic.HandMiningRestrictions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Slows bare-handed breaking of zero-hardness grass/fern blocks, which bypass
 * {@code PlayerEvent.BreakSpeed} because vanilla returns {@code 1.0F} immediately
 * when {@code destroySpeed == 0.0F}.
 */
@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourMixin {
    @Inject(method = "getDestroyProgress", at = @At("RETURN"), cancellable = true)
    private void grittycraft$slowBareHandGrass(BlockState state, Player player, BlockGetter level, BlockPos pos,
                                               CallbackInfoReturnable<Float> cir) {
        if (player == null || player.isCreative() || HandMiningRestrictions.isProperTool(player.getMainHandItem())) {
            return;
        }
        if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)) {
            // 0.05F per tick -> ~1.0s (20 ticks) instead of instant break
            cir.setReturnValue(0.05F);
        }
    }
}
